package com.qinghe.paycloud.auth;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qinghe.paycloud.common.ErrorCode;
import com.qinghe.paycloud.common.Result;
import com.qinghe.paycloud.entity.StoreMember;
import com.qinghe.paycloud.entity.SysRolePermission;
import com.qinghe.paycloud.entity.SysUser;
import com.qinghe.paycloud.entity.SysUserRole;
import com.qinghe.paycloud.mapper.StoreMemberMapper;
import com.qinghe.paycloud.mapper.SysRolePermissionMapper;
import com.qinghe.paycloud.mapper.SysUserMapper;
import com.qinghe.paycloud.mapper.SysUserRoleMapper;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 鉴权拦截器：解析 JWT → 加载 sys_user / store_members / sys_user_role / sys_role_permission → 写入 AuthContext。
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;
    private final SysUserMapper userMapper;
    private final StoreMemberMapper storeMemberMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysRolePermissionMapper rolePermissionMapper;
    private final ObjectMapper objectMapper;

    public AuthInterceptor(JwtUtil jwtUtil, SysUserMapper userMapper, StoreMemberMapper storeMemberMapper,
                           SysUserRoleMapper userRoleMapper, SysRolePermissionMapper rolePermissionMapper,
                           ObjectMapper objectMapper) {
        this.jwtUtil = jwtUtil;
        this.userMapper = userMapper;
        this.storeMemberMapper = storeMemberMapper;
        this.userRoleMapper = userRoleMapper;
        this.rolePermissionMapper = rolePermissionMapper;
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
        String userId;
        try {
            Claims claims = jwtUtil.parse(token);
            userId = claims.getSubject();
        } catch (Exception e) {
            return writeUnauthorized(response, "登录已过期，请重新登录");
        }
        SysUser user = userId == null ? null : userMapper.selectById(userId);
        if (user == null) {
            return writeUnauthorized(response, "账号不存在，请重新登录");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            return writeUnauthorized(response, "账号已停用，请联系店长");
        }
        StoreMember membership = storeMemberMapper.selectOne(new LambdaQueryWrapper<StoreMember>()
                .eq(StoreMember::getTenantId, user.getTenantId())
                .eq(StoreMember::getUserId, user.getId())
                .last("limit 1"));
        if (membership == null) {
            return writeUnauthorized(response, "仅支持门店终端账号登录");
        }

        List<SysUserRole> userRoles = userRoleMapper.selectList(new LambdaQueryWrapper<SysUserRole>()
                .eq(SysUserRole::getTenantId, user.getTenantId())
                .eq(SysUserRole::getUserId, user.getId()));
        Set<String> roleIds = new HashSet<>();
        for (SysUserRole ur : userRoles) {
            roleIds.add(ur.getRoleId());
        }
        Set<String> permissions = new HashSet<>();
        if (!roleIds.isEmpty()) {
            List<SysRolePermission> rows = rolePermissionMapper.selectList(
                    new LambdaQueryWrapper<SysRolePermission>().in(SysRolePermission::getRoleId, roleIds));
            for (SysRolePermission row : rows) {
                permissions.add(row.getPermissionId());
            }
        }
        AuthContext.set(new CurrentUser(user, membership, roleIds, permissions));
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
