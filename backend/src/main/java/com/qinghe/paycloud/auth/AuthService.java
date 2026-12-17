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
import com.qinghe.paycloud.entity.StoreStaff;
import com.qinghe.paycloud.mapper.LoginLogMapper;
import com.qinghe.paycloud.mapper.StoreMapper;
import com.qinghe.paycloud.mapper.StoreStaffMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final StoreStaffMapper staffMapper;
    private final StoreMapper storeMapper;
    private final LoginLogMapper loginLogMapper;
    private final JwtUtil jwtUtil;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public AuthService(StoreStaffMapper staffMapper, StoreMapper storeMapper,
                       LoginLogMapper loginLogMapper, JwtUtil jwtUtil) {
        this.staffMapper = staffMapper;
        this.storeMapper = storeMapper;
        this.loginLogMapper = loginLogMapper;
        this.jwtUtil = jwtUtil;
    }

    public TokenResponse login(LoginRequest request, HttpServletRequest httpRequest) {
        String account = request.username().trim();
        StoreStaff staff = staffMapper.selectOne(
                new LambdaQueryWrapper<StoreStaff>().eq(StoreStaff::getPhone, account));

        if (staff == null) {
            recordLogin(null, account, 0, "ACCOUNT_NOT_FOUND", httpRequest);
            throw new BizException(ErrorCode.LOGIN_FAILED, "账号或密码错误");
        }
        if (staff.getPasswordHash() == null
                || !passwordEncoder.matches(request.password(), staff.getPasswordHash())) {
            recordLogin(staff, account, 0, "WRONG_PASSWORD", httpRequest);
            throw new BizException(ErrorCode.LOGIN_FAILED, "账号或密码错误");
        }
        if (staff.getStatus() == null || staff.getStatus() != 1) {
            recordLogin(staff, account, 0, "ACCOUNT_DISABLED", httpRequest);
            throw new BizException(ErrorCode.ACCOUNT_DISABLED, "账号已停用，请联系店长");
        }

        LocalDateTime now = LocalDateTime.now();
        staffMapper.update(null, new LambdaUpdateWrapper<StoreStaff>()
                .eq(StoreStaff::getId, staff.getId())
                .set(StoreStaff::getLastLoginAt, now));
        recordLogin(staff, account, 1, null, httpRequest);

        String token = jwtUtil.generate(staff.getId(), staff.getStoreId(), staff.getRole());
        return new TokenResponse(token, jwtUtil.getExpireSeconds());
    }

    public UserInfoResponse me() {
        StoreStaff staff = AuthContext.require();
        return toUserInfo(staff);
    }

    private UserInfoResponse toUserInfo(StoreStaff staff) {
        Store store = staff.getStoreId() == null ? null : storeMapper.selectById(staff.getStoreId());
        String title = "manager".equals(staff.getRole()) ? "门店终端 · 店长" : "门店终端 · 店员";
        return new UserInfoResponse(
                staff.getId(),
                staff.getPhone(),
                staff.getName(),
                staff.getPhone(),
                staff.getRole(),
                staff.getStoreId(),
                store == null ? null : store.getName(),
                store == null ? null : store.getCode(),
                title,
                staff.getStatus(),
                staff.getLastLoginAt()
        );
    }

    private void recordLogin(StoreStaff staff, String account, int result, String failReason,
                             HttpServletRequest request) {
        try {
            LoginLog entry = new LoginLog();
            entry.setStoreId(staff == null ? null : staff.getStoreId());
            entry.setStaffId(staff == null ? null : staff.getId());
            entry.setAccount(truncate(account, 64));
            entry.setResult(result);
            entry.setFailReason(failReason);
            entry.setIp(truncate(resolveIp(request), 64));
            String ua = request.getHeader("User-Agent");
            entry.setUserAgent(truncate(ua, 255));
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
