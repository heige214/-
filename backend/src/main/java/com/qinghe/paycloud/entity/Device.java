package com.qinghe.paycloud.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("device")
public class Device {

    @TableId(type = IdType.INPUT)
    private String id;
    private String storeId;
    private String name;
    /** POS / QR / PAD / PRINTER */
    private String type;
    private String code;
    private Integer online;
    private LocalDateTime lastActive;
    private LocalDateTime createdAt;
}
