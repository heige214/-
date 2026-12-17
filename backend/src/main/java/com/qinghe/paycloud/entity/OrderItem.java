package com.qinghe.paycloud.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@TableName("order_items")
public class OrderItem {
    @TableId(type = IdType.INPUT)
    private String id;
    @TableField("tenant_id")
    private String tenantId;
    @TableField("order_id")
    private String orderId;
    @TableField("product_id")
    private String productId;
    @TableField("name")
    private String productName;
    private Long price;
    private Integer qty;
    private Long amount;
    @TableField("created_at")
    private java.time.LocalDateTime createdAt;
}
