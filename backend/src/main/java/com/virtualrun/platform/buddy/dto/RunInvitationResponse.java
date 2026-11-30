package com.virtualrun.platform.buddy.dto;

import com.virtualrun.platform.buddy.RunInvitation;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record RunInvitationResponse(
        Long id,
        Long groupRunId,
        Long senderUserId,
        String senderName,
        Long receiverUserId,
        String receiverName,
        String runTitle,
        LocalDate runDate,
        String startTime,
        String meetingPoint,
        String targetDistance,
        String expectedPace,
        String visibility,
        String status,
        LocalDateTime createdAt,
        LocalDateTime respondedAt
) {
    public static RunInvitationResponse from(RunInvitation inv) {
        return new RunInvitationResponse(
                inv.getId(),
                inv.getGroupRun() != null ? inv.getGroupRun().getId() : null,
                inv.getSender().getId(),
                inv.getSender().getFullName(),
                inv.getReceiver().getId(),
                inv.getReceiver().getFullName(),
                inv.getRunTitle(),
                inv.getRunDate(),
                inv.getStartTime(),
                inv.getMeetingPoint(),
                inv.getTargetDistance(),
                inv.getExpectedPace(),
                inv.getVisibility(),
                inv.getStatus(),
                inv.getCreatedAt(),
                inv.getRespondedAt()
        );
    }
}
