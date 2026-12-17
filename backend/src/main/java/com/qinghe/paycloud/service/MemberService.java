package com.qinghe.paycloud.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.qinghe.paycloud.auth.AuthContext;
import com.qinghe.paycloud.common.AuditService;
import com.qinghe.paycloud.common.BizException;
import com.qinghe.paycloud.common.TimeUtil;
import com.qinghe.paycloud.dto.StoreDtos.LevelReq;
import com.qinghe.paycloud.dto.StoreDtos.MemberCreateReq;
import com.qinghe.paycloud.dto.StoreDtos.MemberLogVo;
import com.qinghe.paycloud.dto.StoreDtos.MemberVo;
import com.qinghe.paycloud.dto.StoreDtos.RechargeReq;
import com.qinghe.paycloud.entity.Member;
import com.qinghe.paycloud.entity.MemberLog;
import com.qinghe.paycloud.entity.StoreOrder;
import com.qinghe.paycloud.entity.StoreStaff;
import com.qinghe.paycloud.mapper.MemberLogMapper;
import com.qinghe.paycloud.mapper.MemberMapper;
import com.qinghe.paycloud.mapper.StoreOrderMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class MemberService {

    /** 单笔充值上限：1000 元 */
    private static final long MAX_RECHARGE_FEN = 100000L;

    private final MemberMapper memberMapper;
    private final MemberLogMapper memberLogMapper;
    private final StoreOrderMapper orderMapper;
    private final AuditService auditService;

    public MemberService(MemberMapper memberMapper, MemberLogMapper memberLogMapper,
                         StoreOrderMapper orderMapper, AuditService auditService) {
        this.memberMapper = memberMapper;
        this.memberLogMapper = memberLogMapper;
        this.orderMapper = orderMapper;
        this.auditService = auditService;
    }

    public List<MemberVo> list() {
        StoreStaff staff = AuthContext.require();
        List<Member> members = memberMapper.selectList(new LambdaQueryWrapper<Member>()
                .eq(Member::getStoreId, staff.getStoreId())
                .orderByDesc(Member::getCreatedAt));
        return members.stream().map(this::toVo).toList();
    }

    public List<MemberLogVo> logs(String memberId) {
        StoreStaff staff = AuthContext.require();
        Member member = requireMember(staff.getStoreId(), memberId);
        List<MemberLog> logs = memberLogMapper.selectList(new LambdaQueryWrapper<MemberLog>()
                .eq(MemberLog::getStoreId, staff.getStoreId())
                .eq(MemberLog::getMemberId, member.getId())
                .orderByDesc(MemberLog::getCreatedAt));
        return logs.stream()
                .map(l -> new MemberLogVo(l.getId(), l.getMemberId(), l.getType(), l.getAmount(), l.getNote(), TimeUtil.fmt(l.getCreatedAt())))
                .toList();
    }

    @Transactional
    public MemberVo create(MemberCreateReq req) {
        StoreStaff staff = AuthContext.require();
        String name = req.name().trim();
        String phone = req.phone().trim();
        String level = toDbLevel(req.level());
        Long exists = memberMapper.selectCount(new LambdaQueryWrapper<Member>()
                .eq(Member::getStoreId, staff.getStoreId())
                .eq(Member::getPhone, phone));
        if (exists != null && exists > 0) {
            throw new BizException(30001, "该手机号已是会员");
        }
        Member member = new Member();
        member.setId(TimeUtil.newId("m"));
        member.setMemberNo("M" + System.currentTimeMillis());
        member.setStatus(1);
        member.setStoreId(staff.getStoreId());
        member.setName(name);
        member.setPhone(phone);
        member.setLevel(level);
        member.setBalance(0L);
        member.setCreatedAt(LocalDateTime.now());
        memberMapper.insert(member);
        return toVo(member);
    }

    @Transactional
    public MemberVo recharge(String memberId, RechargeReq req) {
        StoreStaff staff = AuthContext.require();
        Member member = requireMember(staff.getStoreId(), memberId);
        long amount = req.amount();
        if (amount > MAX_RECHARGE_FEN) {
            throw new BizException(30002, "单笔充值不超过 1000 元");
        }
        long balanceAfter = member.getBalance() + amount;
        member.setBalance(balanceAfter);
        memberMapper.update(null, new LambdaUpdateWrapper<Member>()
                .eq(Member::getId, member.getId())
                .set(Member::getBalance, balanceAfter));
        MemberLog log = new MemberLog();
        log.setId(TimeUtil.newId("ml"));
        log.setStoreId(staff.getStoreId());
        log.setMemberId(member.getId());
        log.setType("RECHARGE");
        log.setAmount(amount);
        log.setBalanceAfter(balanceAfter);
        log.setNote("门店充值 · 扫码");
        log.setCreatedBy(staff.getId());
        log.setOperatorId(staff.getId());
        log.setIdempotencyKey(TimeUtil.newId("idem"));
        log.setCreatedAt(LocalDateTime.now());
        memberLogMapper.insert(log);
        return toVo(member);
    }

    @Transactional
    public MemberVo updateLevel(String memberId, LevelReq req) {
        StoreStaff staff = AuthContext.require();
        AuditService.requireManager(staff, "仅店长可修改会员等级与折扣");
        Member member = requireMember(staff.getStoreId(), memberId);
        String oldLevel = member.getLevel();
        String newLevel = toDbLevel(req.level());
        memberMapper.update(null, new LambdaUpdateWrapper<Member>()
                .eq(Member::getId, member.getId())
                .set(Member::getLevel, newLevel));
        member.setLevel(newLevel);
        auditService.record("MEMBER_LEVEL_EDIT", "member", member.getId(),
                Map.of("before", oldLevel, "after", newLevel));
        return toVo(member);
    }

    @Transactional
    public void delete(String memberId) {
        StoreStaff staff = AuthContext.require();
        AuditService.requireManager(staff, "仅店长可删除会员");
        Member member = requireMember(staff.getStoreId(), memberId);
        Long orderCount = orderMapper.selectCount(new LambdaQueryWrapper<StoreOrder>()
                .eq(StoreOrder::getStoreId, staff.getStoreId())
                .eq(StoreOrder::getMemberId, member.getId()));
        if (orderCount != null && orderCount > 0) {
            throw new BizException(30003, "该会员有历史订单，不可删除");
        }
        memberLogMapper.delete(new LambdaQueryWrapper<MemberLog>().eq(MemberLog::getMemberId, member.getId()));
        memberMapper.deleteById(member.getId());
        auditService.record("MEMBER_DELETE", "member", member.getId(), Map.of("name", member.getName(), "phone", member.getPhone()));
    }

    private Member requireMember(String storeId, String memberId) {
        Member member = memberMapper.selectById(memberId);
        if (member == null || !storeId.equals(member.getStoreId())) {
            throw new BizException(30004, "会员不存在");
        }
        return member;
    }

    public static String toDbLevel(String level) {
        if (level == null) {
            return "NORMAL";
        }
        return switch (level.trim()) {
            case "银卡", "SILVER", "silver" -> "SILVER";
            case "金卡", "GOLD", "gold" -> "GOLD";
            default -> "NORMAL";
        };
    }

    public static String toCnLevel(String dbLevel) {
        if (dbLevel == null) {
            return "普通";
        }
        return switch (dbLevel) {
            case "SILVER" -> "银卡";
            case "GOLD" -> "金卡";
            default -> "普通";
        };
    }

    public static double discountRate(String dbLevel) {
        return switch (dbLevel == null ? "NORMAL" : dbLevel) {
            case "SILVER" -> 0.95;
            case "GOLD" -> 0.9;
            default -> 1.0;
        };
    }

    private MemberVo toVo(Member m) {
        return new MemberVo(m.getId(), m.getName(), m.getPhone(), toCnLevel(m.getLevel()), m.getBalance(), TimeUtil.fmt(m.getCreatedAt()));
    }
}
