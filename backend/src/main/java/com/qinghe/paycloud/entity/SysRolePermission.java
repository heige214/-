package com.qinghe.paycloud.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
@Data
@TableName("sys_role_permission")
public class SysRolePermission {
    @TableField("role_id")
    private String roleId;
    @TableField("permission_id")
    private String permissionId;
}
