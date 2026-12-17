package com.qinghe.paycloud.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.List;

@Data
@TableName("login_logs")
public class LoginLog {
    @TableId(type = IdType.INPUT)
    private String id;
    @TableField("tenant_id")
    private String tenantId;
    @TableField("store_id")
    private String storeId;
    @TableField("user_id")
    private String staffId;
    @TableField("username")
    private String account;
    @TableField("login_method")
    private String loginMethod;
    @TableField("result")
    private String result;
    @TableField(exist = false)
    private String failReason;
    private String ip;
    @TableField("user_agent")
    private String userAgent;
    @TableField("created_at")
    private LocalDateTime createdAt;
}
