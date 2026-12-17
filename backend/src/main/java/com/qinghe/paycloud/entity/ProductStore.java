package com.qinghe.paycloud.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.List;

@Data
@TableName("product_stores")
public class ProductStore {
    @TableId(type = IdType.INPUT)
    private String id;
    @TableField("tenant_id")
    private String tenantId;
    @TableField("product_id")
    private String productId;
    @TableField("store_id")
    private String storeId;
    private Integer status;
    @TableField("created_at")
    private LocalDateTime createdAt;
}
