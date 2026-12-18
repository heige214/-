package com.qinghe.paycloud.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 门店成员（员工与门店绑定），只读映射 store_members。 */
@Data
@TableName("store_members")
public class StoreMember {
    @TableId(type = IdType.INPUT)
    private String id;
    @TableField("tenant_id")
    private String tenantId;
    @TableField("store_id")
    private String storeId;
    @TableField("user_id")
    private String userId;
    @TableField("in_store_role")
    private String inStoreRole;
    @TableField("created_at")
    private LocalDateTime createdAt;
}
