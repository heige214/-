package com.qinghe.paycloud.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("store_staff")
public class StoreStaff {

    @TableId(type = IdType.INPUT)
    private String id;
    private String storeId;
    private String name;
    private String phone;
    private String passwordHash;
    /** manager 店长 / clerk 店员 */
    private String role;
    private String shiftName;
    /** 1 启用 / 0 停用 */
    private Integer status;
    private LocalDateTime lastLoginAt;
    private LocalDateTime pwdUpdatedAt;
    private LocalDateTime createdAt;
}
