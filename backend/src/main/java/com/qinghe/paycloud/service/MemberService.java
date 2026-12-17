package com.qinghe.paycloud.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.qinghe.paycloud.auth.CurrentUser;
import com.qinghe.paycloud.common.Access;
import com.qinghe.paycloud.common.AuditService;
import com.qinghe.paycloud.common.BizException;
import com.qinghe.paycloud.common.TimeUtil;
import com.qinghe.paycloud.dto.StoreDtos.LevelReq;
import com.qinghe.paycloud.dto.StoreDtos.MemberCreateReq;
import com.qinghe.paycloud.dto.StoreDtos.MemberLogVo;
import com.qinghe.paycloud.dto.StoreDtos.MemberVo;
import com.qinghe.paycloud.dto.StoreDtos.RechargeReq;
import com.qinghe.paycloud.entity.Member;
import com.qinghe.paycloud.entity.MemberWalletTransaction;
import com.qinghe.paycloud.entity.Payment;
import com.qinghe.paycloud.entity.StoreOrder;
import com.qinghe.paycloud.mapper.MemberMapper;
import com.qinghe.paycloud.mapper.MemberWalletTransactionMapper;
import com.qinghe.paycloud.mapper.PaymentMapper;
import com.qinghe.paycloud.mapper.StoreOrderMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class MemberService {

    /** 单笔充值上限：1000 元 */
    private static final long MAX_RECHARGE_FEN = 100000L;

    private final MemberMapper memberMapper;
    private final MemberWalletTransactionMapper walletMapper;
    private final StoreOrderMapper orderMapper;
    private final PaymentMapper paymentMapper;
    private final MemberLevelService levelService;
    private final AuditService auditService;

    public MemberService(MemberMapper memberMapper, MemberWalletTransactionMapper walletMapper,
                         StoreOrderMapper orderMapper, PaymentMapper paymentMapper,
                         MemberLevelService levelService, AuditService auditService) {
        this.memberMapper = memberMapper;
        this.walletMapper = walletMapper;
        this.orderMapper = orderMapper;
        this.paymentMapper = paymentMapper;
        this.levelService = levelService;
        this.auditService = auditService;
    }

    public List<MemberVo> list() {
        CurrentUser current = Access.requirePerm("member:info:view", "无查看会员权限");
        List<Member> members = memberMapper.selectList(new LambdaQueryWrapper<Member>()
                .eq(Member::getTenantId, current.tenantId())
                .eq(Member::getStoreId, current.storeId())
                .orderByDesc(Member::getCreatedAt));
        return members.stream().map(m -> toVo(current, m)).toList();
    }

    public List<MemberLogVo> logs(String memberId) {
        CurrentUser current = Access.requirePerm("member:record:view", "无查看会员记录权限");
        Member member = requireMember(current, memberId);
        List<MemberWalletTransaction> txs = walletMapper.selectList(new LambdaQueryWrapper<MemberWalletTransaction>()
                .eq(MemberWalletTransaction::getTenantId, current.tenantId())
                .eq(MemberWalletTransaction::getMemberId, member.getId())
                .orderByDesc(MemberWalletTransaction::getCreatedAt));
        return txs.stream().map(tx -> {
            String type = switch (tx.getType()) {
                case "RECHARGE" -> "recharge";
                case "REFUND_REVERSE" -> "refund";
                default -> "consume";
            };
            String note;
            if ("RECHARGE".equals(tx.getType())) {
                note = "门店充值 · 扫码";
            } else if (tx.getOrderId() != null) {
                StoreOrder order = orderMapper.selectById(tx.getOrderId());
                String orderNo = order == null ? "" : order.getOrderNo();
                note = ("REFUND_REVERSE".equals(tx.getType()) ? "退款 · " : "消费 · ") + orderNo;
            } else {
                note = "消费";
            }
            return new MemberLogVo(tx.getId(), tx.getMemberId(), type, Math.abs(tx.getAmount()), note,
                    TimeUtil.fmt(tx.getCreatedAt()));
        }).toList();
    }

    @Transactional
    public MemberVo create(MemberCreateReq req) {
        CurrentUser current = Access.requirePerm("member:info:create", "无新建会员权限");
        String name = req.name().trim();
        String phone = req.phone().trim();
        String levelId = levelService.resolveLevelId(current.tenantId(), req.level());
        Long exists = memberMapper.selectCount(new LambdaQueryWrapper<Member>()
                .eq(Member::getTenantId, current.tenantId())
                .eq(Member::getPhone, phone));
        if (exists != null && exists > 0) {
            throw new BizException(30001, "该手机号已是会员");
        }
        Member member = new Member();
        member.setId(TimeUtil.newId("m"));
        member.setTenantId(current.tenantId());
        member.setMemberNo("M" + TimeUtil.newId("").toUpperCase());
        member.setName(name);
        member.setPhone(phone);
        member.setLevelId(levelId);
        member.setStoreId(current.storeId());
        member.setBalance(0L);
        member.setTotalConsumed(0L);
        member.setStatus(1);
        member.setCreatedAt(LocalDateTime.now());
        memberMapper.insert(member);
        return toVo(current, member);
    }

    @Transactional
    public MemberVo recharge(String memberId, RechargeReq req) {
        CurrentUser current = Access.requirePerm("member:balance:recharge", "无会员储值充值权限");
        requireMember(current, memberId);
        long amount = req.amount();
        if (amount > MAX_RECHARGE_FEN) {
            throw new BizException(30002, "单笔充值不超过 1000 元");
        }
        Member member = memberMapper.selectByIdForUpdate(memberId);
        long balanceAfter = member.getBalance() + amount;
        member.setBalance(balanceAfter);
        memberMapper.update(null, new LambdaUpdateWrapper<Member>()
                .eq(Member::getId, member.getId())
                .set(Member::getBalance, balanceAfter));

        String txId = TimeUtil.newId("ml");
        MemberWalletTransaction tx = new MemberWalletTransaction();
        tx.setId(txId);
        tx.setTenantId(current.tenantId());
        tx.setMemberId(member.getId());
        tx.setStoreId(current.storeId());
        tx.setType("RECHARGE");
        tx.setAmount(amount);
        tx.setBalanceAfter(balanceAfter);
        tx.setOperatorId(current.userId());
        tx.setIdempotencyKey("RECHARGE:" + txId);
        tx.setCreatedAt(LocalDateTime.now());
        walletMapper.insert(tx);
        return toVo(current, member);
    }

    @Transactional
    public MemberVo updateLevel(String memberId, LevelReq req) {
        CurrentUser current = Access.requirePerm("member:level:discount:edit", "仅店长可修改会员等级与折扣");
        Member member = requireMember(current, memberId);
        String oldName = levelService.toCnLevel(current.tenantId(), member.getLevelId());
        String levelId = levelService.resolveLevelId(current.tenantId(), req.level());
        member.setLevelId(levelId);
        memberMapper.update(null, new LambdaUpdateWrapper<Member>()
                .eq(Member::getId, member.getId())
                .set(Member::getLevelId, levelId));
        String newName = levelService.toCnLevel(current.tenantId(), levelId);
        auditService.record("MEMBER_LEVEL_EDIT", "member", member.getId(),
                Map.of("before", oldName, "after", newName));
        return toVo(current, member);
    }

    @Transactional
    public void delete(String memberId) {
        CurrentUser current = Access.requirePerm("member:info:delete", "仅店长可删除会员");
        // 第一句就是锁定读，避免普通查询先建立 REPEATABLE READ 快照，漏掉等待期间刚支付成功的订单。
        // 先锁订单再锁会员，与退款的加锁顺序一致。idx_orders_member 把锁限定在该会员的订单上。
        List<StoreOrder> related = orderMapper.selectList(new LambdaQueryWrapper<StoreOrder>()
                .eq(StoreOrder::getTenantId, current.tenantId())
                .eq(StoreOrder::getStoreId, current.storeId())
                .eq(StoreOrder::getMemberId, memberId)
                .in(StoreOrder::getStatus, List.of("SUCCESS", "REFUNDED", "PENDING"))
                .last("FOR UPDATE"));
        List<StoreOrder> pendingOrders = new ArrayList<>();
        for (StoreOrder relatedOrder : related) {
            if ("PENDING".equals(relatedOrder.getStatus())) {
                pendingOrders.add(relatedOrder);
            } else {
                throw new BizException(30003, "该会员有历史订单，不可删除");
            }
        }
        Member member = memberMapper.selectOne(new LambdaQueryWrapper<Member>()
                .eq(Member::getId, memberId)
                .eq(Member::getTenantId, current.tenantId())
                .eq(Member::getStoreId, current.storeId())
                .last("FOR UPDATE"));
        if (member == null) {
            throw new BizException(30004, "会员不存在");
        }
        for (StoreOrder pending : pendingOrders) {
            orderMapper.update(null, new LambdaUpdateWrapper<StoreOrder>()
                    .eq(StoreOrder::getId, pending.getId())
                    .eq(StoreOrder::getStatus, "PENDING")
                    .set(StoreOrder::getStatus, "CLOSED"));
            paymentMapper.update(null, new LambdaUpdateWrapper<Payment>()
                    .eq(Payment::getTenantId, current.tenantId())
                    .eq(Payment::getOrderId, pending.getId())
                    .eq(Payment::getStatus, "PENDING")
                    .set(Payment::getStatus, "FAILED"));
        }
        walletMapper.delete(new LambdaQueryWrapper<MemberWalletTransaction>()
                .eq(MemberWalletTransaction::getTenantId, current.tenantId())
                .eq(MemberWalletTransaction::getMemberId, member.getId()));
        memberMapper.deleteById(member.getId());
        auditService.record("MEMBER_DELETE", "member", member.getId(),
                Map.of("name", member.getName(), "phone", member.getPhone()));
    }

    private Member requireMember(CurrentUser current, String memberId) {
        Member member = memberMapper.selectById(memberId);
        if (member == null || !current.tenantId().equals(member.getTenantId())
                || !current.storeId().equals(member.getStoreId())) {
            throw new BizException(30004, "会员不存在");
        }
        return member;
    }

    private MemberVo toVo(CurrentUser current, Member m) {
        return new MemberVo(m.getId(), m.getName(), m.getPhone(),
                levelService.toCnLevel(current.tenantId(), m.getLevelId()), m.getBalance(),
                TimeUtil.fmt(m.getCreatedAt()));
    }
}
