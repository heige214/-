package com.qinghe.paycloud.auth;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qinghe.paycloud.common.ErrorCode;
import com.qinghe.paycloud.common.Result;
import com.qinghe.paycloud.entity.StoreStaff;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import java.io.IOException;
/** 第2层：功能权限点校验。菜单隐藏只是体验层，这里才是服务端强制层。 */
@Component
public class PermissionInterceptor implements HandlerInterceptor {
    private final ObjectMapper objectMapper;
    public PermissionInterceptor(ObjectMapper objectMapper) { this.objectMapper = objectMapper; }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (!(handler instanceof HandlerMethod hm)) return true;
        RequirePermission ann = hm.getMethodAnnotation(RequirePermission.class);
        if (ann == null) return true;
        StoreStaff user = AuthContext.get();
        if (user == null) return deny(response, ErrorCode.UNAUTHORIZED, "未登录或登录已过期");
        if (!user.hasPermission(ann.value())) {
            return deny(response, ErrorCode.NO_PERMISSION, "无功能权限：" + ann.value());
        }
        return true;
    }
    private boolean deny(HttpServletResponse response, int code, String message) throws IOException {
        response.setStatus(200);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(Result.error(code, message)));
        return false;
    }
}
