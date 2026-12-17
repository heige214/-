package com.qinghe.paycloud.common;

/**
 * 业务错误码（沿用 openapi.yaml 约定分段）。
 */
public final class ErrorCode {

    private ErrorCode() {
    }

    public static final int SUCCESS = 0;
    /** 参数/校验错误 */
    public static final int BAD_REQUEST = 10001;
    /** 未登录 / 令牌失效 */
    public static final int UNAUTHORIZED = 20001;
    /** 无该功能权限 / 端不匹配 */
    public static final int FORBIDDEN = 20003;
    /** 账号或密码错误 */
    public static final int LOGIN_FAILED = 20010;
    /** 账号已停用 */
    public static final int ACCOUNT_DISABLED = 20011;
    /** 手机号已存在 */
    public static final int PHONE_EXISTS = 30001;
    /** 系统内部错误 */
    public static final int SERVER_ERROR = 50000;
}
