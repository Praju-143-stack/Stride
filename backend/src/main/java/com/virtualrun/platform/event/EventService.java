package com.virtualrun.platform.event;

import com.virtualrun.platform.certificate.CertificateRepository;
import com.virtualrun.platform.common.exception.BadRequestException;
import com.virtualrun.platform.common.exception.ResourceNotFoundException;
import com.virtualrun.platform.event.dto.CreateEventRequest;
import com.virtualrun.platform.event.dto.EventResponse;
import com.virtualrun.platform.event.dto.UpdateEventRequest;
import com.virtualrun.platform.registration.EventRegistrationRepository;
import com.virtualrun.platform.submission.RunSubmissionRepository;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EventService {

    private final EventRepository eventRepository;
    private final EventRegistrationRepository registrationRepository;
    private final RunSubmissionRepository submissionRepository;
    private final CertificateRepository certificateRepository;

    public EventService(
            EventRepository eventRepository,
            EventRegistrationRepository registrationRepository,
            RunSubmissionRepository submissionRepository,
            CertificateRepository certificateRepository
    ) {
        this.eventRepository = eventRepository;
        this.registrationRepository = registrationRepository;
        this.submissionRepository = submissionRepository;
        this.certificateRepository = certificateRepository;
    }

    @Transactional(readOnly = true)
    public List<EventResponse> listAllEvents() {
        List<Event> events = eventRepository.findAllByOrderByStartDateDesc();
        Map<Long, Long> countsByEvent = new HashMap<>();
        for (Object[] row : registrationRepository.countGroupedByEventId()) {
            countsByEvent.put((Long) row[0], (Long) row[1]);
        }
        return events.stream()
                .map(event -> EventResponse.from(event, countsByEvent.getOrDefault(event.getId(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    public EventResponse getEventById(Long id) {
        Event event = findEntityById(id);
        return EventResponse.from(event, registrationRepository.countByEventId(event.getId()));
    }

    @Transactional
    public EventResponse createEvent(CreateEventRequest request) {
        validateEventDates(request.startDate(), request.endDate());
        String normalizedDistances = normalizeDistances(request.distances());

        Event event = new Event();
        event.setEventName(request.title().trim());
        event.setSubtitle(request.subtitle() != null ? request.subtitle().trim() : null);
        event.setDescription(request.description().trim());
        event.setStartDate(request.startDate());
        event.setEndDate(request.endDate());
        event.setTargetDistance(normalizedDistances);
        event.setStatus(deriveDefaultStatus(request.startDate(), request.endDate()));

        Event saved = eventRepository.save(event);
        return EventResponse.from(saved, 0L);
    }

    @Transactional
    public EventResponse updateEvent(Long id, UpdateEventRequest request) {
        validateEventDates(request.startDate(), request.endDate());
        String normalizedDistances = normalizeDistances(request.distances());

        Event event = findEntityById(id);
        event.setEventName(request.title().trim());
        event.setSubtitle(request.subtitle() != null ? request.subtitle().trim() : null);
        event.setDescription(request.description().trim());
        event.setStartDate(request.startDate());
        event.setEndDate(request.endDate());
        event.setTargetDistance(normalizedDistances);
        event.setStatus(request.status() != null
                ? request.status()
                : deriveDefaultStatus(request.startDate(), request.endDate()));

        Event saved = eventRepository.save(event);
        return EventResponse.from(saved, registrationRepository.countByEventId(saved.getId()));
    }

    @Transactional
    public void deleteEvent(Long id) {
        Event event = findEntityById(id);
        certificateRepository.deleteByEventId(event.getId());
        submissionRepository.deleteByEventId(event.getId());
        registrationRepository.deleteByEventId(event.getId());
        eventRepository.delete(event);
    }

    private static void validateEventDates(LocalDate startDate, LocalDate endDate) {
        if (endDate.isBefore(startDate)) {
            throw new BadRequestException("Event end date must be on or after the start date.");
        }
    }

    private static String normalizeDistances(List<String> distances) {
        String normalized = distances.stream()
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .distinct()
                .collect(Collectors.joining(","));
        if (normalized.isEmpty()) {
            throw new BadRequestException("Provide at least one valid distance category.");
        }
        return normalized;
    }

    private static EventStatus deriveDefaultStatus(LocalDate startDate, LocalDate endDate) {
        LocalDate today = LocalDate.now();
        if (endDate.isBefore(today)) {
            return EventStatus.CLOSED;
        }
        if (startDate.isAfter(today)) {
            return EventStatus.UPCOMING;
        }
        return EventStatus.OPEN;
    }

    @Transactional
    public EventResponse updateEventStatus(Long id, EventStatus status) {
        Event event = findEntityById(id);
        event.setStatus(status);
        Event saved = eventRepository.save(event);
        return EventResponse.from(saved, registrationRepository.countByEventId(saved.getId()));
    }

    @Transactional(readOnly = true)
    public Event findEntityById(Long id) {
        return eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Virtual event not found with ID: " + id));
    }
}
