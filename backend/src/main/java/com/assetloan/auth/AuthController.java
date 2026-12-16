package com.assetloan.auth;

import com.assetloan.auth.dto.LoginRequest;
import com.assetloan.auth.dto.LoginResponse;
import com.assetloan.auth.dto.UserProfile;
import com.assetloan.common.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final TokenRevocationService revocationService;
    private final CurrentUserService currentUserService;

    public AuthController(AuthService authService, TokenRevocationService revocationService,
                          CurrentUserService currentUserService) {
        this.authService = authService;
        this.revocationService = revocationService;
        this.currentUserService = currentUserService;
    }

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request, HttpServletRequest http) {
        return ApiResponse.ok(authService.login(request, http.getRemoteAddr()), "Login berhasil");
    }

    @PostMapping("/logout")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<Void> logout(@AuthenticationPrincipal Jwt jwt) {
        revocationService.revoke(jwt);
        return ApiResponse.ok(null, "Logout berhasil");
    }

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<UserProfile> me(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.ok(UserProfile.from(currentUserService.require(jwt)));
    }
}
