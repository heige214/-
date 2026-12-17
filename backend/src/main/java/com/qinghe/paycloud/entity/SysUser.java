package com.qinghe.paycloud.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_user")
public class SysUser {

    @TableId(type = IdType.INPUT)
    private String id;
    private String tenantId;
    private String username;
    private String passwordHash;
    private String realName;
    private String phone;
    private String storeId;
    private Integer status;
    private Integer permVersion;
    private LocalDateTime lastLoginAt;
    private String createdBy;
    private LocalDateTime createdAt;
}
