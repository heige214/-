package com.qinghe.paycloud.staff.dto;

import java.time.LocalDateTime;

public record StaffVo(
        String id,
        String name,
        String phone,
        String role,
        String shiftName,
        Integer status,
        LocalDateTime createdAt
) {
}
