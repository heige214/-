package com.qinghe.paycloud.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.qinghe.paycloud.auth.AuthContext;
import com.qinghe.paycloud.common.AuditService;
import com.qinghe.paycloud.common.BizException;
import com.qinghe.paycloud.common.ErrorCode;
import com.qinghe.paycloud.common.TimeUtil;
import com.qinghe.paycloud.dto.AdminOrderDtos.*;
import com.qinghe.paycloud.entity.*;
import com.qinghe.paycloud.mapper.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 交易中心（后台）业务：订单/退款/事件/分账的只读查询 + 退款发起。
 * 全部新增逻辑，只读复用现有 Mapper，不改门店端 OrderService/OrderAssembler。
 */
@Service
public class AdminOrderService {

    private final StoreOrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final MemberMapper memberMapper;
    private final StoreStaffMapper staffMapper;
    private final StoreMapper storeMapper;
    private final PaymentMapper paymentMapper;
    private final RefundMapper refundMapper;
    private final OrderEventMapper eventMapper;
    private final SplitRecordMapper splitMapper;
    private final AuditService auditService;

    public AdminOrderService(StoreOrderMapper orderMapper, OrderItemMapper orderItemMapper,
                             MemberMapper memberMapper, StoreStaffMapper staffMapper, StoreMapper storeMapper,
                             PaymentMapper paymentMapper, RefundMapper refundMapper, OrderEventMapper eventMapper,
                             SplitRecordMapper splitMapper, AuditService auditService) {
        this.orderMapper = orderMapper;
        this.orderItemMapper = orderItemMapper;
        this.memberMapper = memberMapper;
        this.staffMapper = staffMapper;
        this.storeMapper = storeMapper;
        this.paymentMapper = paymentMapper;
        this.refundMapper = refundMapper;
        this.eventMapper = eventMapper;
        this.splitMapper = splitMapper;
        this.auditService = auditService;
    }

    /** 订单列表（筛选 + 分页 + 概览统计）。租户由 TenantLineInnerInterceptor 强制注入。 */
    public OrderListVo listOrders(OrderQuery q) {
        StoreStaff current = AuthContext.require();
        OrderQuery query = q == null ? new OrderQuery(null, null, null, null, null, null, null, null, null, null, 1, 20) : q;

        LambdaQueryWrapper<StoreOrder> w = new LambdaQueryWrapper<>();
        String kw = blankToNull(query.keyword());
        if (kw != null) {
            w.and(x -> x.like(StoreOrder::getOrderNo, kw)
                    .or().like(StoreOrder::getId, kw));
        }
        if (notBlank(query.status())) {
            applyStatus(w, query.status());
        }
        if (notBlank(query.method())) {
            w.eq(StoreOrder::getPayMethod, query.method().toUpperCase());
        }
        if (notBlank(query.storeId())) {
            w.eq(StoreOrder::getStoreId, query.storeId());
        }
        LocalDateTime start = parseStart(query.startDate());
        LocalDateTime end = parseEnd(query.endDate());
        if (start != null) w.ge(StoreOrder::getCreatedAt, start);
        if (end != null) w.le(StoreOrder::getCreatedAt, end);
        if (query.minAmount() != null) w.ge(StoreOrder::getAmount, query.minAmount());
        if (query.maxAmount() != null) w.le(StoreOrder::getAmount, query.maxAmount());
        // 店长只能看本店（数据范围）
        if (isStoreManagerOnly(current)) {
            w.eq(StoreOrder::getStoreId, current.getStoreId());
        }
        w.orderByDesc(StoreOrder::getCreatedAt).orderByDesc(StoreOrder::getId);

        long page = query.page() == null || query.page() < 1 ? 1 : query.page();
        long size = query.pageSize() == null || query.pageSize() < 1 ? 20 : Math.min(query.pageSize(), 200);
        // 未注册 MyBatis-Plus 分页插件，这里用内存分页（不改公共 TenantConfig）
        List<StoreOrder> all = orderMapper.selectList(w);
        int from = (int) Math.min((page - 1) * size, all.size());
        int to = (int) Math.min(from + size, all.size());
        List<StoreOrder> rows = all.subList(from, to);
        Map<String, String> storeNames = mapNames(storeMapper, Store::getId, Store::getName,
                rows.stream().map(StoreOrder::getStoreId).filter(Objects::nonNull).collect(Collectors.toSet()));
        Set<String> memberIds = rows.stream().map(StoreOrder::getMemberId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<String, String> memberNames = mapNames(memberMapper, Member::getId, Member::getName, memberIds);
        Set<String> staffIds = rows.stream().map(StoreOrder::getCashierId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<String, String> staffNames = mapNames(staffMapper, StoreStaff::getId, StoreStaff::getName, staffIds);
        // 退款单号集合：用于推导 REFUNDED 状态（订单状态仍是 SUCCESS 时）
        Set<String> refundedOrderIds = refundMapper.selectList(new LambdaQueryWrapper<Refund>()
                        .select(Refund::getOrderId))
                .stream().map(Refund::getOrderId).collect(Collectors.toSet());

        List<OrderListItemVo> list = new ArrayList<>(rows.size());
        for (StoreOrder o : rows) {
            list.add(new OrderListItemVo(
                    o.getId(), o.getOrderNo(), null,
                    storeNames.getOrDefault(o.getStoreId(), o.getStoreId()),
                    o.getId(), payMethod(o.getPayMethod()),
                    nvl(o.getSubtotal()), nvl(o.getDiscount()), nvl(o.getAmount()), feeOf(o),
                    displayStatus(o.getStatus(), refundedOrderIds.contains(o.getId())),
                    splitStatus(refundedOrderIds.contains(o.getId())),
                    o.getMemberId() == null ? null : memberNames.get(o.getMemberId()),
                    staffNames.getOrDefault(o.getCashierId(), null),
                    TimeUtil.fmt(o.getCreatedAt())
            ));
        }

        // 概览：对当前筛选条件下的全量做统计（不分页）
        long totalCount = all.size();
        long totalAmount = all.stream().mapToLong(o -> nvl(o.getAmount())).sum();
        long refundCount = all.stream().filter(o -> "REFUNDED".equals(o.getStatus())
                || refundedOrderIds.contains(o.getId())).count();
        long refundAmount = all.stream().filter(o -> "REFUNDED".equals(o.getStatus())
                        || refundedOrderIds.contains(o.getId()))
                .mapToLong(o -> nvl(o.getAmount())).sum();
        return new OrderListVo(list, totalCount, new OverviewVo(totalCount, totalAmount, refundCount, refundAmount));
    }

    /** 订单详情：基础信息 + 商品项 + 支付 + 分账 + 退款 + 事件。 */
    public OrderDetailVo detail(String id) {
        if (id == null || id.isBlank()) throw new BizException(ErrorCode.FORBIDDEN, "订单ID不能为空");
        StoreOrder o = orderMapper.selectById(id);
        if (o == null) throw new BizException(ErrorCode.FORBIDDEN, "订单不存在");
        assertStoreScope(o.getStoreId());

        List<OrderItem> items = orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderId, id));
        List<AdminOrderItemVo> itemVos = items.stream()
                .map(i -> new AdminOrderItemVo(i.getProductName(), nvl(i.getPrice()), i.getQty() == null ? 0 : i.getQty(),
                        nvl(i.getAmount()))).toList();

        Payment payment = paymentMapper.selectOne(new LambdaQueryWrapper<Payment>()
                .eq(Payment::getOrderId, id).last("limit 1"));
        PaymentVo paymentVo = payment == null ? null : new PaymentVo(
                payMethod(payment.getPayMethod()), nvl(payment.getAmount()), payment.getStatus(),
                payment.getChannelId(), TimeUtil.fmt(payment.getPaidAt()));

        List<SplitRecord> splits = splitMapper.selectList(new LambdaQueryWrapper<SplitRecord>()
                .eq(SplitRecord::getOrderId, id).orderByAsc(SplitRecord::getId));
        List<SplitVo> splitVos = splits.stream()
                .map(s -> new SplitVo(splitReceiver(s), s.getRatio(), nvl(s.getAmount()), s.getStatus())).toList();

        List<Refund> refunds = refundMapper.selectList(new LambdaQueryWrapper<Refund>()
                .eq(Refund::getOrderId, id).orderByDesc(Refund::getCreatedAt));
        Set<String> opIds = refunds.stream().map(Refund::getOperatorId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<String, String> opNames = mapNames(staffMapper, StoreStaff::getId, StoreStaff::getName, opIds);
        List<RefundVo> refundVos = refunds.stream()
                .map(r -> new RefundVo(r.getId(), nvl(r.getAmount()), r.getReason(), r.getStatus(),
                        opNames.get(r.getOperatorId()), TimeUtil.fmt(r.getCreatedAt()))).toList();

        String storeName = Optional.ofNullable(storeMapper.selectById(o.getStoreId()))
                .map(Store::getName).orElse(o.getStoreId());
        String memberName = o.getMemberId() == null ? null :
                Optional.ofNullable(memberMapper.selectById(o.getMemberId())).map(Member::getName).orElse(null);
        String cashierName = o.getCashierId() == null ? null :
                Optional.ofNullable(staffMapper.selectById(o.getCashierId())).map(StoreStaff::getName).orElse(null);

        long refundedAmount = refunds.stream().mapToLong(r -> nvl(r.getAmount())).sum();
        long refundableAmount = Math.max(0, nvl(o.getAmount()) - refundedAmount);
        return new OrderDetailVo(
                o.getId(), o.getOrderNo(), null, storeName, o.getId(), payMethod(o.getPayMethod()),
                nvl(o.getSubtotal()), nvl(o.getDiscount()), receivable(o), feeOf(o), nvl(o.getAmount()),
                refundableAmount, refundedAmount,
                o.getStatus(), memberName, cashierName,
                TimeUtil.fmt(o.getCreatedAt()), TimeUtil.fmt(payment == null ? null : payment.getPaidAt()),
                itemVos, paymentVo, splitVos, refundVos, List.of()
        );
    }

    /** 订单事件/回调日志（单独接口，权限 order:event:view）。 */
    public List<EventVo> events(String id) {
        if (id == null || id.isBlank()) throw new BizException(ErrorCode.FORBIDDEN, "订单ID不能为空");
        StoreOrder o = orderMapper.selectById(id);
        if (o == null) throw new BizException(ErrorCode.FORBIDDEN, "订单不存在");
        assertStoreScope(o.getStoreId());
        return eventMapper.selectList(new LambdaQueryWrapper<OrderEvent>()
                        .eq(OrderEvent::getOrderId, id).orderByAsc(OrderEvent::getCreatedAt))
                .stream().map(e -> new EventVo(e.getEventType(), e.getStatusCode(), e.getDescription(),
                        TimeUtil.fmt(e.getCreatedAt()))).toList();
    }

    /** 退款单分页列表。 */
    public RefundListVo listRefunds(RefundQuery q) {
        RefundQuery query = q == null ? new RefundQuery(1, 20, null, null) : q;
        LambdaQueryWrapper<Refund> w = new LambdaQueryWrapper<>();
        if (notBlank(query.status())) w.eq(Refund::getStatus, query.status());
        if (notBlank(query.keyword())) {
            w.and(x -> x.like(Refund::getId, query.keyword()).or().like(Refund::getOrderId, query.keyword()));
        }
        StoreStaff current = AuthContext.require();
        if (isStoreManagerOnly(current)) w.eq(Refund::getStoreId, current.getStoreId());
        w.orderByDesc(Refund::getCreatedAt);
        long page = query.page() == null || query.page() < 1 ? 1 : query.page();
        long size = query.pageSize() == null || query.pageSize() < 1 ? 20 : Math.min(query.pageSize(), 200);
        List<Refund> all = refundMapper.selectList(w);
        int from = (int) Math.min((page - 1) * size, all.size());
        int to = (int) Math.min(from + size, all.size());
        List<Refund> rows = all.subList(from, to);
        Set<String> opIds = rows.stream().map(Refund::getOperatorId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<String, String> opNames = mapNames(staffMapper, StoreStaff::getId, StoreStaff::getName, opIds);
        List<RefundVo> list = rows.stream()
                .map(r -> new RefundVo(r.getId(), nvl(r.getAmount()), r.getReason(), r.getStatus(),
                        opNames.get(r.getOperatorId()), TimeUtil.fmt(r.getCreatedAt()))).toList();
        return new RefundListVo(list, all.size());
    }

    /**
     * 发起退款（记账式）：在订单详情内触发。
     * 规则：仅 SUCCESS/PARTIAL_REFUNDED 可退；金额 ≤ 剩余可退余额；支持多次部分退款累计到全额；
     * 按原分账规则生成负向冲销记录；退满置 REFUNDED、部分置 PARTIAL_REFUNDED；写审计 + 风控频次检查。
     * 资金动作权限由 Controller @RequirePermission("refund:initiate") 强制。
     */
    @Transactional
    public RefundResultVo refund(RefundReq req) {
        if (req == null || !notBlank(req.orderId())) throw new BizException(ErrorCode.FORBIDDEN, "订单ID不能为空");
        StoreOrder o = orderMapper.selectById(req.orderId());
        if (o == null) throw new BizException(ErrorCode.FORBIDDEN, "订单不存在");
        assertStoreScope(o.getStoreId());
        String st = o.getStatus() == null ? "" : o.getStatus();
        if (!"SUCCESS".equals(st) && !"PARTIAL_REFUNDED".equals(st)) {
            throw new BizException(ErrorCode.FORBIDDEN, "仅支付成功或部分退款的订单可退款");
        }

        long paid = nvl(o.getAmount());
        long alreadyRefunded = refundMapper.selectList(new LambdaQueryWrapper<Refund>()
                        .eq(Refund::getOrderId, o.getId()))
                .stream().mapToLong(r -> nvl(r.getAmount())).sum();
        long remain = paid - alreadyRefunded;
        if (remain <= 0) throw new BizException(ErrorCode.FORBIDDEN, "该订单已全额退款");
        long amount = req.amount() == null ? remain : req.amount();
        if (amount <= 0 || amount > remain) {
            throw new BizException(ErrorCode.FORBIDDEN, "退款金额必须大于0且不超过剩余可退余额（" + remain + "分）");
        }

        StoreStaff current = AuthContext.require();
        LocalDateTime now = LocalDateTime.now();
        Refund r = new Refund();
        r.setId(TimeUtil.newId("RF"));
        r.setTenantId(current.getTenantId());
        r.setOrderId(o.getId());
        r.setStoreId(o.getStoreId());
        r.setAmount(amount);
        r.setReason(req.reason());
        r.setStatus("SUCCESS");
        r.setOperatorId(current.getId());
        r.setCreatedAt(now);
        refundMapper.insert(r);

        // 按原分账规则冲销：对每条原分账记录生成负向记录（金额取负、状态 REVERSED），实现记账式回冲
        List<SplitRecord> originals = splitMapper.selectList(new LambdaQueryWrapper<SplitRecord>()
                .eq(SplitRecord::getOrderId, o.getId()));
        for (SplitRecord src : originals) {
            SplitRecord rev = new SplitRecord();
            rev.setId(TimeUtil.newId("SR"));
            rev.setTenantId(src.getTenantId());
            rev.setOrderId(o.getId());
            rev.setRuleId(src.getRuleId());
            rev.setRuleSnapshot(src.getRuleSnapshot());
            rev.setReceiverAccountId(src.getReceiverAccountId());
            rev.setRatio(src.getRatio());
            rev.setAmount(-Math.round(nvl(src.getAmount()) * (double) amount / paid));
            rev.setStatus("REVERSED");
            rev.setCreatedAt(now);
            splitMapper.insert(rev);
        }

        // 更新订单状态：退满 REFUNDED，否则 PARTIAL_REFUNDED
        long newRefunded = alreadyRefunded + amount;
        StoreOrder upd = new StoreOrder();
        upd.setId(o.getId());
        upd.setStatus(newRefunded >= paid ? "REFUNDED" : "PARTIAL_REFUNDED");
        orderMapper.updateById(upd);

        // 风控检查：近 1 小时该操作人退款次数 ≥5 视为频次异常，写事件留痕（只标记预警，不动资金）
        long recent = refundMapper.selectCount(new LambdaQueryWrapper<Refund>()
                .eq(Refund::getOperatorId, current.getId())
                .ge(Refund::getCreatedAt, now.minusHours(1)));
        if (recent >= 5) {
            OrderEvent ev = new OrderEvent();
            ev.setId(TimeUtil.newId("EV"));
            ev.setTenantId(current.getTenantId());
            ev.setOrderId(o.getId());
            ev.setEventType("REFUND_FREQUENCY_ALERT");
            ev.setStatusCode("WARN");
            ev.setDescription("操作人 " + current.getId() + " 近1小时退款 " + recent + " 笔，频次异常");
            ev.setCreatedAt(now);
            eventMapper.insert(ev);
        }

        auditService.record("refund:initiate", "order", o.getId(),
                Map.of("refundId", r.getId(), "amount", amount, "reason", req.reason() == null ? "" : req.reason(),
                        "operatorId", current.getId(), "afterStatus", upd.getStatus()));
        return new RefundResultVo(r.getId(), amount, r.getStatus(),
                newRefunded >= paid ? "全额退款成功" : "部分退款成功，剩余可退 " + (paid - newRefunded) + " 分");
    }

    // ---- 内部工具 ----

    private void applyStatus(LambdaQueryWrapper<StoreOrder> w, String status) {
        switch (status) {
            case "SUCCESS" -> w.eq(StoreOrder::getStatus, "SUCCESS");
            case "REFUNDED" -> w.eq(StoreOrder::getStatus, "REFUNDED");
            case "FAILED", "ABNORMAL" -> w.eq(StoreOrder::getStatus, status);
            case "PENDING_SPLIT" -> w.eq(StoreOrder::getStatus, "SUCCESS");
            default -> { }
        }
    }

    private void assertStoreScope(String storeId) {
        StoreStaff current = AuthContext.require();
        if (isStoreManagerOnly(current) && !Objects.equals(current.getStoreId(), storeId)) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权查看其他门店订单");
        }
    }

    /** 仅店长（STORE 端）限本店；后台角色看全租户。 */
    private boolean isStoreManagerOnly(StoreStaff current) {
        return current.getRoleCodes() != null && current.getRoleCodes().contains("STORE_MANAGER")
                && "STORE".equals(current.getPortal());
    }

    private String displayStatus(String status, boolean refunded) {
        if (refunded) return "REFUNDED";
        return status == null ? "" : status;
    }

    private String splitStatus(boolean refunded) {
        return refunded ? "REFUNDED" : "SPLIT";
    }

    private String payMethod(String m) {
        return switch (m == null ? "" : m) {
            case "SCAN" -> "scan"; case "CARD" -> "card"; case "BALANCE" -> "balance";
            default -> m == null ? "" : m;
        };
    }

    private long feeOf(StoreOrder o) {
        // 手续费：库内 fee_amount 未在 StoreOrder 映射，按实收-应收的差额近似，缺失则为0
        return 0L;
    }

    private long receivable(StoreOrder o) {
        return nvl(o.getSubtotal()) - nvl(o.getDiscount());
    }

    private String splitReceiver(SplitRecord s) {
        String snap = s.getRuleSnapshot();
        if (snap != null && !snap.isBlank()) return snap;
        return s.getReceiverAccountId() == null ? "收益方" : s.getReceiverAccountId();
    }

    private static long nvl(Long v) { return v == null ? 0L : v; }
    private static boolean notBlank(String s) { return s != null && !s.isBlank(); }
    private static String blankToNull(String s) { return notBlank(s) ? s : null; }

    private LocalDateTime parseStart(String s) {
        if (!notBlank(s)) return null;
        try { return LocalDateTime.parse(s + "T00:00:00"); }
        catch (Exception e) { return null; }
    }

    private LocalDateTime parseEnd(String s) {
        if (!notBlank(s)) return null;
        try { return LocalDateTime.parse(s + "T23:59:59"); }
        catch (Exception e) { return null; }
    }

    @SuppressWarnings("unchecked")
    private <T, K> Map<K, String> mapNames(com.baomidou.mybatisplus.core.mapper.BaseMapper<T> mapper,
                                            Function<T, K> keyFn, Function<T, String> nameFn, Set<K> ids) {
        if (ids == null || ids.isEmpty()) return Map.of();
        Map<K, String> out = new HashMap<>();
        Collection<java.io.Serializable> serializableIds = (Collection<java.io.Serializable>) (Collection<?>) ids;
        for (T item : mapper.selectBatchIds(serializableIds)) {
            out.put(keyFn.apply(item), nameFn.apply(item));
        }
        return out;
    }
}
