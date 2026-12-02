package com.unigig.backend.dto;

import com.unigig.backend.entity.User;
import com.unigig.backend.entity.UserRole;

public record ClientProfileResponse(
        Long userId,
        String fullName,
        String email,
        UserRole role
) {
    public static ClientProfileResponse from(User user) {
        return new ClientProfileResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole()
        );
    }
}
