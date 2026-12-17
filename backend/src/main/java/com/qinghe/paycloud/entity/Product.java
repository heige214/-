package com.qinghe.paycloud.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.List;

@Data
@TableName("products")
public class Product {
    @TableId(type = IdType.INPUT)
    private String id;
    @TableField("tenant_id")
    private String tenantId;
    @TableField(exist = false)
    private String storeId;
    private String name;
    private Long price;
    @TableField("color")
    private String color;
    @TableField("sort_no")
    private Integer sortNo;
    private String spec;
    @TableField("image_url")
    private String imageUrl;
    @TableField("status")
    private String status;
    @TableField(exist = false)
    private LocalDate soldOutDate;
    @TableField(exist = false)
    private Integer soldOut;
    @TableField("created_at")
    private LocalDateTime createdAt;
}
