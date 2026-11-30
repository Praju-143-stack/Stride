package com.virtualrun.platform.safety;

import com.virtualrun.platform.auth.AuthService;
import com.virtualrun.platform.common.exception.BadRequestException;
import com.virtualrun.platform.common.exception.ResourceNotFoundException;
import com.virtualrun.platform.gps.GpsRun;
import com.virtualrun.platform.gps.GpsRunRepository;
import com.virtualrun.platform.safety.dto.AdminEmergencyIncidentResponse;
import com.virtualrun.platform.safety.dto.EmergencyConfigurationRequest;
import com.virtualrun.platform.safety.dto.EmergencyConfigurationResponse;
import com.virtualrun.platform.safety.dto.EmergencyContactRequest;
import com.virtualrun.platform.safety.dto.EmergencyContactResponse;
import com.virtualrun.platform.safety.dto.EmergencyIncidentResponse;
import com.virtualrun.platform.safety.dto.PublicSharedLocationResponse;
import com.virtualrun.platform.safety.dto.ShareEmergencyLocationRequest;
import com.virtualrun.platform.user.User;
import com.virtualrun.platform.user.UserRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handles private participant emergency contacts (ICE), admin-configurable regional helplines,
 * general runner medical safety guidance, and explicit consent-based SOS location sharing.
 */
@Service
public class SafetyService {

    private final EmergencyContactRepository contactRepository;
    private final EmergencyConfigurationRepository configRepository;
    private final EmergencyIncidentRepository incidentRepository;
    private final GpsRunRepository gpsRunRepository;
    private final UserRepository userRepository;
    private final AuthService authService;

    public SafetyService(
            EmergencyContactRepository contactRepository,
            EmergencyConfigurationRepository configRepository,
            EmergencyIncidentRepository incidentRepository,
            GpsRunRepository gpsRunRepository,
            UserRepository userRepository,
            AuthService authService
    ) {
        this.contactRepository = contactRepository;
        this.configRepository = configRepository;
        this.incidentRepository = incidentRepository;
        this.gpsRunRepository = gpsRunRepository;
        this.userRepository = userRepository;
        this.authService = authService;
    }

    @Transactional(readOnly = true)
    public List<EmergencyContactResponse> listMyContacts(String userEmail) {
        User owner = authService.getByEmailOrThrow(userEmail);
        return contactRepository.findByParticipantIdOrderByPrimaryDescCreatedAtAsc(owner.getId())
                .stream()
                .map(EmergencyContactResponse::from)
                .toList();
    }

    @Transactional
    public EmergencyContactResponse addContact(String userEmail, EmergencyContactRequest request) {
        User owner = authService.getByEmailOrThrow(userEmail);
        List<EmergencyContact> existing = contactRepository.findByParticipantIdOrderByPrimaryDescCreatedAtAsc(owner.getId());
        if (existing.size() >= 10) {
            throw new BadRequestException("Maximum of 10 emergency contacts allowed per account.");
        }

        boolean makePrimary = Boolean.TRUE.equals(request.primary()) || existing.isEmpty();
        if (makePrimary) {
            clearPrimaryFlags(existing);
        }

        EmergencyContact contact = new EmergencyContact();
        contact.setParticipant(owner);
        contact.setContactName(request.contactName().trim());
        contact.setRelationship(request.relationship().trim());
        contact.setPhoneNumber(request.phoneNumber().trim());
        contact.setPrimary(makePrimary);
        return EmergencyContactResponse.from(contactRepository.save(contact));
    }

    @Transactional
    public EmergencyContactResponse updateContact(Long contactId, String userEmail, EmergencyContactRequest request) {
        User owner = authService.getByEmailOrThrow(userEmail);
        EmergencyContact contact = findOwnedContactOrThrow(contactId, owner.getId());

        if (Boolean.TRUE.equals(request.primary())) {
            List<EmergencyContact> existing = contactRepository.findByParticipantIdOrderByPrimaryDescCreatedAtAsc(owner.getId());
            clearPrimaryFlags(existing);
            contact.setPrimary(true);
        } else if (request.primary() != null) {
            contact.setPrimary(false);
        }

        contact.setContactName(request.contactName().trim());
        contact.setRelationship(request.relationship().trim());
        contact.setPhoneNumber(request.phoneNumber().trim());
        return EmergencyContactResponse.from(contactRepository.save(contact));
    }

    @Transactional
    public void deleteContact(Long contactId, String userEmail) {
        User owner = authService.getByEmailOrThrow(userEmail);
        EmergencyContact contact = findOwnedContactOrThrow(contactId, owner.getId());
        contactRepository.delete(contact);
    }

    @Transactional(readOnly = true)
    public EmergencyConfigurationResponse getConfiguration() {
        EmergencyConfiguration cfg = configRepository.findById(SafetyBootstrapRunner.DEFAULT_CONFIG_ID)
                .orElseThrow(() -> new ResourceNotFoundException("Emergency configuration has not been initialized."));
        return EmergencyConfigurationResponse.from(cfg);
    }

    @Transactional
    public EmergencyConfigurationResponse updateConfiguration(String adminEmail, EmergencyConfigurationRequest request) {
        User admin = authService.getByEmailOrThrow(adminEmail);
        EmergencyConfiguration cfg = configRepository.findById(SafetyBootstrapRunner.DEFAULT_CONFIG_ID)
                .orElseGet(() -> {
                    EmergencyConfiguration created = new EmergencyConfiguration();
                    created.setId(SafetyBootstrapRunner.DEFAULT_CONFIG_ID);
                    return created;
                });
        cfg.setRegionLabel(request.regionLabel().trim());
        cfg.setEmergencyServiceNumber(request.emergencyServiceNumber().trim());
        cfg.setAmbulanceNumber(request.ambulanceNumber().trim());
        cfg.setAvailabilityNotice(request.availabilityNotice().trim());
        cfg.setFirstAidGuidance(request.firstAidGuidance().trim());
        cfg.setHeatExhaustionSigns(request.heatExhaustionSigns().trim());
        cfg.setDehydrationSigns(request.dehydrationSigns().trim());
        cfg.setWhenToStop(request.whenToStop().trim());
        cfg.setSeekHelpGuidance(request.seekHelpGuidance().trim());
        cfg.setEmergencyInstructions(request.emergencyInstructions().trim());
        cfg.setUpdatedBy(admin);
        return EmergencyConfigurationResponse.from(configRepository.save(cfg));
    }

    @Transactional
    public EmergencyIncidentResponse triggerAssistance(String userEmail, ShareEmergencyLocationRequest request) {
        User owner = authService.getByEmailOrThrow(userEmail);
        GpsRun linkedRun = null;
        if (request.gpsRunId() != null) {
            linkedRun = gpsRunRepository.findById(request.gpsRunId())
                    .orElseThrow(() -> new ResourceNotFoundException("GPS run not found with ID: " + request.gpsRunId()));
            if (!linkedRun.getParticipant().getId().equals(owner.getId())) {
                throw new AccessDeniedException("You cannot attach emergency assistance to another participant's run.");
            }
            linkedRun.setEmergencyStatus("ASSISTANCE_REQUESTED");
            linkedRun.setEmergencyUpdatedAt(LocalDateTime.now());
            gpsRunRepository.save(linkedRun);
        }

        boolean sharingActive = false;
        String shareToken = null;
        if ("SHARE_LOCATION".equals(request.actionType())) {
            if (!request.consentToShareLocation()) {
                throw new BadRequestException("Explicit consent is required before sharing live emergency location.");
            }
            if (request.latitude() == null || request.longitude() == null) {
                throw new BadRequestException("Valid GPS coordinates are required when sharing live location.");
            }
            sharingActive = true;
            shareToken = UUID.randomUUID().toString().replace("-", "");
        } else if (request.consentToShareLocation() && request.latitude() != null && request.longitude() != null) {
            sharingActive = true;
            shareToken = UUID.randomUUID().toString().replace("-", "");
        }

        EmergencyIncident incident = new EmergencyIncident();
        incident.setParticipant(owner);
        incident.setGpsRun(linkedRun);
        incident.setStatus("ASSISTANCE_REQUESTED");
        incident.setActionType(request.actionType());
        if (sharingActive) {
            incident.setSharedLatitude(request.latitude());
            incident.setSharedLongitude(request.longitude());
            incident.setLocationAccuracyM(request.accuracyMeters());
        }
        incident.setLocationSharingActive(sharingActive);
        incident.setShareToken(shareToken);
        incident.setNotes(request.notes() != null && !request.notes().isBlank() ? request.notes().trim() : null);

        return EmergencyIncidentResponse.from(incidentRepository.save(incident));
    }

    @Transactional
    public EmergencyIncidentResponse stopLocationSharing(Long incidentId, String userEmail) {
        User owner = authService.getByEmailOrThrow(userEmail);
        EmergencyIncident incident = findOwnedIncidentOrThrow(incidentId, owner.getId());
        incident.setLocationSharingActive(false);
        return EmergencyIncidentResponse.from(incidentRepository.save(incident));
    }

    @Transactional
    public EmergencyIncidentResponse resolveIncident(Long incidentId, String userEmail) {
        User owner = authService.getByEmailOrThrow(userEmail);
        EmergencyIncident incident = findOwnedIncidentOrThrow(incidentId, owner.getId());
        incident.setStatus("EMERGENCY_RESOLVED");
        incident.setLocationSharingActive(false);
        incident.setResolvedAt(LocalDateTime.now());
        if (incident.getGpsRun() != null) {
            incident.getGpsRun().setEmergencyStatus("EMERGENCY_RESOLVED");
            incident.getGpsRun().setEmergencyUpdatedAt(LocalDateTime.now());
            gpsRunRepository.save(incident.getGpsRun());
        }
        return EmergencyIncidentResponse.from(incidentRepository.save(incident));
    }

    @Transactional(readOnly = true)
    public List<EmergencyIncidentResponse> listMyIncidents(String userEmail) {
        User owner = authService.getByEmailOrThrow(userEmail);
        return incidentRepository.findByParticipantIdOrderByRequestedAtDesc(owner.getId())
                .stream()
                .map(EmergencyIncidentResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public PublicSharedLocationResponse getPublicSharedLocation(String shareToken) {
        EmergencyIncident incident = incidentRepository.findByShareTokenAndLocationSharingActiveTrue(shareToken)
                .orElseThrow(() -> new ResourceNotFoundException("Live emergency share link is inactive or unavailable."));
        return PublicSharedLocationResponse.from(incident);
    }

    @Transactional(readOnly = true)
    public List<AdminEmergencyIncidentResponse> listSanitizedIncidentsForAdmin() {
        return incidentRepository.findAllByOrderByRequestedAtDesc()
                .stream()
                .map(AdminEmergencyIncidentResponse::from)
                .toList();
    }

    @Transactional
    public void setUserRestrictedStatus(Long userId, boolean restricted) {
        User target = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));
        if (target.getRole() == com.virtualrun.platform.user.Role.ADMIN) {
            throw new BadRequestException("Administrator accounts cannot be restricted via moderation.");
        }
        target.setRestricted(restricted);
        userRepository.save(target);
    }

    private void clearPrimaryFlags(List<EmergencyContact> contacts) {
        for (EmergencyContact contact : contacts) {
            if (contact.isPrimary()) {
                contact.setPrimary(false);
                contactRepository.save(contact);
            }
        }
    }

    private EmergencyContact findOwnedContactOrThrow(Long contactId, Long ownerId) {
        EmergencyContact contact = contactRepository.findById(contactId)
                .orElseThrow(() -> new ResourceNotFoundException("Emergency contact not found with ID: " + contactId));
        if (!contact.getParticipant().getId().equals(ownerId)) {
            throw new AccessDeniedException("Emergency contacts are private to the account owner.");
        }
        return contact;
    }

    private EmergencyIncident findOwnedIncidentOrThrow(Long incidentId, Long ownerId) {
        EmergencyIncident incident = incidentRepository.findById(incidentId)
                .orElseThrow(() -> new ResourceNotFoundException("Emergency incident not found with ID: " + incidentId));
        if (!incident.getParticipant().getId().equals(ownerId)) {
            throw new AccessDeniedException("Emergency incidents are private to the account owner.");
        }
        return incident;
    }
}
