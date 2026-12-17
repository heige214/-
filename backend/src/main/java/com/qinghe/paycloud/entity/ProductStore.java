package com.qinghe.paycloud.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("product_stores")
public class ProductStore {

    @TableId(type = IdType.INPUT)
    private String id;
    private String tenantId;
    private String productId;
    private String storeId;
    private Integer status;
    private LocalDateTime createdAt;
}
