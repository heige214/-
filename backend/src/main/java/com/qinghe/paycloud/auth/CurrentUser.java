package com.qinghe.paycloud.auth;

import com.qinghe.paycloud.entity.StoreMember;
import com.qinghe.paycloud.entity.SysUser;

import java.util.Set;

/**
 * 当前请求登录上下文：sys_user + store_members + 角色权限点（每次请求从 DB 加载）。
 */
public class CurrentUser {

    private final SysUser user;
    private final StoreMember membership;
    private final Set<String> roleIds;
    private final Set<String> permissions;

    public CurrentUser(SysUser user, StoreMember membership, Set<String> roleIds, Set<String> permissions) {
        this.user = user;
        this.membership = membership;
        this.roleIds = roleIds;
        this.permissions = permissions;
    }

    public SysUser user() {
        return user;
    }

    public StoreMember membership() {
        return membership;
    }

    public String userId() {
        return user.getId();
    }

    public String tenantId() {
        return user.getTenantId();
    }

    public String storeId() {
        return membership.getStoreId();
    }

    public String realName() {
        return user.getRealName();
    }

    public String phone() {
        return user.getPhone() != null ? user.getPhone() : user.getUsername();
    }

    /** 业务身份：manager 店长 / clerk 店员（来自 store_members.in_store_role） */
    public String businessRole() {
        return "MANAGER".equalsIgnoreCase(membership.getInStoreRole()) ? "manager" : "clerk";
    }

    public Set<String> roleIds() {
        return roleIds;
    }

    public Set<String> permissions() {
        return permissions;
    }

    public boolean hasPermission(String permission) {
        return permissions.contains(permission);
    }
}
