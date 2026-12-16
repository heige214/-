package com.qinghe.paycloud.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("login_log")
public class LoginLog {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String storeId;
    private String staffId;
    private String account;
    /** 1 成功 / 0 失败 */
    private Integer result;
    private String failReason;
    private String ip;
    private String userAgent;
    private LocalDateTime createdAt;
}
