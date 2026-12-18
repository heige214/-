package com.qinghe.paycloud.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("refunds")
public class Refund {
    @TableId(type = IdType.INPUT)
    private String id;
    @TableField("tenant_id")
    private String tenantId;
    @TableField("order_id")
    private String orderId;
    @TableField("store_id")
    private String storeId;
    private Long amount;
    private String reason;
    private String status;
    @TableField("operator_id")
    private String operatorId;
    @TableField("approver_id")
    private String approverId;
    @TableField("created_at")
    private LocalDateTime createdAt;
}
