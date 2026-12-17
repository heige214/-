package com.qinghe.paycloud.auth.dto;
import java.util.List;
public record AuthContextResponse(
        UserInfoResponse user, String portal, List<String> roles, List<String> permissions,
        int permVersion, String scopeType, List<String> scopeIds, String tenantId, String storeId) {
}
