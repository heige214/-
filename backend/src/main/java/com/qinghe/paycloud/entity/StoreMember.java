package com.qinghe.paycloud.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("store_members")
public class StoreMember {

    @TableId(type = IdType.INPUT)
    private String id;
    private String tenantId;
    private String storeId;
    private String userId;
    private String inStoreRole;
    private LocalDateTime createdAt;
}
