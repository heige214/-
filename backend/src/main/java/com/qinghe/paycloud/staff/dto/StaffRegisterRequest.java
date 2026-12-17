package com.qinghe.paycloud.staff.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record StaffRegisterRequest(
        @NotBlank(message = "请填写店员姓名")
        @Size(max = 32, message = "姓名不能超过 32 个字")
        String name,

        @NotBlank(message = "请填写手机号")
        @Pattern(regexp = "^1[3-9]\\d{9}$", message = "请输入正确的 11 位手机号")
        String phone
) {
}
