package com.qinghe.paycloud.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("order_item")
public class OrderItem {

    @TableId(type = IdType.INPUT)
    private String id;
    private String orderId;
    private String productId;
    private String productName;
    private Long price;
    private Integer qty;
}
