package com.qinghe.paycloud.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("products")
public class Product {

    @TableId(type = IdType.INPUT)
    private String id;
    private String tenantId;
    private String name;
    private String category;
    private Long price;
    private String color;
    private Integer sortNo;
    private String spec;
    private String imageUrl;
    private String status;
    private LocalDateTime createdAt;
}
