package com.qinghe.paycloud.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
@Data
@TableName("sys_user")
public class SysUser {
    @TableId(type = IdType.INPUT)
    private String id;
    @TableField("tenant_id")
    private String tenantId;
    private String username;
    @TableField("password_hash")
    private String passwordHash;
    @TableField("real_name")
    private String realName;
    private String phone;
    @TableField("store_id")
    private String storeId;
    private Integer status;
    @TableField("perm_version")
    private Integer permVersion;
    @TableField("last_login_at")
    private java.time.LocalDateTime lastLoginAt;
    @TableField("created_at")
    private java.time.LocalDateTime createdAt;
}
