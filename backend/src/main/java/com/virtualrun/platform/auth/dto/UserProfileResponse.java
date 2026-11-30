package com.virtualrun.platform.auth.dto;

import com.virtualrun.platform.user.User;
import java.time.LocalDate;

public record UserProfileResponse(
        Long id,
        String fullName,
        String email,
        String city,
        String role,
        LocalDate joinedDate
) {
    public static UserProfileResponse from(User user) {
        return new UserProfileResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getCity(),
                user.getRole().name(),
                user.getRegistrationDate() != null ? user.getRegistrationDate().toLocalDate() : LocalDate.now()
        );
    }
}
