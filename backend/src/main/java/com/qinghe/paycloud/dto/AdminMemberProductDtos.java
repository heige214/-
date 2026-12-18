package com.qinghe.paycloud.dto;

import java.util.List;

/**
 * 管理后台 · 08 会员与商品 DTO（只读接口，独立于 StoreDtos）。
 * 金额单位均为分；时间字符串统一 yyyy-MM-dd HH:mm:ss。
 */
public final class AdminMemberProductDtos {

    private AdminMemberProductDtos() {
    }

    /** 通用分页返回 */
    public record PageVo<T>(List<T> list, long total, int page, int pageSize) {
    }

    /** 会员列表项：附带等级中文名（含折扣率）与归属门店名 */
    public record MemberItemVo(
            String id,
            String memberNo,
            String name,
            String phone,
            String levelId,
            String levelName,
            Integer discountRate,
            String storeId,
            String storeName,
            long balance,
            long totalConsumed,
            int status,
            String createdAt
    ) {
    }

    /** 会员等级：名称 / 折扣率（百分比整数，95=95 折） / 升级条件 */
    public record MemberLevelVo(
            String id,
            String name,
            Integer discountRate,
            String upgradeCondition
    ) {
    }

    /** 储值流水项：amount 为带符号金额（充值/退款冲正为正，消费为负），单位分 */
    public record WalletTransactionVo(
            String id,
            String type,
            String typeLabel,
            long amount,
            long balanceAfter,
            String orderId,
            String orderNo,
            String createdAt
    ) {
    }

    /** 商品列表项 */
    public record ProductItemVo(
            String id,
            String name,
            String category,
            long price,
            String color,
            int sortNo,
            String spec,
            String imageUrl,
            String status,
            String createdAt
    ) {
    }

    /** 商品适用门店（product_stores 关联 stores） */
    public record ProductStoreVo(
            String productId,
            String storeId,
            String storeCode,
            String storeName,
            int status
    ) {
    }
}
