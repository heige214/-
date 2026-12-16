package com.qinghe.paycloud.auth;

import com.qinghe.paycloud.common.BizException;
import com.qinghe.paycloud.common.ErrorCode;
import com.qinghe.paycloud.entity.StoreStaff;

/**
 * 当前请求的登录员工上下文（由 AuthInterceptor 写入，请求结束清理）。
 */
public final class AuthContext {

    private static final ThreadLocal<StoreStaff> HOLDER = new ThreadLocal<>();

    private AuthContext() {
    }

    public static void set(StoreStaff staff) {
        HOLDER.set(staff);
    }

    public static StoreStaff get() {
        return HOLDER.get();
    }

    public static StoreStaff require() {
        StoreStaff staff = HOLDER.get();
        if (staff == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED, "未登录或登录已过期");
        }
        return staff;
    }

    public static void clear() {
        HOLDER.remove();
    }
}
