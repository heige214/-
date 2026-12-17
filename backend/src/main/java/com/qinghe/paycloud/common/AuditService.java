package com.qinghe.paycloud.common;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.qinghe.paycloud.auth.AuthContext;
import com.qinghe.paycloud.auth.CurrentUser;
import com.qinghe.paycloud.entity.AuditLog;
import com.qinghe.paycloud.mapper.AuditLogMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

/**
 * 审计日志：写 audit_log（只追加），记录操作人、门店、角色快照与变更内容。
 */
@Service
public class AuditService {

    private final AuditLogMapper auditLogMapper;
    private final ObjectMapper objectMapper;

    public AuditService(AuditLogMapper auditLogMapper, ObjectMapper objectMapper) {
        this.auditLogMapper = auditLogMapper;
        this.objectMapper = objectMapper;
    }

    public void record(String action, String targetType, String targetId, Map<String, Object> detail) {
        CurrentUser current = AuthContext.get();
        if (current == null) {
            return;
        }
        AuditLog log = new AuditLog();
        log.setTenantId(current.tenantId());
        log.setStoreId(current.storeId());
        log.setActorId(current.userId());
        log.setPortal("STORE");
        log.setRoleSnapshot(writeJson(current.roleIds()));
        log.setResourceType(targetType);
        log.setResourceId(targetId);
        log.setAction(action);
        log.setAfterValue(detail == null ? null : writeJson(detail));
        log.setResult("SUCCESS");
        log.setTraceId(UUID.randomUUID().toString().replace("-", "").substring(0, 16));
        log.setCreatedAt(LocalDateTime.now());
        auditLogMapper.insert(log);
    }

    private String writeJson(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return null;
        }
    }
}
