package com.qinghe.paycloud.dto;

import java.util.List;

/**
 * 报表分析（后台 ADMIN，只读）请求/响应 DTO 聚合类。
 * 金额单位一律「分」，日期 yyyy-MM-dd。本类为新增，不改动任何现有 DTO。
 */
public final class AdminReportDtos {

    private AdminReportDtos() {
    }

    /** 汇总指标 */
    public record SummaryVo(
            long successOrderCount,
            long paidAmount,
            long refundOrderCount,
            long refundAmount,
            long netAmount
    ) {
    }

    /** 按天明细 */
    public record DailyVo(
            String date,
            long orderCount,
            long paidAmount,
            long refundCount,
            long refundAmount,
            long netAmount
    ) {
    }

    /** 按支付方式统计（成功订单） */
    public record MethodVo(
            String method,
            long orderCount,
            long amount
    ) {
    }

    /** 概览响应 */
    public record OverviewVo(
            SummaryVo summary,
            List<DailyVo> daily,
            List<MethodVo> methods,
            String startDate,
            String endDate
    ) {
    }
}
