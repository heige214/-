package com.qinghe.paycloud.auth;
import java.lang.annotation.*;
/** 接口所需权限点（体验层菜单与服务端强制层共用同一编码）。 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RequirePermission {
    String value();
}
