package com.qinghe.paycloud.auth;
import com.qinghe.paycloud.auth.dto.*;
import com.qinghe.paycloud.common.Result;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService authService;
    public AuthController(AuthService authService) { this.authService = authService; }
    @PostMapping("/login")
    public Result<TokenResponse> login(@Valid @RequestBody LoginRequest request, HttpServletRequest http) {
        String portal = http.getHeader("X-Portal");
        if (portal == null || portal.isBlank()) portal = "STORE";
        return Result.ok(authService.login(request, portal.toUpperCase(), http));
    }
    @GetMapping("/me")
    public Result<UserInfoResponse> me() { return Result.ok(authService.me()); }
    @GetMapping("/me/permissions")
    public Result<AuthContextResponse> permissions() { return Result.ok(authService.context()); }
    @PostMapping("/logout")
    public Result<Void> logout() { return Result.ok(); }
}
