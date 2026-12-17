package com.qinghe.paycloud.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("store")
public class Store {

    @TableId(type = IdType.INPUT)
    private String id;
    private String code;
    private String name;
    private Integer status;
    /** 本店今日售罄日期（等于当天则全店暂停开单） */
    private LocalDate soldOutDate;
    private LocalDateTime createdAt;
}
