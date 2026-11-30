package com.virtualrun.platform.buddy.dto;

import com.virtualrun.platform.buddy.GroupRunMember;
import java.time.LocalDateTime;

public record GroupRunMemberResponse(
        Long userId,
        String displayName,
        String cityArea,
        String role,
        boolean liveLocationConsent,
        Double lastLat,
        Double lastLng,
        LocalDateTime lastLocationAt,
        LocalDateTime joinedAt
) {
    public static GroupRunMemberResponse from(GroupRunMember member, boolean groupActive) {
        boolean shareCoords = groupActive && member.isLiveLocationConsent();
        return new GroupRunMemberResponse(
                member.getUser().getId(),
                member.getUser().getFullName(),
                member.getUser().getCity(),
                member.getRole(),
                member.isLiveLocationConsent(),
                shareCoords ? member.getLastLat() : null,
                shareCoords ? member.getLastLng() : null,
                shareCoords ? member.getLastLocationAt() : null,
                member.getJoinedAt()
        );
    }
}
