package com.qinghe.paycloud.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("orders")
public class StoreOrder {

    @TableId(type = IdType.INPUT)
    private String id;
    private String tenantId;
    private String orderNo;
    private String tradeNo;
    private String storeId;
    private String channelId;
    private String payMethod;
    private String itemSummary;
    private Long originalAmount;
    private Long discountAmount;
    private Long receivableAmount;
    private Long feeAmount;
    private Long paidAmount;
    private String status;
    private String memberId;
    private String memberLevelName;
    private Integer memberDiscountRate;
    private String cashierId;
    private String shiftId;
    private LocalDateTime createdAt;
}
