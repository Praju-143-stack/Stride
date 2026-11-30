package com.virtualrun.platform.safety.dto;

import com.virtualrun.platform.safety.EmergencyContact;
import java.time.LocalDateTime;

public record EmergencyContactResponse(
        Long id,
        String contactName,
        String relationship,
        String phoneNumber,
        boolean primary,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static EmergencyContactResponse from(EmergencyContact contact) {
        return new EmergencyContactResponse(
                contact.getId(),
                contact.getContactName(),
                contact.getRelationship(),
                contact.getPhoneNumber(),
                contact.isPrimary(),
                contact.getCreatedAt(),
                contact.getUpdatedAt()
        );
    }
}
