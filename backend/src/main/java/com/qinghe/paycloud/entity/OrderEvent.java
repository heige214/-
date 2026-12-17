package com.qinghe.paycloud.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 订单事件/回调日志：对应 order_events 表（交易中心只读）。 */
@Data
@TableName("order_events")
public class OrderEvent {
    @TableId(type = IdType.INPUT)
    private String id;
    @TableField("tenant_id")
    private String tenantId;
    @TableField("order_id")
    private String orderId;
    @TableField("event_type")
    private String eventType;
    @TableField("status_code")
    private String statusCode;
    private String description;
    @TableField("created_at")
    private LocalDateTime createdAt;
}
