package com.qinghe.paycloud.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.qinghe.paycloud.auth.CurrentUser;
import com.qinghe.paycloud.common.Access;
import com.qinghe.paycloud.common.AuditService;
import com.qinghe.paycloud.common.BizException;
import com.qinghe.paycloud.common.TimeUtil;
import com.qinghe.paycloud.dto.StoreDtos.CreateOrderReq;
import com.qinghe.paycloud.dto.StoreDtos.OrderItemReq;
import com.qinghe.paycloud.dto.StoreDtos.OrderVo;
import com.qinghe.paycloud.dto.StoreDtos.PaymentSimulateReq;
import com.qinghe.paycloud.dto.StoreDtos.RefundReq;
import com.qinghe.paycloud.dto.StoreDtos.RefundResult;
import com.qinghe.paycloud.entity.Member;
import com.qinghe.paycloud.entity.MemberWalletTransaction;
import com.qinghe.paycloud.entity.OrderEvent;
import com.qinghe.paycloud.entity.OrderItem;
import com.qinghe.paycloud.entity.Payment;
import com.qinghe.paycloud.entity.Product;
import com.qinghe.paycloud.entity.ProductStore;
import com.qinghe.paycloud.entity.Refund;
import com.qinghe.paycloud.entity.Shift;
import com.qinghe.paycloud.entity.Store;
import com.qinghe.paycloud.entity.StoreOrder;
import com.qinghe.paycloud.mapper.MemberMapper;
import com.qinghe.paycloud.mapper.MemberWalletTransactionMapper;
import com.qinghe.paycloud.mapper.OrderEventMapper;
import com.qinghe.paycloud.mapper.OrderItemMapper;
import com.qinghe.paycloud.mapper.PaymentMapper;
import com.qinghe.paycloud.mapper.ProductMapper;
import com.qinghe.paycloud.mapper.ProductStoreMapper;
import com.qinghe.paycloud.mapper.RefundMapper;
import com.qinghe.paycloud.mapper.ShiftMapper;
import com.qinghe.paycloud.mapper.StoreMapper;
import com.qinghe.paycloud.mapper.StoreOrderMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class OrderService {

    private final StoreOrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final ProductMapper productMapper;
    private final ProductStoreMapper productStoreMapper;
    private final MemberMapper memberMapper;
    private final MemberWalletTransactionMapper walletMapper;
    private final RefundMapper refundMapper;
    private final PaymentMapper paymentMapper;
    private final OrderEventMapper orderEventMapper;
    private final StoreMapper storeMapper;
    private final ShiftMapper shiftMapper;
    private final MemberLevelService levelService;
    private final OrderAssembler assembler;
    private final AuditService auditService;

    public OrderService(StoreOrderMapper orderMapper, OrderItemMapper orderItemMapper,
                        ProductMapper productMapper, ProductStoreMapper productStoreMapper,
                        MemberMapper memberMapper, MemberWalletTransactionMapper walletMapper,
                        RefundMapper refundMapper, PaymentMapper paymentMapper,
                        OrderEventMapper orderEventMapper, StoreMapper storeMapper, ShiftMapper shiftMapper,
                        MemberLevelService levelService, OrderAssembler assembler, AuditService auditService) {
        this.orderMapper = orderMapper;
        this.orderItemMapper = orderItemMapper;
        this.productMapper = productMapper;
        this.productStoreMapper = productStoreMapper;
        this.memberMapper = memberMapper;
        this.walletMapper = walletMapper;
        this.refundMapper = refundMapper;
        this.paymentMapper = paymentMapper;
        this.orderEventMapper = orderEventMapper;
        this.storeMapper = storeMapper;
        this.shiftMapper = shiftMapper;
        this.levelService = levelService;
        this.assembler = assembler;
        this.auditService = auditService;
    }

    /** 本店流水：需 flow:view（仅店长）；只列已支付成功与已退款订单 */
    public List<OrderVo> listOrders() {
        CurrentUser current = Access.requirePerm("flow:view", "仅店长可查看本店流水");
        List<StoreOrder> orders = orderMapper.selectList(new LambdaQueryWrapper<StoreOrder>()
                .eq(StoreOrder::getTenantId, current.tenantId())
                .eq(StoreOrder::getStoreId, current.storeId())
                .in(StoreOrder::getStatus, List.of("SUCCESS", "REFUNDED"))
                .orderByDesc(StoreOrder::getCreatedAt)
                .orderByDesc(StoreOrder::getId));
        return assembler.toVos(orders);
    }

    /** 收银下单：必须当班收银员、已开班、未售罄、商品/金额全部由服务端计算 */
    @Transactional
    public OrderVo createOrder(CreateOrderReq req) {
        CurrentUser current = Access.requirePerm("cashier:order:create", "无收银开单权限");
        if (req == null || req.items() == null || req.items().isEmpty()) {
            throw new BizException(10001, "请先选择商品");
        }
        String dbMethod = OrderAssembler.toDbMethod(req.method());
        if (dbMethod == null) {
            throw new BizException(10001, "支付方式不正确");
        }

        Shift activeShift = shiftMapper.selectOne(new LambdaQueryWrapper<Shift>()
                .eq(Shift::getTenantId, current.tenantId())
                .eq(Shift::getStoreId, current.storeId())
                .eq(Shift::getStatus, "OPEN")
                .orderByDesc(Shift::getStartAt)
                .last("limit 1"));
        if (activeShift == null) {
            throw new BizException(30010, "当前未开班，请店长先指定当班收银员");
        }
        if (!current.userId().equals(activeShift.getCashierId())) {
            throw new BizException(30011, "当前登录人不是当班收银员，暂不可开单");
        }

        Store store = storeMapper.selectById(current.storeId());
        if (store != null && LocalDate.now().equals(store.getSoldOutDate())) {
            throw new BizException(30012, "本店今日已标记售罄，暂不可开单");
        }

        LocalDateTime now = LocalDateTime.now();
        String orderId = TimeUtil.newId("o");
        String orderNoPrefix = "QH" + TimeUtil.compactDate(now.toLocalDate());
        Long todayCount = orderMapper.selectCount(new LambdaQueryWrapper<StoreOrder>()
                .eq(StoreOrder::getTenantId, current.tenantId())
                .likeRight(StoreOrder::getOrderNo, orderNoPrefix));
        String orderNo = orderNoPrefix + String.format("%04d", (todayCount == null ? 0 : todayCount) + 1);

        long subtotal = 0;
        List<Product> products = new ArrayList<>();
        List<Integer> qtys = new ArrayList<>();
        StringBuilder summary = new StringBuilder();
        for (OrderItemReq itemReq : req.items()) {
            if (itemReq == null || itemReq.productId() == null || itemReq.productId().isBlank()) {
                throw new BizException(10001, "商品信息不完整");
            }
            int qty = itemReq.qty() == null ? 0 : itemReq.qty();
            if (qty <= 0) {
                throw new BizException(10001, "商品数量必须大于 0");
            }
            Product product = productMapper.selectById(itemReq.productId());
            Long linked = productStoreMapper.selectCount(new LambdaQueryWrapper<ProductStore>()
                    .eq(ProductStore::getTenantId, current.tenantId())
                    .eq(ProductStore::getProductId, itemReq.productId())
                    .eq(ProductStore::getStoreId, current.storeId())
                    .eq(ProductStore::getStatus, 1));
            if (product == null || !current.tenantId().equals(product.getTenantId())
                    || !"ON".equals(product.getStatus()) || linked == null || linked == 0) {
                throw new BizException(30013, "商品不存在或已下架");
            }
            products.add(product);
            qtys.add(qty);
            subtotal += product.getPrice() * qty;
            if (summary.length() > 0) summary.append("、");
            summary.append(product.getName()).append("×").append(qty);
        }

        Member member = null;
        if (req.memberId() != null && !req.memberId().isBlank()) {
            member = memberMapper.selectById(req.memberId());
            if (member == null || !current.tenantId().equals(member.getTenantId())
                    || !current.storeId().equals(member.getStoreId())) {
                throw new BizException(30004, "会员不存在");
            }
        }
        long discount = member == null
                ? 0
                : Math.round(subtotal * (1 - levelService.discountRate(member.getLevelId())));
        long amount = subtotal - discount;

        if ("BALANCE".equals(dbMethod)) {
            if (member == null) {
                throw new BizException(30015, "会员储值支付需先识别会员");
            }
            if (member.getBalance() < amount) {
                throw new BizException(30016, "会员储值余额不足");
            }
        }

        StoreOrder order = new StoreOrder();
        order.setId(orderId);
        order.setTenantId(current.tenantId());
        order.setOrderNo(orderNo);
        order.setStoreId(current.storeId());
        order.setPayMethod(dbMethod);
        order.setItemSummary(summary.length() > 255 ? summary.substring(0, 255) : summary.toString());
        order.setOriginalAmount(subtotal);
        order.setDiscountAmount(discount);
        order.setReceivableAmount(amount);
        order.setFeeAmount(0L);
        order.setPaidAmount(amount);
        order.setStatus("PENDING");
        order.setMemberId(member == null ? null : member.getId());
        if (member != null) {
            order.setMemberLevelName(levelService.levelName(member.getLevelId()));
            order.setMemberDiscountRate(levelService.discountPercent(member.getLevelId()));
        }
        order.setCashierId(current.userId());
        order.setShiftId(activeShift.getId());
        order.setCreatedAt(now);
        orderMapper.insert(order);

        for (int i = 0; i < products.size(); i++) {
            Product p = products.get(i);
            int qty = qtys.get(i);
            OrderItem item = new OrderItem();
            item.setId(TimeUtil.newId("oi"));
            item.setTenantId(current.tenantId());
            item.setOrderId(orderId);
            item.setProductId(p.getId());
            item.setName(p.getName());
            item.setPrice(p.getPrice());
            item.setSpec(p.getSpec());
            item.setQty(qty);
            item.setAmount(p.getPrice() * qty);
            item.setCreatedAt(now);
            orderItemMapper.insert(item);
        }

        // 模拟支付：先落一条 PENDING 支付单，等收银员在「模拟支付」弹窗确认结果后再更新订单与支付流水
        Payment payment = new Payment();
        payment.setId(TimeUtil.newId("pay"));
        payment.setTenantId(current.tenantId());
        payment.setOrderId(orderId);
        payment.setPayMethod(dbMethod);
        payment.setAmount(amount);
        payment.setStatus("PENDING");
        payment.setIdempotencyKey("ORDER:" + orderId);
        payment.setCreatedAt(now);
        paymentMapper.insert(payment);

        saveOrderEvent(current.tenantId(), orderId, "STATUS_CHANGE", "PENDING", "创建订单，等待模拟支付");

        return assembler.toVo(order);
    }

    /**
     * 模拟支付回调：不接真实渠道，由收银员选择模拟成功/失败并写 payments / orders / order_events。
     * 成功：支付单 SUCCESS、订单 SUCCESS；储值支付在此时扣余额并写 CONSUME 流水。
     * 失败：支付单 FAILED、订单 CLOSED。
     */
    @Transactional
    public OrderVo simulatePayment(String paymentId, PaymentSimulateReq req) {
        CurrentUser current = Access.requirePerm("cashier:order:create", "无收银收款权限");
        Payment lookedUp = paymentMapper.selectById(paymentId);
        if (lookedUp == null || !current.tenantId().equals(lookedUp.getTenantId())) {
            throw new BizException(30040, "支付单不存在");
        }
        // 先锁订单再锁支付单，和退款、删除会员一样都是订单在会员之前，避免交叉死锁。
        // 并发的第二次请求会等到第一次提交，再看到已支付并直接返回。
        StoreOrder order = orderMapper.selectByIdForUpdate(lookedUp.getOrderId());
        if (order == null || !current.tenantId().equals(order.getTenantId())
                || !current.storeId().equals(order.getStoreId())) {
            throw new BizException(30040, "支付单不存在");
        }
        Payment payment = paymentMapper.selectOne(new LambdaQueryWrapper<Payment>()
                .eq(Payment::getId, lookedUp.getId())
                .last("FOR UPDATE"));
        if (payment == null || !current.tenantId().equals(payment.getTenantId())) {
            throw new BizException(30040, "支付单不存在");
        }
        if ("SUCCESS".equals(payment.getStatus()) && "SUCCESS".equals(order.getStatus())) {
            return toVo(order, payment);
        }
        if (!"PENDING".equals(payment.getStatus()) || !"PENDING".equals(order.getStatus())) {
            throw new BizException(30041, "支付单已结束，请重新发起收款");
        }
        if (!current.userId().equals(order.getCashierId())) {
            throw new BizException(30042, "仅下单收银员可操作支付");
        }
        // 交班会先锁班次再写快照；这里持有同一行锁，班次已 CLOSED 时不能再入账或扣储值
        Shift shift = order.getShiftId() == null ? null : shiftMapper.selectByIdForUpdate(order.getShiftId());
        if (shift == null || !current.tenantId().equals(shift.getTenantId())
                || !current.storeId().equals(shift.getStoreId()) || !"OPEN".equals(shift.getStatus())) {
            throw new BizException(30043, "该班次已交班，不能继续收款");
        }
        boolean success = req == null || !Boolean.FALSE.equals(req.success());
        LocalDateTime now = LocalDateTime.now();
        Member lockedMember = order.getMemberId() == null ? null : memberMapper.selectOne(
                new LambdaQueryWrapper<Member>().eq(Member::getId, order.getMemberId()).last("FOR UPDATE"));

        if (!success) {
            if (!markPaymentFinished(payment, order, "FAILED", "CLOSED", null)) {
                throw new BizException(30041, "支付单已结束，请重新发起收款");
            }
            saveOrderEvent(current.tenantId(), order.getId(), "PAY_CALLBACK", "FAILED", "模拟支付失败，订单关闭");
            return toVo(order, payment);
        }

        if ("BALANCE".equals(order.getPayMethod())) {
            if (lockedMember == null) {
                throw new BizException(30015, "会员不存在，无法完成储值支付");
            }
            if (lockedMember.getBalance() < payment.getAmount()) {
                throw new BizException(30016, "会员储值余额不足");
            }
            long balanceAfter = lockedMember.getBalance() - payment.getAmount();
            long totalConsumed = (lockedMember.getTotalConsumed() == null ? 0 : lockedMember.getTotalConsumed()) + payment.getAmount();
            memberMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<Member>()
                    .eq(Member::getId, lockedMember.getId())
                    .set(Member::getBalance, balanceAfter)
                    .set(Member::getTotalConsumed, totalConsumed));

            MemberWalletTransaction tx = new MemberWalletTransaction();
            tx.setId(TimeUtil.newId("ml"));
            tx.setTenantId(current.tenantId());
            tx.setMemberId(lockedMember.getId());
            tx.setStoreId(current.storeId());
            tx.setType("CONSUME");
            tx.setAmount(-payment.getAmount());
            tx.setBalanceAfter(balanceAfter);
            tx.setOrderId(order.getId());
            tx.setOperatorId(current.userId());
            tx.setIdempotencyKey("CONSUME:" + order.getId());
            tx.setCreatedAt(now);
            walletMapper.insert(tx);
        }

        if (!markPaymentFinished(payment, order, "SUCCESS", "SUCCESS", now)) {
            throw new BizException(30041, "支付单已结束，请重新发起收款");
        }
        saveOrderEvent(current.tenantId(), order.getId(), "PAY_CALLBACK", "SUCCESS",
                "模拟支付成功（" + payment.getPayMethod() + "）");
        return toVo(order, payment);
    }

    /**
     * 组装订单时带上当前事务已经锁定或更新的支付单。
     * 事务开头的普通查询会建立可重复读快照，后面再查 payments 可能仍是 PENDING。
     */
    private OrderVo toVo(StoreOrder order, Payment payment) {
        OrderVo vo = assembler.toVo(order);
        if (vo == null || payment == null) {
            return vo;
        }
        return new OrderVo(
                vo.id(), vo.orderNo(), vo.items(),
                vo.subtotal(), vo.discount(), vo.amount(),
                vo.method(), vo.memberId(), vo.memberName(),
                vo.status(), vo.cashierId(), vo.cashierName(),
                vo.createdAt(), vo.refundAt(), vo.refundBy(),
                payment.getId(), payment.getStatus(), vo.refundStatus());
    }

    /** 仅当支付单和订单都还是 PENDING 时才落终态，避免覆盖已关闭或已支付的单据。 */
    private boolean markPaymentFinished(Payment payment, StoreOrder order, String paymentStatus,
                                        String orderStatus, LocalDateTime paidAt) {
        var paymentUpdate = new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<Payment>()
                .eq(Payment::getId, payment.getId())
                .eq(Payment::getStatus, "PENDING")
                .set(Payment::getStatus, paymentStatus);
        if (paidAt != null) {
            paymentUpdate.set(Payment::getPaidAt, paidAt);
        }
        int paymentRows = paymentMapper.update(null, paymentUpdate);
        int orderRows = orderMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<StoreOrder>()
                .eq(StoreOrder::getId, order.getId())
                .eq(StoreOrder::getStatus, "PENDING")
                .set(StoreOrder::getStatus, orderStatus));
        if (paymentRows != 1 || orderRows != 1) {
            return false;
        }
        payment.setStatus(paymentStatus);
        payment.setPaidAt(paidAt);
        order.setStatus(orderStatus);
        return true;
    }

    private void saveOrderEvent(String tenantId, String orderId, String eventType, String statusCode, String description) {
        OrderEvent event = new OrderEvent();
        event.setId(TimeUtil.newId("oe"));
        event.setTenantId(tenantId);
        event.setOrderId(orderId);
        event.setEventType(eventType);
        event.setStatusCode(statusCode);
        event.setDescription(description);
        event.setCreatedAt(LocalDateTime.now());
        orderEventMapper.insert(event);
    }

    /** 店长持 refund:initiate 可直接退完的单笔上限（分）。超出须另一人持 refund:approve 复核。 */
    private static final long DIRECT_REFUND_LIMIT_FEN = 50000L;

    /**
     * 退款：需 refund:initiate。订单行锁后只有把 SUCCESS 条件更新为 REFUNDED 的一方能入账。
     * 实付不超过 500 元直接完成；超过则只落 PENDING 退款单，等 refund:approve 复核。
     */
    @Transactional
    public RefundResult refund(String orderId, RefundReq req) {
        CurrentUser current = Access.requirePerm("refund:initiate", "仅店长可操作退款");
        StoreOrder order = lockStoreOrder(orderId, current);
        if (!"SUCCESS".equals(order.getStatus())) {
            throw new BizException(30017, "该订单已退款");
        }
        if (activeRefund(current, order.getId()) != null) {
            throw new BizException(30019, "该订单已有退款单，不能重复退款");
        }
        LocalDateTime now = LocalDateTime.now();
        String reason = refundReason(req);
        long amount = order.getPaidAmount() == null ? 0L : order.getPaidAmount();
        if (amount > DIRECT_REFUND_LIMIT_FEN) {
            Refund refund = newRefund(current, order, amount, reason, "PENDING", null, now);
            refundMapper.insert(refund);
            saveOrderEvent(current.tenantId(), order.getId(), "STATUS_CHANGE", "PENDING",
                    "超过 500 元，已提交退款复核：" + reason);
            auditService.record("REFUND_SUBMIT", "order", order.getId(),
                    Map.of("orderNo", order.getOrderNo(), "amount", amount));
            return new RefundResult(assembler.toVo(order), true);
        }
        Refund refund = newRefund(current, order, amount, reason, "DONE", null, now);
        refundMapper.insert(refund);
        settleRefund(current, order, refund, reason, now);
        return new RefundResult(assembler.toVo(order), false);
    }

    /** 超额退款复核：需 refund:approve，且不能复核自己发起的退款。通过后才改订单并退回储值。 */
    @Transactional
    public OrderVo approveRefund(String orderId) {
        CurrentUser current = Access.requirePerm("refund:approve", "无退款复核权限");
        StoreOrder order = lockStoreOrder(orderId, current);
        if (!"SUCCESS".equals(order.getStatus())) {
            throw new BizException(30017, "该订单已退款");
        }
        Refund pending = pendingRefund(current, order.getId());
        if (pending == null) {
            throw new BizException(30021, "没有待复核的退款");
        }
        if (current.userId().equals(pending.getOperatorId())) {
            throw new BizException(20005, "退款发起与复核不能是同一人");
        }
        long amount = pending.getAmount() == null ? 0L : pending.getAmount();
        if (amount <= DIRECT_REFUND_LIMIT_FEN) {
            throw new BizException(30021, "该退款无需复核");
        }
        int claimed = refundMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<Refund>()
                .eq(Refund::getId, pending.getId())
                .eq(Refund::getTenantId, current.tenantId())
                .eq(Refund::getStatus, "PENDING")
                .set(Refund::getStatus, "DONE")
                .set(Refund::getApproverId, current.userId()));
        if (claimed != 1) {
            throw new BizException(30021, "没有待复核的退款");
        }
        pending.setStatus("DONE");
        pending.setApproverId(current.userId());
        String reason = pending.getReason() == null || pending.getReason().isBlank() ? "店长退款" : pending.getReason();
        settleRefund(current, order, pending, reason, LocalDateTime.now());
        return assembler.toVo(order);
    }

    /** 驳回超额退款：订单保持已支付，发起人可以重新提交。 */
    @Transactional
    public OrderVo rejectRefund(String orderId, RefundReq req) {
        CurrentUser current = Access.requirePerm("refund:approve", "无退款复核权限");
        String reason = req != null && req.reason() != null ? req.reason().trim() : "";
        if (reason.isEmpty()) {
            throw new BizException(10001, "请填写驳回原因");
        }
        StoreOrder order = lockStoreOrder(orderId, current);
        Refund pending = pendingRefund(current, order.getId());
        if (pending == null) {
            throw new BizException(30021, "没有待复核的退款");
        }
        if (current.userId().equals(pending.getOperatorId())) {
            throw new BizException(20005, "退款发起与复核不能是同一人");
        }
        int claimed = refundMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<Refund>()
                .eq(Refund::getId, pending.getId())
                .eq(Refund::getTenantId, current.tenantId())
                .eq(Refund::getStatus, "PENDING")
                .set(Refund::getStatus, "REJECTED")
                .set(Refund::getApproverId, current.userId()));
        if (claimed != 1) {
            throw new BizException(30021, "没有待复核的退款");
        }
        saveOrderEvent(current.tenantId(), order.getId(), "STATUS_CHANGE", "REJECTED", "退款复核驳回：" + reason);
        auditService.record("REFUND_REJECT", "order", order.getId(),
                Map.of("orderNo", order.getOrderNo(), "reason", reason));
        return assembler.toVo(order);
    }

    private StoreOrder lockStoreOrder(String orderId, CurrentUser current) {
        StoreOrder order = orderMapper.selectByIdForUpdate(orderId);
        if (order == null || !current.tenantId().equals(order.getTenantId())
                || !current.storeId().equals(order.getStoreId())) {
            throw new BizException(30018, "订单不存在");
        }
        return order;
    }

    /** 未结束的退款：待复核、已通过、已完成。驳回后可以重新发起。 */
    private Refund activeRefund(CurrentUser current, String orderId) {
        return refundMapper.selectOne(new LambdaQueryWrapper<Refund>()
                .eq(Refund::getTenantId, current.tenantId())
                .eq(Refund::getOrderId, orderId)
                .in(Refund::getStatus, List.of("PENDING", "APPROVED", "DONE"))
                .orderByDesc(Refund::getCreatedAt)
                .last("limit 1"));
    }

    private Refund pendingRefund(CurrentUser current, String orderId) {
        return refundMapper.selectOne(new LambdaQueryWrapper<Refund>()
                .eq(Refund::getTenantId, current.tenantId())
                .eq(Refund::getOrderId, orderId)
                .eq(Refund::getStatus, "PENDING")
                .orderByDesc(Refund::getCreatedAt)
                .last("limit 1"));
    }

    private static String refundReason(RefundReq req) {
        if (req != null && req.reason() != null && !req.reason().isBlank()) {
            return req.reason().trim();
        }
        return "店长退款";
    }

    private Refund newRefund(CurrentUser current, StoreOrder order, long amount, String reason,
                             String status, String approverId, LocalDateTime now) {
        Refund refund = new Refund();
        refund.setId(TimeUtil.newId("rf"));
        refund.setTenantId(current.tenantId());
        refund.setOrderId(order.getId());
        refund.setStoreId(current.storeId());
        refund.setAmount(amount);
        refund.setReason(reason);
        refund.setStatus(status);
        refund.setOperatorId(current.userId());
        refund.setApproverId(approverId);
        refund.setCreatedAt(now);
        return refund;
    }

    /**
     * 把仍为 SUCCESS 的订单改为 REFUNDED，并同步支付单与储值。
     * 条件更新影响行数为 0 时说明并发退款已经完成，整笔事务回滚。
     */
    private void settleRefund(CurrentUser current, StoreOrder order, Refund refund, String reason, LocalDateTime now) {
        int updated = orderMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<StoreOrder>()
                .eq(StoreOrder::getId, order.getId())
                .eq(StoreOrder::getTenantId, order.getTenantId())
                .eq(StoreOrder::getStatus, "SUCCESS")
                .set(StoreOrder::getStatus, "REFUNDED"));
        if (updated != 1) {
            throw new BizException(30017, "该订单已退款");
        }
        order.setStatus("REFUNDED");

        paymentMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<Payment>()
                .eq(Payment::getTenantId, current.tenantId())
                .eq(Payment::getOrderId, order.getId())
                .eq(Payment::getStatus, "SUCCESS")
                .set(Payment::getStatus, "REFUNDED"));
        saveOrderEvent(current.tenantId(), order.getId(), "STATUS_CHANGE", "REFUNDED", "退款完成：" + reason);
        creditBalance(current, order, refund, now);
        auditService.record("REFUND", "order", order.getId(),
                Map.of("orderNo", order.getOrderNo(), "amount", refund.getAmount() == null ? 0L : refund.getAmount()));
    }

    private void creditBalance(CurrentUser current, StoreOrder order, Refund refund, LocalDateTime now) {
        if (!"BALANCE".equals(order.getPayMethod()) || order.getMemberId() == null) {
            return;
        }
        Member member = memberMapper.selectOne(new LambdaQueryWrapper<Member>()
                .eq(Member::getId, order.getMemberId())
                .last("FOR UPDATE"));
        if (member == null) {
            return;
        }
        long paid = order.getPaidAmount() == null ? 0L : order.getPaidAmount();
        long balanceAfter = member.getBalance() + paid;
        memberMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<Member>()
                .eq(Member::getId, member.getId())
                .set(Member::getBalance, balanceAfter));

        MemberWalletTransaction tx = new MemberWalletTransaction();
        tx.setId(TimeUtil.newId("ml"));
        tx.setTenantId(current.tenantId());
        tx.setMemberId(member.getId());
        tx.setStoreId(current.storeId());
        tx.setType("REFUND_REVERSE");
        tx.setAmount(paid);
        tx.setBalanceAfter(balanceAfter);
        tx.setOrderId(order.getId());
        tx.setOperatorId(current.userId());
        tx.setIdempotencyKey("REFUND:" + refund.getId());
        tx.setCreatedAt(now);
        walletMapper.insert(tx);
    }
}
