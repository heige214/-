package com.qinghe.paycloud.auth;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
@Component
public class JwtUtil {
    private final SecretKey key;
    private final long expireSeconds;
    public JwtUtil(@Value("${app.jwt.secret}") String secret,
                   @Value("${app.jwt.expire-hours:168}") long expireHours) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expireSeconds = expireHours * 3600L;
    }
    public String generate(String userId, String tenantId, String portal, int permVersion) {
        Instant now = Instant.now();
        return Jwts.builder().subject(userId)
                .claim("tenantId", tenantId).claim("portal", portal).claim("permVersion", permVersion)
                .issuedAt(Date.from(now)).expiration(Date.from(now.plusSeconds(expireSeconds)))
                .signWith(key).compact();
    }
    public Claims parse(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }
    public long getExpireSeconds() { return expireSeconds; }
}
