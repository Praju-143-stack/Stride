package com.virtualrun.platform.buddy.dto;

import com.virtualrun.platform.buddy.BuddyRequest;
import java.time.LocalDateTime;

public record BuddyRequestResponse(
        Long id,
        Long senderUserId,
        String senderName,
        String senderCity,
        Long receiverUserId,
        String receiverName,
        String receiverCity,
        String status,
        String message,
        LocalDateTime createdAt,
        LocalDateTime respondedAt
) {
    public static BuddyRequestResponse from(BuddyRequest req) {
        return new BuddyRequestResponse(
                req.getId(),
                req.getSender().getId(),
                req.getSender().getFullName(),
                req.getSender().getCity(),
                req.getReceiver().getId(),
                req.getReceiver().getFullName(),
                req.getReceiver().getCity(),
                req.getStatus(),
                req.getMessage(),
                req.getCreatedAt(),
                req.getRespondedAt()
        );
    }
}
