package com.assetloan.auth;

import com.assetloan.common.exception.UnauthorizedException;
import com.assetloan.user.User;
import com.assetloan.user.UserRepository;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

/** Menerjemahkan token yang sudah terverifikasi menjadi entity {@link User} yang masih ada di database. */
@Service
public class CurrentUserService {

    private final UserRepository userRepository;

    public CurrentUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User require(Jwt jwt) {
        return userRepository.findByUsername(jwt.getSubject())
                .orElseThrow(() -> new UnauthorizedException("Akun tidak lagi terdaftar"));
    }
}
