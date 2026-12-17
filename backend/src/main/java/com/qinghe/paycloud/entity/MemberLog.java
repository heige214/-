package com.qinghe.paycloud.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@TableName("member_wallet_transactions")
public class MemberLog {
    @TableId(type = IdType.INPUT)
    private String id;
    @TableField("tenant_id")
    private String tenantId;
    @TableField("store_id")
    private String storeId;
    @TableField("member_id")
    private String memberId;
    private String type;
    private Long amount;
    @TableField("balance_after")
    private Long balanceAfter;
    @TableField("idempotency_key")
    private String idempotencyKey;
    @TableField("operator_id")
    private String operatorId;
    @TableField("order_id")
    private String orderId;
    @TableField(exist = false)
    private String note;
    @TableField(exist = false)
    private String createdBy;
    @TableField("created_at")
    private java.time.LocalDateTime createdAt;
}
