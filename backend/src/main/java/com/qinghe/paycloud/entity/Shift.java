package com.qinghe.paycloud.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.List;

@Data
@TableName("shifts")
public class Shift {
    @TableId(type = IdType.INPUT)
    private String id;
    @TableField("tenant_id")
    private String tenantId;
    @TableField("store_id")
    private String storeId;
    @TableField("cashier_id")
    private String cashierId;
    @TableField("start_at")
    private LocalDateTime startedAt;
    @TableField("end_at")
    private LocalDateTime endedAt;
    @TableField("status")
    private String status;
    @TableField("order_count")
    private Integer orderCount;
    @TableField("received_amount")
    private Long receivedAmount;
    @TableField("refund_amount")
    private Long refundAmount;
    @TableField("counted_amount")
    private Long countedAmount;
    @TableField("difference_amount")
    private Long differenceAmount;
    @TableField("confirmed_by")
    private String confirmedBy;
    @TableField("confirmed_at")
    private LocalDateTime confirmedAt;
    @TableField("created_at")
    private LocalDateTime createdAt;
}
