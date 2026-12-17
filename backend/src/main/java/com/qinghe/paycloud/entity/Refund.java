package com.qinghe.paycloud.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("refunds")
public class Refund {

    @TableId(type = IdType.INPUT)
    private String id;
    private String tenantId;
    private String orderId;
    private String storeId;
    private Long amount;
    private String reason;
    private String status;
    private String operatorId;
    private String approverId;
    private LocalDateTime createdAt;
}
