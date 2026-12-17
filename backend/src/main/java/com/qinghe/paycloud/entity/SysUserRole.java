package com.qinghe.paycloud.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_user_role")
public class SysUserRole {

    @TableId(type = IdType.INPUT)
    private String id;
    private String tenantId;
    private String userId;
    private String roleId;
    private String scopeType;
    private String scopeIds;
    private String grantedBy;
    private LocalDateTime grantedAt;
}
