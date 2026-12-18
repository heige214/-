package com.qinghe.paycloud.dto;

import java.util.List;

/**
 * 管理后台 · 07 门店与终端 DTO（只读接口，独立于 StoreDtos）。
 * 金额单位均为分；时间字符串统一 yyyy-MM-dd HH:mm:ss，日期 yyyy-MM-dd。
 */
public final class AdminStoreTerminalDtos {

    private AdminStoreTerminalDtos() {
    }

    /** 通用分页返回 */
    public record PageVo<T>(List<T> list, long total, int page, int pageSize) {
    }

    /** 门店列表项 */
    public record StoreItemVo(
            String id,
            String code,
            String name,
            String type,
            String address,
            String regionId,
            String status,
            String soldOutDate,
            long todayAmount,
            String createdAt
    ) {
    }

    /** 门店详情：门店字段 + 订单记录数 / 成员数 / 设备数 */
    public record StoreDetailVo(
            String id,
            String code,
            String name,
            String type,
            String address,
            String regionId,
            String status,
            String soldOutDate,
            long todayAmount,
            String createdAt,
            long orderCount,
            long memberCount,
            long deviceCount
    ) {
    }

    /** 门店成员项（store_members + sys_user） */
    public record StoreMemberVo(
            String userId,
            String userName,
            String realName,
            String phone,
            String inStoreRole,
            int status,
            String createdAt
    ) {
    }

    /** 终端设备列表项（terminals + stores.name）；type 保留原码（POS/QRCODE/TABLET/PRINTER）由前端映射 */
    public record DeviceItemVo(
            String id,
            String storeId,
            String storeName,
            String name,
            String type,
            String code,
            String status,
            String lastHeartbeatAt,
            String createdAt
    ) {
    }

    /** 设备事件项（terminal_events） */
    public record TerminalEventVo(
            String id,
            String eventType,
            String level,
            String detail,
            String createdAt
    ) {
    }
}
