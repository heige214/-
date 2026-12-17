package com.qinghe.paycloud.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("payments")
public class Payment {

    @TableId(type = IdType.INPUT)
    private String id;
    private String tenantId;
    private String orderId;
    private String payMethod;
    private Long amount;
    /** PENDING / SUCCESS / FAILED / REFUNDED */
    private String status;
    private String channelId;
    private String idempotencyKey;
    private LocalDateTime paidAt;
    private LocalDateTime createdAt;
}
