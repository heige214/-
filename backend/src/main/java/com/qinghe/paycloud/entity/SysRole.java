package com.qinghe.paycloud.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
@Data
@TableName("sys_role")
public class SysRole {
    @TableId(type = IdType.INPUT)
    private String id;
    @TableField("tenant_id")
    private String tenantId;
    private String name;
    private String portal;
    @TableField("is_builtin")
    private Integer isBuiltin;
    private String description;
    @TableField("created_at")
    private java.time.LocalDateTime createdAt;
}
