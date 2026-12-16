package com.qinghe.paycloud.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("product")
public class Product {

    @TableId(type = IdType.INPUT)
    private String id;
    private String storeId;
    private String name;
    private Long price;
    private String color;
    private Integer status;
    private Integer soldOut;
    private LocalDate soldOutDate;
    private Integer sortNo;
    private LocalDateTime createdAt;
}
