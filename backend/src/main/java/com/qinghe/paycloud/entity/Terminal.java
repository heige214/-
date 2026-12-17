package com.qinghe.paycloud.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("terminals")
public class Terminal {

    @TableId(type = IdType.INPUT)
    private String id;
    private String tenantId;
    private String storeId;
    private String name;
    private String type;
    private String code;
    private String status;
    private LocalDateTime lastHeartbeatAt;
    private String firmwareVersion;
    private String networkSignal;
    private Integer todayTradeCount;
    private LocalDateTime createdAt;
}
