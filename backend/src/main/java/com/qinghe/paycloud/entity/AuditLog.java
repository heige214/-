package com.qinghe.paycloud.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("audit_log")
public class AuditLog {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String tenantId;
    private String storeId;
    private String actorId;
    private String portal;
    private String roleSnapshot;
    private String permission;
    private String resourceType;
    private String resourceId;
    private String action;
    private String beforeValue;
    private String afterValue;
    private Long amount;
    private String result;
    private String denyCode;
    private String ip;
    private String userAgent;
    private String traceId;
    private LocalDateTime createdAt;
}
