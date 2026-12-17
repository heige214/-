package com.qinghe.paycloud.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("order_items")
public class OrderItem {

    @TableId(type = IdType.INPUT)
    private String id;
    private String tenantId;
    private String orderId;
    private String productId;
    private String name;
    private Long price;
    private String spec;
    private Integer qty;
    private Long amount;
    private LocalDateTime createdAt;
}
