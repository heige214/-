package com.qinghe.paycloud.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.List;

@Data
@TableName("audit_log")
public class AuditLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    @TableField("tenant_id")
    private String tenantId;
    @TableField("store_id")
    private String storeId;
    @TableField("actor_id")
    private String staffId;
    private String portal;
    private String roleSnapshot;
    private String permission;
    private Long amount;
    private String result;
    private String denyCode;
    private String ip;
    private String userAgent;
    private String traceId;
    @TableField(exist = false)
    private String staffRole;
    private String action;
    @TableField("resource_type")
    private String targetType;
    @TableField("resource_id")
    private String targetId;
    @TableField("after_value")
    private String detail;
    @TableField("created_at")
    private LocalDateTime createdAt;
}
