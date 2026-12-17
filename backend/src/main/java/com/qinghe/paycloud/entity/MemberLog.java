package com.qinghe.paycloud.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("member_log")
public class MemberLog {

    @TableId(type = IdType.INPUT)
    private String id;
    private String storeId;
    private String memberId;
    /** recharge 充值 / consume 消费 / refund 退款退回 */
    private String type;
    private Long amount;
    private Long balanceAfter;
    private String orderId;
    private String note;
    private String createdBy;
    private LocalDateTime createdAt;
}
