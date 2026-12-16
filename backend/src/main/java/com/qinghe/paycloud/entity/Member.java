package com.qinghe.paycloud.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("member")
public class Member {

    @TableId(type = IdType.INPUT)
    private String id;
    private String storeId;
    private String name;
    private String phone;
    /** NORMAL 普通 / SILVER 银卡 / GOLD 金卡 */
    private String level;
    private Long balance;
    private LocalDateTime createdAt;
}
