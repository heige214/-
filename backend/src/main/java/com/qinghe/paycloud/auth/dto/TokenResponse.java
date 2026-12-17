package com.qinghe.paycloud.auth.dto;

/**
 * 对齐 openapi.yaml 的 TokenPair（当前只发访问令牌，refreshToken 暂不启用）。
 */
public record TokenResponse(String accessToken, long expiresIn) {
}
