package com.qinghe.paycloud.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@TableName("members")
public class Member {
    @TableId(type = IdType.INPUT)
    private String id;
    @TableField("tenant_id")
    private String tenantId;
    @TableField("member_no")
    private String memberNo;
    @TableField("store_id")
    private String storeId;
    private String name;
    private String phone;
    @TableField("level_id")
    private String level;
    private Long balance;
    @TableField("total_consumed")
    private Long totalConsumed;
    private Integer status;
    @TableField("created_at")
    private java.time.LocalDateTime createdAt;
}
