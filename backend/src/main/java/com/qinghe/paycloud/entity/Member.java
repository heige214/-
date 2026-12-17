package com.qinghe.paycloud.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("members")
public class Member {

    @TableId(type = IdType.INPUT)
    private String id;
    private String tenantId;
    private String memberNo;
    private String name;
    private String phone;
    private String levelId;
    private String storeId;
    private Long balance;
    private Long totalConsumed;
    private Integer status;
    private LocalDateTime createdAt;
}
