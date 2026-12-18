package com.qinghe.paycloud.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 设备事件（告警与状态变化），只读映射 terminal_events。 */
@Data
@TableName("terminal_events")
public class TerminalEvent {
    @TableId(type = IdType.INPUT)
    private String id;
    @TableField("tenant_id")
    private String tenantId;
    @TableField("terminal_id")
    private String terminalId;
    @TableField("store_id")
    private String storeId;
    @TableField("event_type")
    private String eventType;
    @TableField("level")
    private String level;
    @TableField("detail")
    private String detail;
    @TableField("created_at")
    private LocalDateTime createdAt;
}
