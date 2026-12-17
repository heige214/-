package com.qinghe.paycloud.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("store_order")
public class StoreOrder {

    @TableId(type = IdType.INPUT)
    private String id;
    private String storeId;
    private String orderNo;
    private String shiftId;
    private String memberId;
    private Long subtotal;
    private Long discount;
    private Long amount;
    /** scan 扫码 / card 银行卡 / balance 会员储值 */
    private String payMethod;
    /** paid 已支付 / refunded 已退款 */
    private String status;
    private String cashierId;
    private LocalDateTime refundAt;
    private String refundBy;
    private String refundReason;
    private LocalDateTime createdAt;
}
