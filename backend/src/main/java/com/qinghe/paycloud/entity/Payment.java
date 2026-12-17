package com.qinghe.paycloud.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 支付流水（交易中心只读）：对应 payments 表。 */
@Data
@TableName("payments")
public class Payment {
    @TableId(type = IdType.INPUT)
    private String id;
    @TableField("tenant_id")
    private String tenantId;
    @TableField("order_id")
    private String orderId;
    @TableField("pay_method")
    private String payMethod;
    private Long amount;
    private String status;
    @TableField("channel_id")
    private String channelId;
    @TableField("idempotency_key")
    private String idempotencyKey;
    @TableField("paid_at")
    private LocalDateTime paidAt;
    @TableField("created_at")
    private LocalDateTime createdAt;
}
