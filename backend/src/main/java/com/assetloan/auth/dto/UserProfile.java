package com.assetloan.auth.dto;

import com.assetloan.user.Role;
import com.assetloan.user.User;

public record UserProfile(Long id, String username, String fullName, Role role) {

    public static UserProfile from(User user) {
        return new UserProfile(user.getId(), user.getUsername(), user.getFullName(), user.getRole());
    }
}
