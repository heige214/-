package com.qinghe.paycloud.dto;

import java.util.List;

/**
 * 交易中心（后台 ADMIN）请求/响应 DTO 聚合类。
 * 字段名与前端 adminOrders.ts / TransactionView.vue 对齐，金额单位一律「分」，
 * 时间统一 yyyy-MM-dd HH:mm:ss。本类为新增，不改动门店端 StoreDtos。
 */
public final class AdminOrderDtos {

    private AdminOrderDtos() {
    }

    /** 订单列表查询参数 */
    public record OrderQuery(
            String keyword,      // 订单号 / 会员名 / 流水号 / 门店名
            String status,       // ALL/SUCCESS/PENDING_SPLIT/REFUNDED/FAILED/ABNORMAL
            String method,       // SCAN/CARD/BALANCE
            String startDate,    // yyyy-MM-dd
            String endDate,
            String subjectId,    // 主体/租户过滤（可选，默认当前租户）
            String storeId,      // 门店过滤
            String channelId,    // 渠道过滤
            Long minAmount,      // 金额区间（分）
            Long maxAmount,
            Integer page,        // 从 1 开始
            Integer pageSize
    ) {
    }

    /** 概览统计：当前筛选条件下的总笔数与总金额 */
    public record OverviewVo(long totalCount, long totalAmount, long refundCount, long refundAmount) {
    }

    /** 订单列表项（含分账状态） */
    public record OrderListItemVo(
            String id, String orderNo, String tradeNo,
            String storeName, String channelId, String payMethod,
            long originalAmount, long discountAmount, long paidAmount, long feeAmount,
            String status, String splitStatus,
            String memberName, String cashierName, String createdAt
    ) {
    }

    /** 订单列表响应：列表 + 总数 + 概览 */
    public record OrderListVo(List<OrderListItemVo> list, long total, OverviewVo overview) {
    }

    /** 商品项 */
    public record AdminOrderItemVo(String name, long price, int qty, long amount) {
    }

    /** 支付信息 */
    public record PaymentVo(String payMethod, long amount, String status, String channelId, String paidAt) {
    }

    /** 退款记录 */
    public record RefundVo(String id, long amount, String reason, String status, String operatorName, String createdAt) {
    }

    /** 分账明细（收益方比例与金额） */
    public record SplitVo(String receiver, Integer ratio, long amount, String status) {
    }

    /** 回调/事件日志 */
    public record EventVo(String eventType, String statusCode, String description, String createdAt) {
    }

    /** 订单详情 */
    public record OrderDetailVo(
            String id, String orderNo, String tradeNo,
            String storeName, String channelId, String payMethod,
            long originalAmount, long discountAmount, long receivableAmount, long feeAmount, long paidAmount,
            long refundableAmount, long refundedAmount,
            String status, String memberName, String cashierName,
            String createdAt, String completedAt,
            List<AdminOrderItemVo> items,
            PaymentVo payment,
            List<SplitVo> splits,
            List<RefundVo> refunds,
            List<EventVo> events
    ) {
    }

    /** 退款单分页查询 */
    public record RefundQuery(Integer page, Integer pageSize, String status, String keyword) {
    }

    /** 退款单列表响应 */
    public record RefundListVo(List<RefundVo> list, long total) {
    }

    /** 退款操作请求：部分或全额 */
    public record RefundReq(String orderId, Long amount, String reason) {
    }

    /** 退款操作结果 */
    public record RefundResultVo(String refundId, long amount, String status, String message) {
    }
}
