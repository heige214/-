package com.qinghe.paycloud.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.qinghe.paycloud.common.TimeUtil;
import com.qinghe.paycloud.dto.StoreDtos.OrderItemVo;
import com.qinghe.paycloud.dto.StoreDtos.OrderVo;
import com.qinghe.paycloud.entity.Member;
import com.qinghe.paycloud.entity.OrderItem;
import com.qinghe.paycloud.entity.Payment;
import com.qinghe.paycloud.entity.Refund;
import com.qinghe.paycloud.entity.StoreOrder;
import com.qinghe.paycloud.entity.SysUser;
import com.qinghe.paycloud.mapper.MemberMapper;
import com.qinghe.paycloud.mapper.OrderItemMapper;
import com.qinghe.paycloud.mapper.PaymentMapper;
import com.qinghe.paycloud.mapper.RefundMapper;
import com.qinghe.paycloud.mapper.SysUserMapper;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 把 orders + order_items + refunds + 会员/员工姓名 组装成前端使用的 OrderVo（字段保持旧接口形状）。
 */
@Component
public class OrderAssembler {

    private final OrderItemMapper orderItemMapper;
    private final MemberMapper memberMapper;
    private final SysUserMapper userMapper;
    private final RefundMapper refundMapper;
    private final PaymentMapper paymentMapper;

    public OrderAssembler(OrderItemMapper orderItemMapper, MemberMapper memberMapper,
                          SysUserMapper userMapper, RefundMapper refundMapper, PaymentMapper paymentMapper) {
        this.orderItemMapper = orderItemMapper;
        this.memberMapper = memberMapper;
        this.userMapper = userMapper;
        this.refundMapper = refundMapper;
        this.paymentMapper = paymentMapper;
    }

    public List<OrderVo> toVos(List<StoreOrder> orders) {
        if (orders == null || orders.isEmpty()) {
            return List.of();
        }
        List<String> orderIds = orders.stream().map(StoreOrder::getId).toList();
        List<OrderItem> items = orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .in(OrderItem::getOrderId, orderIds));
        Map<String, List<OrderItemVo>> itemMap = new HashMap<>();
        for (OrderItem item : items) {
            itemMap.computeIfAbsent(item.getOrderId(), k -> new ArrayList<>())
                    .add(new OrderItemVo(item.getName(), item.getPrice(), item.getQty()));
        }

        List<Refund> refunds = refundMapper.selectList(new LambdaQueryWrapper<Refund>()
                .in(Refund::getOrderId, orderIds)
                .orderByDesc(Refund::getCreatedAt));
        Map<String, Refund> doneRefunds = new HashMap<>();
        Map<String, Refund> pendingRefunds = new HashMap<>();
        for (Refund refund : refunds) {
            if ("DONE".equals(refund.getStatus())) {
                doneRefunds.putIfAbsent(refund.getOrderId(), refund);
            } else if ("PENDING".equals(refund.getStatus())) {
                pendingRefunds.putIfAbsent(refund.getOrderId(), refund);
            }
        }

        List<Payment> payments = paymentMapper.selectList(new LambdaQueryWrapper<Payment>()
                .in(Payment::getOrderId, orderIds)
                .orderByDesc(Payment::getCreatedAt));
        Map<String, Payment> paymentMap = new HashMap<>();
        for (Payment payment : payments) {
            paymentMap.putIfAbsent(payment.getOrderId(), payment);
        }

        Set<String> memberIds = new HashSet<>();
        Set<String> userIds = new HashSet<>();
        for (StoreOrder o : orders) {
            if (o.getMemberId() != null) memberIds.add(o.getMemberId());
            if (o.getCashierId() != null) userIds.add(o.getCashierId());
            Refund r = doneRefunds.get(o.getId());
            if (r != null && r.getOperatorId() != null) userIds.add(r.getOperatorId());
        }
        Map<String, String> memberNames = new HashMap<>();
        if (!memberIds.isEmpty()) {
            for (Member m : memberMapper.selectBatchIds(memberIds)) {
                memberNames.put(m.getId(), m.getName());
            }
        }
        Map<String, String> userNames = new HashMap<>();
        if (!userIds.isEmpty()) {
            for (SysUser u : userMapper.selectBatchIds(userIds)) {
                userNames.put(u.getId(), u.getRealName());
            }
        }

        List<OrderVo> result = new ArrayList<>(orders.size());
        for (StoreOrder o : orders) {
            Refund done = doneRefunds.get(o.getId());
            Refund pending = pendingRefunds.get(o.getId());
            Payment payment = paymentMap.get(o.getId());
            String refundStatus = pending != null ? "PENDING" : (done != null ? "DONE" : null);
            result.add(new OrderVo(
                    o.getId(), o.getOrderNo(),
                    itemMap.getOrDefault(o.getId(), List.of()),
                    o.getOriginalAmount() == null ? 0 : o.getOriginalAmount(),
                    o.getDiscountAmount() == null ? 0 : o.getDiscountAmount(),
                    o.getPaidAmount() == null ? 0 : o.getPaidAmount(),
                    toClientMethod(o.getPayMethod()),
                    o.getMemberId(),
                    o.getMemberId() == null ? null : memberNames.get(o.getMemberId()),
                    toClientStatus(o.getStatus()),
                    o.getCashierId(),
                    userNames.getOrDefault(o.getCashierId(), "未知"),
                    TimeUtil.fmt(o.getCreatedAt()),
                    done == null ? null : TimeUtil.fmt(done.getCreatedAt()),
                    done == null ? null : userNames.getOrDefault(done.getOperatorId(), done.getOperatorId()),
                    payment == null ? null : payment.getId(),
                    payment == null ? null : payment.getStatus(),
                    refundStatus
            ));
        }
        return result;
    }

    public OrderVo toVo(StoreOrder order) {
        List<OrderVo> list = toVos(List.of(order));
        return list.isEmpty() ? null : list.get(0);
    }

    public static String toClientMethod(String dbMethod) {
        if (dbMethod == null) return "scan";
        return switch (dbMethod) {
            case "CARD" -> "card";
            case "BALANCE" -> "balance";
            default -> "scan";
        };
    }

    public static String toDbMethod(String clientMethod) {
        if (clientMethod == null) return null;
        return switch (clientMethod) {
            case "card" -> "CARD";
            case "balance" -> "BALANCE";
            case "scan" -> "SCAN";
            default -> null;
        };
    }

    public static String toClientStatus(String dbStatus) {
        if (dbStatus == null) return "pending";
        return switch (dbStatus) {
            case "REFUNDED" -> "refunded";
            case "SUCCESS" -> "paid";
            case "PENDING" -> "pending";
            default -> "closed";
        };
    }
}
