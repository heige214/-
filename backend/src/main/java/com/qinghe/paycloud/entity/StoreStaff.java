package com.qinghe.paycloud.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;
@Data
@TableName("sys_user")
public class StoreStaff {
    @TableId(type = IdType.INPUT) private String id;
    @TableField("tenant_id") private String tenantId;
    @TableField("store_id") private String storeId;
    @TableField("real_name") private String name;
    private String phone;
    private String username;
    @TableField("password_hash") private String passwordHash;
    @TableField(exist = false) private String role;
    @TableField(exist = false) private String shiftName;
    private Integer status;
    @TableField("last_login_at") private LocalDateTime lastLoginAt;
    @TableField(exist = false) private LocalDateTime pwdUpdatedAt;
    @TableField("created_at") private LocalDateTime createdAt;
    @TableField(exist = false) private String portal;
    @TableField(exist = false) private Integer permVersion;
    @TableField(exist = false) private List<String> roleCodes;
    @TableField(exist = false) private List<String> permissions;
    @TableField(exist = false) private String scopeType;
    @TableField(exist = false) private List<String> scopeIds;
    public boolean hasPermission(String p) { return permissions != null && permissions.contains(p); }
}
