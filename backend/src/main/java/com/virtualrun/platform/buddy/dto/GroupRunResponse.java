package com.virtualrun.platform.buddy.dto;

import com.virtualrun.platform.buddy.GroupRun;
import com.virtualrun.platform.buddy.GroupRunMember;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record GroupRunResponse(
        Long id,
        Long creatorId,
        String creatorName,
        String title,
        String description,
        LocalDate runDate,
        String startTime,
        String meetingPoint,
        String cityArea,
        String targetDistance,
        String expectedPace,
        int maxMembers,
        int memberCount,
        String visibility,
        String status,
        String plannedRouteSummary,
        boolean joinedByMe,
        boolean myLiveLocationConsent,
        LocalDateTime createdAt,
        List<GroupRunMemberResponse> members
) {
    public static GroupRunResponse from(GroupRun run, List<GroupRunMember> members, Long currentUserId) {
        boolean active = "ACTIVE".equalsIgnoreCase(run.getStatus());
        GroupRunMember me = currentUserId == null ? null : members.stream()
                .filter(m -> m.getUser().getId().equals(currentUserId))
                .findFirst()
                .orElse(null);

        return new GroupRunResponse(
                run.getId(),
                run.getCreator().getId(),
                run.getCreator().getFullName(),
                run.getTitle(),
                run.getDescription(),
                run.getRunDate(),
                run.getStartTime(),
                run.getMeetingPoint(),
                run.getCityArea(),
                run.getTargetDistance(),
                run.getExpectedPace(),
                run.getMaxMembers(),
                members.size(),
                run.getVisibility(),
                run.getStatus(),
                run.getPlannedRouteSummary(),
                me != null,
                me != null && me.isLiveLocationConsent(),
                run.getCreatedAt(),
                members.stream().map(m -> GroupRunMemberResponse.from(m, active)).toList()
        );
    }
}
