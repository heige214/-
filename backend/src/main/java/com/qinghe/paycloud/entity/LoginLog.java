package com.qinghe.paycloud.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("login_logs")
public class LoginLog {

    @TableId(type = IdType.INPUT)
    private String id;
    private String tenantId;
    private String userId;
    private String storeId;
    private String username;
    private String loginMethod;
    private LocalDateTime loginAt;
    private String ip;
    private String result;
    private String userAgent;
    private LocalDateTime createdAt;
}
