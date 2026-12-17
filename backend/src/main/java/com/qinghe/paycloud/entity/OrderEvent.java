package com.qinghe.paycloud.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("order_events")
public class OrderEvent {

    @TableId(type = IdType.INPUT)
    private String id;
    private String tenantId;
    private String orderId;
    private String eventType;
    private String statusCode;
    private String description;
    private LocalDateTime createdAt;
}
