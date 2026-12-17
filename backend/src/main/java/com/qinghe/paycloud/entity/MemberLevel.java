package com.qinghe.paycloud.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("member_levels")
public class MemberLevel {

    @TableId(type = IdType.INPUT)
    private String id;
    private String tenantId;
    private String name;
    private Integer discountRate;
    private String upgradeCondition;
    private LocalDateTime createdAt;
}
