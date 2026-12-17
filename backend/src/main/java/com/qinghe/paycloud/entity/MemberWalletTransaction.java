package com.qinghe.paycloud.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("member_wallet_transactions")
public class MemberWalletTransaction {

    @TableId(type = IdType.INPUT)
    private String id;
    private String tenantId;
    private String memberId;
    private String storeId;
    private String type;
    private Long amount;
    private Long balanceAfter;
    private String orderId;
    private String operatorId;
    private String idempotencyKey;
    private LocalDateTime createdAt;
}
