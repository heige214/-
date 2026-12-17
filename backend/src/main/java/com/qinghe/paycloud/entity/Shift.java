package com.qinghe.paycloud.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("shifts")
public class Shift {

    @TableId(type = IdType.INPUT)
    private String id;
    private String tenantId;
    private String storeId;
    private String cashierId;
    private LocalDateTime startAt;
    private LocalDateTime endAt;
    private Integer orderCount;
    private Long receivedAmount;
    private Long refundAmount;
    private Long countedAmount;
    private Long differenceAmount;
    private String status;
    private String confirmedBy;
    private LocalDateTime confirmedAt;
    private LocalDateTime createdAt;
}
