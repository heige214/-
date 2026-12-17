package com.qinghe.paycloud.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.List;

@Data
@TableName("stores")
public class Store {
    @TableId(type = IdType.INPUT)
    private String id;
    @TableField("tenant_id")
    private String tenantId;
    private String code;
    private String name;
    private String type;
    @TableField("region_id")
    private String regionId;
    private String address;
    @TableField(exist = false)
    private Integer status;
    @TableField("today_amount")
    private Long todayAmount;
    @TableField("sold_out_date")
    private LocalDate soldOutDate;
    @TableField("created_at")
    private LocalDateTime createdAt;
}
