package com.qinghe.paycloud.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.List;

@Data
@TableName("terminals")
public class Device {
    @TableId(type = IdType.INPUT)
    private String id;
    @TableField("tenant_id")
    private String tenantId;
    @TableField("store_id")
    private String storeId;
    @TableField("name")
    private String name;
    private String type;
    private String code;
    @TableField("status")
    private String status;
    @TableField(exist = false)
    private Integer online;
    @TableField("last_heartbeat_at")
    private LocalDateTime lastActive;
    @TableField("firmware_version")
    private String firmwareVersion;
    @TableField("network_signal")
    private String networkSignal;
    @TableField("today_trade_count")
    private Integer todayTradeCount;
    @TableField("created_at")
    private LocalDateTime createdAt;
}
