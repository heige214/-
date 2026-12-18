package com.qinghe.paycloud.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 会员等级（member_levels）：折扣率 discount_rate 为百分比整数（95=95 折） */
@Data
@TableName("member_levels")
public class MemberLevel {

    @TableId(type = IdType.INPUT)
    private String id;

    @TableField("tenant_id")
    private String tenantId;

    private String name;

    @TableField("discount_rate")
    private Integer discountRate;

    @TableField("upgrade_condition")
    private String upgradeCondition;

    @TableField("created_at")
    private LocalDateTime createdAt;
}
