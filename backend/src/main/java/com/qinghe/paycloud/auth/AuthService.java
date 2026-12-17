package com.qinghe.paycloud.auth;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.qinghe.paycloud.auth.dto.LoginRequest;
import com.qinghe.paycloud.auth.dto.TokenResponse;
import com.qinghe.paycloud.auth.dto.UserInfoResponse;
import com.qinghe.paycloud.common.BizException;
import com.qinghe.paycloud.common.ErrorCode;
import com.qinghe.paycloud.entity.LoginLog;
import com.qinghe.paycloud.entity.Store;
import com.qinghe.paycloud.entity.StoreMember;
import com.qinghe.paycloud.entity.SysUser;
import com.qinghe.paycloud.mapper.LoginLogMapper;
import com.qinghe.paycloud.mapper.StoreMapper;
import com.qinghe.paycloud.mapper.StoreMemberMapper;
import com.qinghe.paycloud.mapper.SysUserMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    /** 单租户阶段的登录日志兜底租户（账号不存在时无法反查租户） */
    private static final String DEFAULT_TENANT = "T001";

    private final SysUserMapper userMapper;
    private final StoreMemberMapper storeMemberMapper;
    private final StoreMapper storeMapper;
    private final LoginLogMapper loginLogMapper;
    private final JwtUtil jwtUtil;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public AuthService(SysUserMapper userMapper, StoreMemberMapper storeMemberMapper,
                       StoreMapper storeMapper, LoginLogMapper loginLogMapper, JwtUtil jwtUtil) {
        this.userMapper = userMapper;
        this.storeMemberMapper = storeMemberMapper;
        this.storeMapper = storeMapper;
        this.loginLogMapper = loginLogMapper;
        this.jwtUtil = jwtUtil;
    }

    public TokenResponse login(LoginRequest request, HttpServletRequest httpRequest) {
        String account = request.username().trim();
        // 单租户阶段按 username 查（多租户需先按 tenantCode/域名确定 tenant_id）
        List<SysUser> matched = userMapper.selectList(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, account)
                .last("limit 2"));
        SysUser user = matched.isEmpty() ? null : matched.get(0);

        if (user == null) {
            recordLogin(null, account, "FAIL", httpRequest);
            throw new BizException(ErrorCode.LOGIN_FAILED, "账号或密码错误");
        }
        if (user.getPasswordHash() == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            recordLogin(user, account, "FAIL", httpRequest);
            throw new BizException(ErrorCode.LOGIN_FAILED, "账号或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            recordLogin(user, account, "FAIL", httpRequest);
            throw new BizException(ErrorCode.ACCOUNT_DISABLED, "账号已停用，请联系店长");
        }
        StoreMember membership = storeMemberMapper.selectOne(new LambdaQueryWrapper<StoreMember>()
                .eq(StoreMember::getTenantId, user.getTenantId())
                .eq(StoreMember::getUserId, user.getId())
                .last("limit 1"));
        if (membership == null) {
            recordLogin(user, account, "FAIL", httpRequest);
            throw new BizException(ErrorCode.LOGIN_FAILED, "仅支持门店终端账号登录");
        }

        LocalDateTime now = LocalDateTime.now();
        userMapper.update(null, new LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getId, user.getId())
                .set(SysUser::getLastLoginAt, now));
        recordLogin(user, account, "SUCCESS", httpRequest);

        String role = "MANAGER".equalsIgnoreCase(membership.getInStoreRole()) ? "manager" : "clerk";
        String token = jwtUtil.generate(user.getId(), membership.getStoreId(), role);
        return new TokenResponse(token, jwtUtil.getExpireSeconds());
    }

    public UserInfoResponse me() {
        CurrentUser current = AuthContext.require();
        SysUser user = current.user();
        Store store = storeMapper.selectById(current.storeId());
        String title = "manager".equals(current.businessRole()) ? "门店终端 · 店长" : "门店终端 · 店员";
        return new UserInfoResponse(
                user.getId(),
                user.getUsername(),
                user.getRealName(),
                user.getPhone(),
                current.businessRole(),
                current.storeId(),
                store == null ? null : store.getName(),
                store == null ? null : store.getCode(),
                title,
                user.getStatus(),
                user.getLastLoginAt()
        );
    }

    private void recordLogin(SysUser user, String account, String result, HttpServletRequest request) {
        try {
            LoginLog entry = new LoginLog();
            entry.setId(com.qinghe.paycloud.common.TimeUtil.newId("ll"));
            entry.setTenantId(user == null ? DEFAULT_TENANT : user.getTenantId());
            entry.setUserId(user == null ? null : user.getId());
            entry.setStoreId(user == null ? null : user.getStoreId());
            entry.setUsername(truncate(account, 64));
            entry.setLoginMethod("PASSWORD");
            entry.setLoginAt(LocalDateTime.now());
            entry.setIp(truncate(resolveIp(request), 64));
            entry.setResult(result);
            entry.setUserAgent(truncate(request.getHeader("User-Agent"), 255));
            entry.setCreatedAt(LocalDateTime.now());
            loginLogMapper.insert(entry);
        } catch (Exception e) {
            log.warn("写入登录日志失败: {}", e.getMessage());
        }
    }

    private String resolveIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
