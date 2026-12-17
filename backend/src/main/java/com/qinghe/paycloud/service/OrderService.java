package com.qinghe.paycloud.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.qinghe.paycloud.auth.AuthContext;
import com.qinghe.paycloud.common.AuditService;
import com.qinghe.paycloud.common.BizException;
import com.qinghe.paycloud.common.TimeUtil;
import com.qinghe.paycloud.dto.StoreDtos.CreateOrderReq;
import com.qinghe.paycloud.dto.StoreDtos.OrderItemReq;
import com.qinghe.paycloud.dto.StoreDtos.OrderVo;
import com.qinghe.paycloud.dto.StoreDtos.RefundReq;
import com.qinghe.paycloud.entity.Member;
import com.qinghe.paycloud.entity.MemberLog;
import com.qinghe.paycloud.entity.OrderItem;
import com.qinghe.paycloud.entity.Product;
import com.qinghe.paycloud.entity.ProductStore;
import com.qinghe.paycloud.entity.Shift;
import com.qinghe.paycloud.entity.Store;
import com.qinghe.paycloud.entity.StoreOrder;
import com.qinghe.paycloud.entity.StoreStaff;
import com.qinghe.paycloud.mapper.MemberLogMapper;
import com.qinghe.paycloud.mapper.MemberMapper;
import com.qinghe.paycloud.mapper.OrderItemMapper;
import com.qinghe.paycloud.mapper.ProductMapper;
import com.qinghe.paycloud.mapper.ProductStoreMapper;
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
    private final MemberLogMapper memberLogMapper;
    private final StoreMapper storeMapper;
    private final ShiftMapper shiftMapper;
    private final OrderAssembler assembler;
    private final AuditService auditService;

    public OrderService(StoreOrderMapper orderMapper, OrderItemMapper orderItemMapper,
                        ProductMapper productMapper, ProductStoreMapper productStoreMapper, MemberMapper memberMapper,
                        MemberLogMapper memberLogMapper, StoreMapper storeMapper,
                        ShiftMapper shiftMapper, OrderAssembler assembler, AuditService auditService) {
        this.orderMapper = orderMapper;
        this.orderItemMapper = orderItemMapper;
        this.productMapper = productMapper; this.productStoreMapper = productStoreMapper;
        this.memberMapper = memberMapper;
        this.memberLogMapper = memberLogMapper;
        this.storeMapper = storeMapper;
        this.shiftMapper = shiftMapper;
        this.assembler = assembler;
        this.auditService = auditService;
    }

    /** 本店流水：仅店长可查看 */
    public List<OrderVo> listOrders() {
        StoreStaff staff = AuthContext.require();
        AuditService.requireManager(staff, "仅店长可查看本店流水");
        List<StoreOrder> orders = orderMapper.selectList(new LambdaQueryWrapper<StoreOrder>()
                .eq(StoreOrder::getStoreId, staff.getStoreId())
                .orderByDesc(StoreOrder::getCreatedAt)
                .orderByDesc(StoreOrder::getId));
        return assembler.toVos(orders);
    }

    /** 收银下单：必须当班收银员、已开班、未售罄、商品/金额全部由服务端计算 */
    @Transactional
    public OrderVo createOrder(CreateOrderReq req) {
        StoreStaff staff = AuthContext.require();
        if (req == null || req.items() == null || req.items().isEmpty()) {
            throw new BizException(10001, "请先选择商品");
        }
        String method = req.method() == null ? "" : req.method().trim();
        String dbMethod = switch (method) { case "scan" -> "SCAN"; case "card" -> "CARD"; case "balance" -> "BALANCE"; default -> method; };
        if (!List.of("scan", "card", "balance").contains(method)) {
            throw new BizException(10001, "支付方式不正确");
        }

        Shift activeShift = shiftMapper.selectOne(new LambdaQueryWrapper<Shift>()
                .eq(Shift::getStoreId, staff.getStoreId())
                .eq(Shift::getStatus, "OPEN")
                .orderByDesc(Shift::getStartedAt)
                .last("limit 1"));
        if (activeShift == null) {
            throw new BizException(30010, "当前未开班，请店长先指定当班收银员");
        }
        if (!activeShift.getCashierId().equals(staff.getId())) {
            throw new BizException(30011, "当前登录人不是当班收银员，暂不可开单");
        }

        Store store = storeMapper.selectById(staff.getStoreId());
        if (store != null && LocalDate.now().equals(store.getSoldOutDate())) {
            throw new BizException(30012, "本店今日已标记售罄，暂不可开单");
        }

        LocalDateTime now = LocalDateTime.now();
        String orderId = TimeUtil.newId("o");
        String orderNoPrefix = "QH" + TimeUtil.compactDate(now.toLocalDate());
        Long todayCount = orderMapper.selectCount(new LambdaQueryWrapper<StoreOrder>()
                .likeRight(StoreOrder::getOrderNo, orderNoPrefix));
        String orderNo = orderNoPrefix + String.format("%04d", (todayCount == null ? 0 : todayCount) + 1);

        long subtotal = 0;
        List<Product> products = new ArrayList<>();
        List<Integer> qtys = new ArrayList<>();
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
                    .eq(ProductStore::getProductId, itemReq.productId())
                    .eq(ProductStore::getStoreId, staff.getStoreId()));
            if (product == null || linked == null || linked == 0
                    || !"ON".equals(product.getStatus())) {
                throw new BizException(30013, "商品不存在或已下架");
            }
            products.add(product);
            qtys.add(qty);
            subtotal += product.getPrice() * qty;
        }

        Member member = null;
        if (req.memberId() != null && !req.memberId().isBlank()) {
            member = memberMapper.selectById(req.memberId());
            if (member == null || !staff.getStoreId().equals(member.getStoreId())) {
                throw new BizException(30004, "会员不存在");
            }
        }
        long discount = member == null
                ? 0
                : Math.round(subtotal * (1 - MemberService.discountRate(member.getLevel())));
        long amount = subtotal - discount;

        if ("balance".equals(method)) {
            if (member == null) {
                throw new BizException(30015, "会员储值支付需先识别会员");
            }
            if (member.getBalance() < amount) {
                throw new BizException(30016, "会员储值余额不足");
            }
        }

        StoreOrder order = new StoreOrder();
        order.setId(orderId);
        order.setStoreId(staff.getStoreId());
        order.setOrderNo(orderNo);
        order.setShiftId(activeShift.getId());
        order.setMemberId(member == null ? null : member.getId());
        order.setSubtotal(subtotal);
        order.setDiscount(discount);
        order.setAmount(amount);
        order.setPayMethod(dbMethod);
        order.setStatus("SUCCESS");
        order.setCashierId(staff.getId());
        order.setCreatedAt(now);
        orderMapper.insert(order);

        for (int i = 0; i < products.size(); i++) {
            Product p = products.get(i);
            int qty = qtys.get(i);
            OrderItem item = new OrderItem();
            item.setId(TimeUtil.newId("oi"));
            item.setOrderId(orderId);
            item.setProductId(p.getId());
            item.setProductName(p.getName());
            item.setPrice(p.getPrice());
            item.setQty(qty);
            item.setAmount(p.getPrice() * qty);
            if (item.getTenantId() == null) item.setTenantId(staff.getTenantId());
            orderItemMapper.insert(item);
        }

        if ("balance".equals(method) && member != null) {
            long balanceAfter = member.getBalance() - amount;
            member.setBalance(balanceAfter);
            memberMapper.updateById(member);
            MemberLog log = new MemberLog();
            log.setId(TimeUtil.newId("ml"));
            log.setStoreId(staff.getStoreId());
            log.setMemberId(member.getId());
            log.setType("CONSUME");
            log.setAmount(amount);
            log.setBalanceAfter(balanceAfter);
            log.setOrderId(orderId);
            log.setNote("消费 · " + orderNo);
            log.setCreatedBy(staff.getId());
            log.setOperatorId(staff.getId());
            log.setIdempotencyKey(TimeUtil.newId("idem"));
            log.setCreatedAt(now);
            memberLogMapper.insert(log);
        }

        return assembler.toVo(order);
    }

    /** 退款：仅店长；储值支付原路退回余额并记流水 */
    @Transactional
    public OrderVo refund(String orderId, RefundReq req) {
        StoreStaff staff = AuthContext.require();
        AuditService.requireManager(staff, "仅店长可操作退款");
        StoreOrder order = orderMapper.selectById(orderId);
        if (order == null || !staff.getStoreId().equals(order.getStoreId())) {
            throw new BizException(30018, "订单不存在");
        }
        if (!"SUCCESS".equals(order.getStatus())) {
            throw new BizException(30017, "该订单已退款");
        }
        LocalDateTime now = LocalDateTime.now();
        String reason = req != null && req.reason() != null && !req.reason().isBlank() ? req.reason().trim() : "店长退款";
        order.setStatus("REFUNDED");
        order.setRefundAt(now);
        order.setRefundBy(staff.getId());
        order.setRefundReason(reason);
        orderMapper.updateById(order);

        if ("BALANCE".equals(order.getPayMethod()) && order.getMemberId() != null) {
            Member member = memberMapper.selectById(order.getMemberId());
            if (member != null) {
                long balanceAfter = member.getBalance() + order.getAmount();
                member.setBalance(balanceAfter);
                memberMapper.updateById(member);
                MemberLog log = new MemberLog();
                log.setId(TimeUtil.newId("ml"));
                log.setStoreId(staff.getStoreId());
                log.setMemberId(member.getId());
                log.setType("REFUND_REVERSE");
                log.setAmount(order.getAmount());
                log.setBalanceAfter(balanceAfter);
                log.setOrderId(order.getId());
                log.setNote("退款 · " + order.getOrderNo());
                log.setCreatedBy(staff.getId());
                log.setOperatorId(staff.getId());
                log.setIdempotencyKey(TimeUtil.newId("idem"));
                log.setCreatedAt(now);
                memberLogMapper.insert(log);
            }
        }
        auditService.record("REFUND", "order", order.getId(),
                Map.of("orderNo", order.getOrderNo(), "amount", order.getAmount()));
        return assembler.toVo(order);
    }
}
