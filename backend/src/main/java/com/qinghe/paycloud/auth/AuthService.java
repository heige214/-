package com.qinghe.paycloud.auth;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.qinghe.paycloud.auth.dto.*;
import com.qinghe.paycloud.common.*;
import com.qinghe.paycloud.entity.*;
import com.qinghe.paycloud.mapper.*;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class AuthService {
    private final SysUserMapper userMapper;
    private final StoreMapper storeMapper;
    private final LoginLogMapper loginLogMapper;
    private final PermissionLoader permissionLoader;
    private final JwtUtil jwtUtil;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public AuthService(SysUserMapper userMapper, StoreMapper storeMapper, LoginLogMapper loginLogMapper,
                       PermissionLoader permissionLoader, JwtUtil jwtUtil) {
        this.userMapper = userMapper; this.storeMapper = storeMapper; this.loginLogMapper = loginLogMapper;
        this.permissionLoader = permissionLoader; this.jwtUtil = jwtUtil;
    }

    public TokenResponse login(LoginRequest req, String portal, HttpServletRequest http) {
        String account = req.username().trim();
        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, account).last("limit 1"));
        if (user == null) { log(null, account, "FAIL", "ACCOUNT_NOT_FOUND", http); throw new BizException(ErrorCode.LOGIN_FAILED, "账号或密码错误"); }
        if (user.getPasswordHash() == null || !passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            log(user, account, "FAIL", "WRONG_PASSWORD", http); throw new BizException(ErrorCode.LOGIN_FAILED, "账号或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            log(user, account, "FAIL", "ACCOUNT_DISABLED", http); throw new BizException(ErrorCode.ACCOUNT_DISABLED, "账号已停用，请联系管理员");
        }
        List<SysUserRole> grants = permissionLoader.grants(user.getId());
        List<SysRole> roles = permissionLoader.rolesOf(grants, portal);
        if (roles.isEmpty()) { log(user, account, "FAIL", "PORTAL_MISMATCH", http); throw new BizException(ErrorCode.PORTAL_MISMATCH, "该账号无此端角色，请切换入口登录"); }
        userMapper.update(null, new LambdaUpdateWrapper<SysUser>().eq(SysUser::getId, user.getId())
                .set(SysUser::getLastLoginAt, LocalDateTime.now()));
        log(user, account, "SUCCESS", null, http);
        int version = user.getPermVersion() == null ? 1 : user.getPermVersion();
        return new TokenResponse(jwtUtil.generate(user.getId(), user.getTenantId(), portal, version), jwtUtil.getExpireSeconds());
    }

    /** 从 JWT 重建 StoreStaff 上下文（业务层零改动），权限按 permVersion 从库加载。 */
    public StoreStaff buildContext(String userId, String portal, int tokenVersion) {
        SysUser user = userMapper.selectById(userId);
        if (user == null || user.getStatus() == null || user.getStatus() != 1) return null;
        int version = user.getPermVersion() == null ? 1 : user.getPermVersion();
        if (version != tokenVersion) return null;
        List<SysUserRole> grants = permissionLoader.grants(userId);
        List<SysRole> roles = permissionLoader.rolesOf(grants, portal);
        if (roles.isEmpty()) return null;
        StoreStaff ctx = new StoreStaff();
        ctx.setId(user.getId()); ctx.setTenantId(user.getTenantId()); ctx.setStoreId(user.getStoreId());
        ctx.setName(user.getRealName()); ctx.setUsername(user.getUsername()); ctx.setPhone(user.getPhone()); ctx.setStatus(user.getStatus());
        ctx.setPasswordHash(user.getPasswordHash()); ctx.setLastLoginAt(user.getLastLoginAt()); ctx.setCreatedAt(user.getCreatedAt());
        ctx.setPortal(portal); ctx.setPermVersion(version);
        ctx.setRoleCodes(roles.stream().map(SysRole::getId).toList());
        ctx.setPermissions(new ArrayList<>(permissionLoader.permissionsOf(roles)));
        ctx.setRole(ctx.getRoleCodes().contains("STORE_MANAGER") || ctx.getRoleCodes().contains("FINANCE_DIRECTOR") || ctx.getRoleCodes().contains("SUPER_ADMIN") ? "manager" : "clerk");
        SysUserRole first = grants.stream().filter(g -> roles.stream().anyMatch(r -> r.getId().equals(g.getRoleId()))).findFirst().orElse(null);
        if (first != null) {
            ctx.setScopeType(first.getScopeType());
            ctx.setScopeIds(first.getScopeIds() == null || first.getScopeIds().isBlank() ? List.of() : Arrays.stream(first.getScopeIds().replace("[", "").replace("]", "").replace("\"", "").split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList());
        }
        return ctx;
    }

    public UserInfoResponse me() {
        StoreStaff u = AuthContext.require();
        Store store = u.getStoreId() == null ? null : storeMapper.selectById(u.getStoreId());
        String title = "ADMIN".equals(u.getPortal()) ? "企业管理后台 · " + u.getName()
                : "门店终端 · " + ("manager".equals(u.getRole()) ? "店长" : "店员");
        return new UserInfoResponse(u.getId(), u.getUsername(), u.getName(), u.getPhone(), u.getRole(),
                u.getStoreId(), store == null ? null : store.getName(), store == null ? null : store.getCode(),
                title, u.getStatus(), u.getLastLoginAt());
    }

    public AuthContextResponse context() {
        StoreStaff u = AuthContext.require();
        return new AuthContextResponse(me(), u.getPortal(), u.getRoleCodes(), u.getPermissions(),
                u.getPermVersion() == null ? 1 : u.getPermVersion(), u.getScopeType(), u.getScopeIds(),
                u.getTenantId(), u.getStoreId());
    }

    private void log(SysUser user, String account, String result, String reason, HttpServletRequest r) {
        try {
            LoginLog entry = new LoginLog();
            entry.setId(TimeUtil.newId("lg")); entry.setTenantId(user == null ? "T001" : user.getTenantId());
            entry.setAccount(account); entry.setIp(r.getRemoteAddr());
            entry.setUserAgent(truncate(r.getHeader("User-Agent"), 255));
            entry.setCreatedAt(LocalDateTime.now());
            loginLogMapper.insert(entry);
        } catch (Exception ignored) {}
    }
    private String truncate(String v, int m) { return v == null ? null : (v.length() <= m ? v : v.substring(0, m)); }
}
