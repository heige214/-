package com.qinghe.paycloud.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("shift")
public class Shift {

    @TableId(type = IdType.INPUT)
    private String id;
    private String storeId;
    private String cashierId;
    private LocalDateTime startedAt;
    private LocalDateTime endedAt;
    /** active 当班中 / closed 已交班 */
    private String status;
    private Integer orderCount;
    private Long receivedAmount;
    private Long refundAmount;
    private Long countedAmount;
    private Long differenceAmount;
    private String confirmedBy;
    private LocalDateTime confirmedAt;
}
