package com.qinghe.paycloud.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.time.LocalDate;

@Data
@TableName("stores")
public class Store {

    @TableId(type = IdType.INPUT)
    private String id;
    private String tenantId;
    private String code;
    private String name;
    private String type;
    private String regionId;
    private String address;
    private String status;
    private LocalDate soldOutDate;
    private Long todayAmount;
    private LocalDateTime createdAt;
}
