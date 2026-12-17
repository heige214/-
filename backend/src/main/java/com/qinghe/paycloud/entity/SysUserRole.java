package com.qinghe.paycloud.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
@Data
@TableName("sys_user_role")
public class SysUserRole {
    @TableId(type = IdType.INPUT)
    private String id;
    @TableField("tenant_id")
    private String tenantId;
    @TableField("user_id")
    private String userId;
    @TableField("role_id")
    private String roleId;
    @TableField("scope_type")
    private String scopeType;
    @TableField("scope_ids")
    private String scopeIds;
    @TableField("granted_by")
    private String grantedBy;
    @TableField("granted_at")
    private java.time.LocalDateTime grantedAt;
}
