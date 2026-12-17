package com.qinghe.paycloud.common;

import com.qinghe.paycloud.auth.AuthContext;
import com.qinghe.paycloud.auth.CurrentUser;

/**
 * 权限点校验助手：权限点来自 sys_role_permission（角色→权限点），越权返回 20003。
 */
public final class Access {

    private Access() {
    }

    public static CurrentUser require() {
        return AuthContext.require();
    }

    public static CurrentUser requirePerm(String permission, String message) {
        CurrentUser current = AuthContext.require();
        if (!current.hasPermission(permission)) {
            throw new BizException(ErrorCode.FORBIDDEN, message);
        }
        return current;
    }

    public static CurrentUser requireAnyPerm(String message, String... permissions) {
        CurrentUser current = AuthContext.require();
        for (String p : permissions) {
            if (current.hasPermission(p)) {
                return current;
            }
        }
        throw new BizException(ErrorCode.FORBIDDEN, message);
    }
}
