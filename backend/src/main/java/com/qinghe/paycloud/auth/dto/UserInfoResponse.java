package com.qinghe.paycloud.auth.dto;

import java.time.LocalDateTime;

/**
 * 当前登录员工信息（/auth/me 返回）。
 * role 直接对应门店终端两种身份：manager 店长 / clerk 店员。
 */
public record UserInfoResponse(
        String id,
        String username,
        String name,
        String phone,
        String role,
        String storeId,
        String storeName,
        String storeCode,
        String title,
        Integer status,
        LocalDateTime lastLoginAt
) {
}
