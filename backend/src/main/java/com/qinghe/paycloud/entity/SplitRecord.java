package com.qinghe.paycloud.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 分账明细：对应 split_records 表（交易中心详情只读）。 */
@Data
@TableName("split_records")
public class SplitRecord {
    @TableId(type = IdType.INPUT)
    private String id;
    @TableField("tenant_id")
    private String tenantId;
    @TableField("order_id")
    private String orderId;
    @TableField("rule_id")
    private String ruleId;
    @TableField("rule_snapshot")
    private String ruleSnapshot;
    @TableField("receiver_account_id")
    private String receiverAccountId;
    private Integer ratio;
    private Long amount;
    private String status;
    @TableField("fail_reason")
    private String failReason;
    @TableField("retry_count")
    private Integer retryCount;
    @TableField("created_at")
    private LocalDateTime createdAt;
}
