package com.virtualrun.platform.event.dto;

import com.virtualrun.platform.event.Event;
import java.time.LocalDate;
import java.util.List;

public record EventResponse(
        Long id,
        String title,
        String subtitle,
        String description,
        LocalDate startDate,
        LocalDate endDate,
        String status,
        long participantsCount,
        List<String> distances
) {
    public static EventResponse from(Event event, long participantsCount) {
        return new EventResponse(
                event.getId(),
                event.getEventName(),
                event.getSubtitle(),
                event.getDescription(),
                event.getStartDate(),
                event.getEndDate(),
                event.getStatus().name(),
                participantsCount,
                event.getDistanceList()
        );
    }
}
