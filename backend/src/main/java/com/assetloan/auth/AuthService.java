package com.assetloan.auth;

import com.assetloan.auth.dto.LoginRequest;
import com.assetloan.auth.dto.LoginResponse;
import com.assetloan.auth.dto.UserProfile;
import com.assetloan.common.exception.UnauthorizedException;
import com.assetloan.user.User;
import com.assetloan.user.UserRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    /** Pesan sama untuk username tak dikenal maupun password salah, agar username tidak bisa ditebak. */
    static final String INVALID_CREDENTIALS = "Username atau password salah";

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final LoginAttemptService loginAttempts;

    public AuthService(AuthenticationManager authenticationManager, UserRepository userRepository,
                       JwtService jwtService, LoginAttemptService loginAttempts) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.jwtService = jwtService;
        this.loginAttempts = loginAttempts;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request, String clientIp) {
        String username = request.username().trim();
        loginAttempts.ensureNotLocked(username, clientIp);
        try {
            authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(username, request.password()));
        } catch (AuthenticationException ex) {
            loginAttempts.recordFailure(username, clientIp);
            throw new UnauthorizedException(INVALID_CREDENTIALS);
        }
        loginAttempts.recordSuccess(username, clientIp);

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UnauthorizedException(INVALID_CREDENTIALS));
        JwtService.IssuedToken token = jwtService.issue(user);
        return new LoginResponse(token.value(), token.expiresAt(), UserProfile.from(user));
    }
}
