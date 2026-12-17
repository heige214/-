package com.qinghe.paycloud.common;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.qinghe.paycloud.auth.AuthContext;
import com.qinghe.paycloud.entity.AuditLog;
import com.qinghe.paycloud.entity.StoreStaff;
import com.qinghe.paycloud.mapper.AuditLogMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;

@Service
public class AuditService {

    private final AuditLogMapper auditLogMapper;
    private final ObjectMapper objectMapper;

    public AuditService(AuditLogMapper auditLogMapper, ObjectMapper objectMapper) {
        this.auditLogMapper = auditLogMapper;
        this.objectMapper = objectMapper;
    }

    /** 记录当前登录人的敏感操作；detail 可为 null */
    public void record(String action, String targetType, String targetId, Map<String, Object> detail) {
        StoreStaff current = AuthContext.get();
        if (current == null) {
            return;
        }
        AuditLog log = new AuditLog();
        log.setStoreId(current.getStoreId());
        log.setStaffId(current.getId());
        log.setStaffRole(current.getRole());
        log.setAction(action);
        log.setTargetType(targetType);
        log.setTargetId(targetId);
        if (detail != null) {
            try {
                log.setDetail(objectMapper.writeValueAsString(detail));
            } catch (Exception ignored) {
                // detail 序列化失败不影响主流程
            }
        }
        log.setCreatedAt(LocalDateTime.now());
        auditLogMapper.insert(log);
    }

    /** 店长专属校验 */
    public static void requireManager(StoreStaff staff, String message) {
        if (staff == null || !"manager".equals(staff.getRole())) {
            throw new BizException(ErrorCode.FORBIDDEN, message);
        }
    }
}
