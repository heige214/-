package com.qinghe.paycloud.auth;

import com.qinghe.paycloud.common.BizException;
import com.qinghe.paycloud.common.ErrorCode;

/**
 * 当前请求的登录上下文（由 AuthInterceptor 写入，请求结束清理）。
 */
public final class AuthContext {

    private static final ThreadLocal<CurrentUser> HOLDER = new ThreadLocal<>();

    private AuthContext() {
    }

    public static void set(CurrentUser currentUser) {
        HOLDER.set(currentUser);
    }

    public static CurrentUser get() {
        return HOLDER.get();
    }

    public static CurrentUser require() {
        CurrentUser currentUser = HOLDER.get();
        if (currentUser == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED, "未登录或登录已过期");
        }
        return currentUser;
    }

    public static void clear() {
        HOLDER.remove();
    }
}
