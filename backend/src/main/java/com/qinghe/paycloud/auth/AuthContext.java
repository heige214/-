package com.qinghe.paycloud.auth;
import com.qinghe.paycloud.common.BizException;
import com.qinghe.paycloud.common.ErrorCode;
import com.qinghe.paycloud.entity.StoreStaff;
public final class AuthContext {
    private static final ThreadLocal<StoreStaff> HOLDER = new ThreadLocal<>();
    private AuthContext() {}
    public static void set(StoreStaff u) { HOLDER.set(u); }
    public static StoreStaff get() { return HOLDER.get(); }
    public static StoreStaff require() {
        StoreStaff u = HOLDER.get();
        if (u == null) throw new BizException(ErrorCode.UNAUTHORIZED, "未登录或登录已过期");
        return u;
    }
    public static void clear() { HOLDER.remove(); }
}
