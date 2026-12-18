package com.qinghe.paycloud.dto;

import java.util.List;

/**
 * 管理后台 · 01 工作台 DTO（独立于 StoreDtos，仅用于只读概览接口）。
 * 金额单位均为分；时间字符串统一 yyyy-MM-dd HH:mm:ss。
 */
public final class AdminDashboardDtos {

    private AdminDashboardDtos() {
    }

    public record AdminDashboardVo(
            String today,
            String generatedAt,
            UserVo user,
            KpiVo kpi,
            TodoVo todo
    ) {
    }

    /** 当前登录管理员基本信息（tenantId / storeId 来自登录上下文，storeId 可空） */
    public record UserVo(
            String id,
            String username,
            String name,
            String phone,
            String portal,
            List<String> roles,
            String tenantId,
            String storeId,
            String storeName,
            String lastLoginAt
    ) {
    }

    /** 真实库统计：今日订单/实收、今日退款、门店/商品/会员/终端数量 */
    public record KpiVo(
            long todayOrderCount,
            long todayPaidAmount,
            long todayRefundCount,
            long todayRefundAmount,
            long storeCount,
            long productCount,
            long memberCount,
            long terminalCount
    ) {
    }

    /** 待办占位：对应模块尚未接入，先返回 0 */
    public record TodoVo(
            long pendingTransferApprovals,
            long pendingRefundReviews,
            long activeRiskAlerts
    ) {
    }
}
