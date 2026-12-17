package com.qinghe.paycloud.auth;
import com.qinghe.paycloud.entity.StoreStaff;
/** 兼容别名：创建带 RBAC 上下文的 StoreStaff。 */
public final class LoginUser {
    private LoginUser() {}
    public static StoreStaff of() { return new StoreStaff(); }
}
