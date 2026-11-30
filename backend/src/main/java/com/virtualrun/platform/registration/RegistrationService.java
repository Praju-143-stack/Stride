package com.virtualrun.platform.registration;

import com.virtualrun.platform.auth.AuthService;
import com.virtualrun.platform.common.exception.BadRequestException;
import com.virtualrun.platform.common.exception.ConflictException;
import com.virtualrun.platform.event.Event;
import com.virtualrun.platform.event.EventService;
import com.virtualrun.platform.event.EventStatus;
import com.virtualrun.platform.registration.dto.AdminRegistrationResponse;
import com.virtualrun.platform.registration.dto.CreateRegistrationRequest;
import com.virtualrun.platform.registration.dto.RegistrationResponse;
import com.virtualrun.platform.user.User;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RegistrationService {

    private final EventRegistrationRepository registrationRepository;
    private final AuthService authService;
    private final EventService eventService;

    public RegistrationService(
            EventRegistrationRepository registrationRepository,
            AuthService authService,
            EventService eventService
    ) {
        this.registrationRepository = registrationRepository;
        this.authService = authService;
        this.eventService = eventService;
    }

    @Transactional
    public RegistrationResponse registerForEvent(String userEmail, CreateRegistrationRequest request) {
        User participant = authService.getByEmailOrThrow(userEmail);
        Event event = eventService.findEntityById(request.eventId());

        if (event.getStatus() == EventStatus.CLOSED || event.getEndDate().isBefore(LocalDate.now())) {
            throw new BadRequestException("Registration is closed for this virtual event.");
        }

        String requestedDistance = request.selectedDistance().trim();
        if (!event.getDistanceList().contains(requestedDistance)) {
            throw new BadRequestException("Selected distance is not available for this event.");
        }

        if (registrationRepository.existsByParticipantIdAndEventId(participant.getId(), event.getId())) {
            throw new ConflictException("You are already registered for this event.");
        }

        EventRegistration registration = new EventRegistration();
        registration.setParticipant(participant);
        registration.setEvent(event);
        registration.setSelectedDistance(requestedDistance);

        EventRegistration saved = registrationRepository.save(registration);
        return RegistrationResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<RegistrationResponse> listParticipantRegistrations(String userEmail) {
        User participant = authService.getByEmailOrThrow(userEmail);
        return registrationRepository.findByParticipantIdOrderByRegistrationDateDesc(participant.getId())
                .stream()
                .map(RegistrationResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AdminRegistrationResponse> listAdminRegistrations(Long eventId) {
        List<EventRegistration> rows = eventId != null
                ? registrationRepository.findByEventIdOrderByRegistrationDateDesc(eventId)
                : registrationRepository.findAllByOrderByRegistrationDateDesc();
        return rows.stream()
                .map(AdminRegistrationResponse::from)
                .toList();
    }
}
