package com.qinghe.paycloud.auth;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qinghe.paycloud.common.ErrorCode;
import com.qinghe.paycloud.common.Result;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import java.io.IOException;
@Component
public class AuthInterceptor implements org.springframework.web.servlet.HandlerInterceptor {
    private final JwtUtil jwtUtil;
    private final AuthService authService;
    private final ObjectMapper objectMapper;
    public AuthInterceptor(JwtUtil jwtUtil, AuthService authService, ObjectMapper objectMapper) {
        this.jwtUtil=jwtUtil; this.authService=authService; this.objectMapper=objectMapper;
    }
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) return true;
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) return deny(response, ErrorCode.UNAUTHORIZED, "未登录或登录已过期");
        Claims claims;
        try { claims = jwtUtil.parse(header.substring(7).trim()); }
        catch (Exception e) { return deny(response, ErrorCode.UNAUTHORIZED, "登录已过期，请重新登录"); }
        String userId = claims.getSubject();
        String portal = claims.get("portal", String.class);
        Object pv = claims.get("permVersion");
        int permVersion = pv == null ? 1 : ((Number) pv).intValue();
        com.qinghe.paycloud.entity.StoreStaff ctx = authService.buildContext(userId, portal, permVersion);
        if (ctx == null) return deny(response, ErrorCode.UNAUTHORIZED, "权限已变更或账号停用，请重新登录");
        String headerPortal = request.getHeader("X-Portal");
        if (headerPortal != null && !headerPortal.isBlank() && !headerPortal.equalsIgnoreCase(portal)) {
            return deny(response, ErrorCode.PORTAL_MISMATCH, "X-Portal 与令牌端不匹配");
        }
        AuthContext.set(ctx);
        return true;
    }
    public void afterCompletion(HttpServletRequest r, HttpServletResponse s, Object h, Exception e) { AuthContext.clear(); }
    private boolean deny(HttpServletResponse response, int code, String message) throws IOException {
        response.setStatus(200);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(Result.error(code, message)));
        return false;
    }
}
