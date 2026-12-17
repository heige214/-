package com.qinghe.paycloud.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qinghe.paycloud.auth.CurrentUser;
import com.qinghe.paycloud.common.Access;
import com.qinghe.paycloud.common.AuditService;
import com.qinghe.paycloud.common.BizException;
import com.qinghe.paycloud.common.ErrorCode;
import com.qinghe.paycloud.common.TimeUtil;
import com.qinghe.paycloud.dto.StoreDtos.ShiftInfoVo;
import com.qinghe.paycloud.dto.StoreDtos.StaffStatusReq;
import com.qinghe.paycloud.dto.StoreDtos.StaffVo;
import com.qinghe.paycloud.entity.Shift;
import com.qinghe.paycloud.entity.StoreMember;
import com.qinghe.paycloud.entity.SysUser;
import com.qinghe.paycloud.entity.SysUserRole;
import com.qinghe.paycloud.mapper.ShiftMapper;
import com.qinghe.paycloud.mapper.StoreMemberMapper;
import com.qinghe.paycloud.mapper.SysUserMapper;
import com.qinghe.paycloud.mapper.SysUserRoleMapper;
import com.qinghe.paycloud.staff.dto.StaffRegisterRequest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 本店店员：sys_user + store_members + sys_user_role 三表同事务维护；在岗状态由当前 OPEN 班次推导。
 */
@Service
public class StaffService {

    public static final String DEFAULT_PASSWORD = "123456";

    private final SysUserMapper userMapper;
    private final StoreMemberMapper memberMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final ShiftMapper shiftMapper;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public StaffService(SysUserMapper userMapper, StoreMemberMapper memberMapper,
                        SysUserRoleMapper userRoleMapper, ShiftMapper shiftMapper,
                        AuditService auditService, ObjectMapper objectMapper) {
        this.userMapper = userMapper;
        this.memberMapper = memberMapper;
        this.userRoleMapper = userRoleMapper;
        this.shiftMapper = shiftMapper;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    /** 有 staff:account:list 看全店；否则只看自己 */
    public List<StaffVo> list() {
        CurrentUser current = Access.require();
        Shift active = findOpenShift(current);
        String onDutyId = active == null ? null : active.getCashierId();
        if (!current.hasPermission("staff:account:list")) {
            return List.of(toVo(current.user(), current.membership(), current.userId().equals(onDutyId)));
        }
        List<StoreMember> members = memberMapper.selectList(new LambdaQueryWrapper<StoreMember>()
                .eq(StoreMember::getTenantId, current.tenantId())
                .eq(StoreMember::getStoreId, current.storeId()));
        if (members.isEmpty()) {
            return List.of();
        }
        List<String> userIds = members.stream().map(StoreMember::getUserId).toList();
        Map<String, SysUser> userMap = new HashMap<>();
        for (SysUser u : userMapper.selectBatchIds(userIds)) {
            userMap.put(u.getId(), u);
        }
        List<StaffVo> result = new ArrayList<>();
        members.stream()
                .sorted(Comparator.comparing(StoreMember::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder())))
                .forEach(m -> {
                    SysUser u = userMap.get(m.getUserId());
                    if (u != null) {
                        result.add(toVo(u, m, u.getId().equals(onDutyId)));
                    }
                });
        return result;
    }

    /** 店长开通店员账号（门店终端「注册」入口） */
    @Transactional
    public StaffVo registerClerk(StaffRegisterRequest request) {
        CurrentUser current = Access.requirePerm("staff:account:create", "仅店长可开通店员账号");
        String name = request.name().trim();
        String phone = request.phone().trim();
        Long exists = userMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getTenantId, current.tenantId())
                .and(w -> w.eq(SysUser::getUsername, phone).or().eq(SysUser::getPhone, phone)));
        if (exists != null && exists > 0) {
            throw new BizException(ErrorCode.PHONE_EXISTS, "该手机号已存在");
        }
        LocalDateTime now = LocalDateTime.now();
        SysUser user = new SysUser();
        user.setId(TimeUtil.newId("st"));
        user.setTenantId(current.tenantId());
        user.setUsername(phone);
        user.setPasswordHash(passwordEncoder.encode(DEFAULT_PASSWORD));
        user.setRealName(name);
        user.setPhone(phone);
        user.setStoreId(current.storeId());
        user.setStatus(1);
        user.setPermVersion(1);
        user.setCreatedBy(current.userId());
        user.setCreatedAt(now);
        userMapper.insert(user);

        StoreMember membership = new StoreMember();
        membership.setId(TimeUtil.newId("sm"));
        membership.setTenantId(current.tenantId());
        membership.setStoreId(current.storeId());
        membership.setUserId(user.getId());
        membership.setInStoreRole("CLERK");
        membership.setCreatedAt(now);
        memberMapper.insert(membership);

        SysUserRole userRole = new SysUserRole();
        userRole.setId(TimeUtil.newId("ur"));
        userRole.setTenantId(current.tenantId());
        userRole.setUserId(user.getId());
        userRole.setRoleId("STORE_CLERK");
        userRole.setScopeType("STORE");
        try {
            userRole.setScopeIds(objectMapper.writeValueAsString(List.of(current.storeId())));
        } catch (Exception e) {
            userRole.setScopeIds("[\"" + current.storeId() + "\"]");
        }
        userRole.setGrantedBy(current.userId());
        userRole.setGrantedAt(now);
        userRoleMapper.insert(userRole);

        auditService.record("STAFF_CREATE", "staff", user.getId(), Map.of("name", name, "phone", phone, "role", "CLERK"));
        return toVo(user, membership, false);
    }

    @Transactional
    public StaffVo updateStatus(String id, StaffStatusReq req) {
        boolean active = req == null || !Boolean.FALSE.equals(req.active());
        CurrentUser current = Access.requirePerm(active ? "staff:account:update" : "staff:account:disable",
                active ? "仅店长可启用店员" : "仅店长可停用店员");
        SysUser target = requireStaffUser(current, id);
        StoreMember membership = requireMembership(current, target);
        if ("MANAGER".equalsIgnoreCase(membership.getInStoreRole())) {
            throw new BizException(ErrorCode.FORBIDDEN, "店长账号由组织与系统管理");
        }
        if (!active) {
            Shift shift = findOpenShift(current);
            if (shift != null && target.getId().equals(shift.getCashierId())) {
                throw new BizException(30024, "当班收银员不可停用，请先完成交班");
            }
        }
        target.setStatus(active ? 1 : 0);
        userMapper.updateById(target);
        auditService.record(active ? "STAFF_ENABLE" : "STAFF_DISABLE", "staff", target.getId(),
                Map.of("name", target.getRealName()));
        Shift shift = findOpenShift(current);
        return toVo(target, membership, shift != null && target.getId().equals(shift.getCashierId()));
    }

    /** 设为当班收银员并开启新班次（须当前无 OPEN 班次） */
    @Transactional
    public ShiftInfoVo setOnDuty(String id) {
        CurrentUser current = Access.requirePerm("staff:duty:assign", "仅店长可设置当班收银员");
        SysUser target = requireStaffUser(current, id);
        StoreMember membership = requireMembership(current, target);
        if (target.getStatus() == null || target.getStatus() != 1) {
            throw new BizException(30025, "该店员不可当班");
        }
        // 店长也可以被设为当班收银员（单店人手紧张时店长顶班）；当班后即可收银并确认自己的班次
        Shift active = findOpenShift(current);
        if (active != null) {
            if (target.getId().equals(active.getCashierId())) {
                throw new BizException(30022, target.getRealName() + " 已是当班收银员");
            }
            SysUser oldCashier = userMapper.selectById(active.getCashierId());
            String oldName = oldCashier == null ? "当前收银员" : oldCashier.getRealName();
            throw new BizException(30023, "当前班次（" + oldName + "）尚未交班，请先由本人确认交班后再指定新当班收银员");
        }
        LocalDateTime now = LocalDateTime.now();
        Shift shift = new Shift();
        shift.setId(TimeUtil.newId("sh"));
        shift.setTenantId(current.tenantId());
        shift.setStoreId(current.storeId());
        shift.setCashierId(target.getId());
        shift.setStartAt(now);
        shift.setStatus("OPEN");
        shift.setOrderCount(0);
        shift.setReceivedAmount(0L);
        shift.setRefundAmount(0L);
        shift.setCreatedAt(now);
        shiftMapper.insert(shift);
        auditService.record("STAFF_SET_ON_DUTY", "staff", target.getId(), Map.of("name", target.getRealName()));
        return new ShiftInfoVo(shift.getId(), target.getId(), target.getRealName(), TimeUtil.fmt(now), 0);
    }

    private SysUser requireStaffUser(CurrentUser current, String id) {
        SysUser user = userMapper.selectById(id);
        if (user == null || !current.tenantId().equals(user.getTenantId())) {
            throw new BizException(30026, "店员不存在");
        }
        return user;
    }

    private StoreMember requireMembership(CurrentUser current, SysUser user) {
        StoreMember membership = memberMapper.selectOne(new LambdaQueryWrapper<StoreMember>()
                .eq(StoreMember::getTenantId, current.tenantId())
                .eq(StoreMember::getStoreId, current.storeId())
                .eq(StoreMember::getUserId, user.getId())
                .last("limit 1"));
        if (membership == null) {
            throw new BizException(30026, "店员不存在");
        }
        return membership;
    }

    private Shift findOpenShift(CurrentUser current) {
        return shiftMapper.selectOne(new LambdaQueryWrapper<Shift>()
                .eq(Shift::getTenantId, current.tenantId())
                .eq(Shift::getStoreId, current.storeId())
                .eq(Shift::getStatus, "OPEN")
                .orderByDesc(Shift::getStartAt)
                .last("limit 1"));
    }

    private StaffVo toVo(SysUser u, StoreMember m, boolean onDuty) {
        return new StaffVo(
                u.getId(), u.getRealName(),
                u.getPhone() != null ? u.getPhone() : u.getUsername(),
                "MANAGER".equalsIgnoreCase(m.getInStoreRole()) ? "manager" : "clerk",
                (u.getStatus() != null && u.getStatus() == 1) ? "active" : "disabled",
                onDuty,
                "—",
                TimeUtil.fmt(u.getCreatedAt())
        );
    }
}
