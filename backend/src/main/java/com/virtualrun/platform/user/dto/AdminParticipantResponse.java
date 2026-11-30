package com.virtualrun.platform.user.dto;

import com.virtualrun.platform.user.User;
import java.math.BigDecimal;
import java.time.LocalDate;

public record AdminParticipantResponse(
        Long id,
        String fullName,
        String email,
        String city,
        String role,
        LocalDate joinedDate,
        long registrationsCount,
        long approvedRunsCount,
        BigDecimal verifiedDistanceKm,
        long certificatesCount,
        boolean restricted
) {
    public AdminParticipantResponse(
            Long id,
            String fullName,
            String email,
            String city,
            String role,
            LocalDate joinedDate,
            long registrationsCount,
            long approvedRunsCount,
            BigDecimal verifiedDistanceKm,
            long certificatesCount
    ) {
        this(id, fullName, email, city, role, joinedDate, registrationsCount, approvedRunsCount, verifiedDistanceKm, certificatesCount, false);
    }

    public static AdminParticipantResponse from(
            User user,
            long registrationsCount,
            long approvedRunsCount,
            BigDecimal verifiedDistanceKm,
            long certificatesCount
    ) {
        return new AdminParticipantResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getCity(),
                user.getRole().name(),
                user.getRegistrationDate() != null ? user.getRegistrationDate().toLocalDate() : LocalDate.now(),
                registrationsCount,
                approvedRunsCount,
                verifiedDistanceKm != null ? verifiedDistanceKm : BigDecimal.ZERO,
                certificatesCount,
                user.isRestricted()
        );
    }
}
