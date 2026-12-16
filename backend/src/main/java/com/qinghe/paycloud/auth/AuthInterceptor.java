package com.qinghe.paycloud.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.qinghe.paycloud.common.ErrorCode;
import com.qinghe.paycloud.common.Result;
import com.qinghe.paycloud.entity.StoreStaff;
import com.qinghe.paycloud.mapper.StoreStaffMapper;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;
    private final StoreStaffMapper staffMapper;
    private final ObjectMapper objectMapper;

    public AuthInterceptor(JwtUtil jwtUtil, StoreStaffMapper staffMapper, ObjectMapper objectMapper) {
        this.jwtUtil = jwtUtil;
        this.staffMapper = staffMapper;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            return writeUnauthorized(response, "未登录或登录已过期");
        }
        String token = header.substring(7).trim();
        if (token.isEmpty()) {
            return writeUnauthorized(response, "未登录或登录已过期");
        }
        String staffId;
        try {
            Claims claims = jwtUtil.parse(token);
            staffId = claims.getSubject();
        } catch (Exception e) {
            return writeUnauthorized(response, "登录已过期，请重新登录");
        }
        StoreStaff staff = staffId == null ? null : staffMapper.selectById(staffId);
        if (staff == null) {
            return writeUnauthorized(response, "账号不存在，请重新登录");
        }
        if (staff.getStatus() == null || staff.getStatus() != 1) {
            return writeUnauthorized(response, "账号已停用，请联系店长");
        }
        AuthContext.set(staff);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        AuthContext.clear();
    }

    private boolean writeUnauthorized(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(Result.error(ErrorCode.UNAUTHORIZED, message)));
        return false;
    }
}
