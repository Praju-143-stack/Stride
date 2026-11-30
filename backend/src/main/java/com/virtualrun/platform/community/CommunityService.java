package com.virtualrun.platform.community;

import com.virtualrun.platform.auth.AuthService;
import com.virtualrun.platform.common.exception.BadRequestException;
import com.virtualrun.platform.common.exception.ConflictException;
import com.virtualrun.platform.common.exception.ResourceNotFoundException;
import com.virtualrun.platform.community.dto.CategoryResponse;
import com.virtualrun.platform.community.dto.CommunityActivityResponse;
import com.virtualrun.platform.community.dto.ParticipantCommunitySummaryResponse;
import com.virtualrun.platform.community.dto.RecordActivityImpactRequest;
import com.virtualrun.platform.community.dto.SaveCommunityActivityRequest;
import com.virtualrun.platform.community.dto.VerifyVolunteerRequest;
import com.virtualrun.platform.community.dto.VolunteerRegistrationResponse;
import com.virtualrun.platform.gps.GpsRunService;
import com.virtualrun.platform.storage.ProofStorageService;
import com.virtualrun.platform.user.User;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class CommunityService {

    private static final List<VolunteerRegistrationStatus> ACTIVE_SLOT_STATUSES =
            List.of(VolunteerRegistrationStatus.REGISTERED, VolunteerRegistrationStatus.ATTENDED);

    private final ActivityCategoryRepository categoryRepository;
    private final CommunityActivityRepository activityRepository;
    private final VolunteerRegistrationRepository registrationRepository;
    private final ImpactRecordRepository impactRecordRepository;
    private final AuthService authService;
    private final ProofStorageService storageService;

    public CommunityService(
            ActivityCategoryRepository categoryRepository,
            CommunityActivityRepository activityRepository,
            VolunteerRegistrationRepository registrationRepository,
            ImpactRecordRepository impactRecordRepository,
            AuthService authService,
            ProofStorageService storageService
    ) {
        this.categoryRepository = categoryRepository;
        this.activityRepository = activityRepository;
        this.registrationRepository = registrationRepository;
        this.impactRecordRepository = impactRecordRepository;
        this.authService = authService;
        this.storageService = storageService;
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> listCategories() {
        return categoryRepository.findAllByOrderByDisplayOrderAsc()
                .stream()
                .map(CategoryResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CommunityActivityResponse> listActivities(
            String categoryCode,
            ActivityStatus status,
            String search,
            String location,
            LocalDate fromDate,
            LocalDate toDate,
            Double userLat,
            Double userLng
    ) {
        Map<Long, Long> countsByActivity = groupedCounts();
        String normCat = categoryCode != null && !categoryCode.isBlank() ? categoryCode.trim().toUpperCase() : null;
        String normSearch = search != null && !search.isBlank() ? search.trim().toLowerCase() : null;
        String normLocation = location != null && !location.isBlank() ? location.trim().toLowerCase() : null;
        boolean hasUserLocation = userLat != null && userLng != null
                && userLat >= -90.0 && userLat <= 90.0 && userLng >= -180.0 && userLng <= 180.0;

        List<CommunityActivityResponse> items = activityRepository.findAllByOrderByActivityDateAsc()
                .stream()
                .filter(act -> normCat == null || act.getCategory().getCode().equalsIgnoreCase(normCat))
                .filter(act -> status == null || act.getStatus() == status)
                .filter(act -> normSearch == null
                        || act.getTitle().toLowerCase().contains(normSearch)
                        || act.getDescription().toLowerCase().contains(normSearch)
                        || (act.getWaterBodyName() != null && act.getWaterBodyName().toLowerCase().contains(normSearch)))
                .filter(act -> normLocation == null || act.getLocation().toLowerCase().contains(normLocation))
                .filter(act -> fromDate == null || !act.getActivityDate().isBefore(fromDate))
                .filter(act -> toDate == null || !act.getActivityDate().isAfter(toDate))
                .map(act -> {
                    Double distKm = null;
                    if (hasUserLocation && act.getLatitude() != null && act.getLongitude() != null) {
                        distKm = BigDecimal.valueOf(
                                        GpsRunService.haversineKm(userLat, userLng, act.getLatitude(), act.getLongitude()))
                                .setScale(1, RoundingMode.HALF_UP)
                                .doubleValue();
                    }
                    return CommunityActivityResponse.from(
                            act,
                            countsByActivity.getOrDefault(act.getId(), 0L),
                            distKm
                    );
                })
                .toList();

        if (hasUserLocation) {
            return items.stream()
                    .sorted(Comparator.comparing(
                            CommunityActivityResponse::distanceFromUserKm,
                            Comparator.nullsLast(Comparator.naturalOrder())))
                    .toList();
        }
        return items;
    }

    @Transactional(readOnly = true)
    public CommunityActivityResponse getActivity(Long id) {
        CommunityActivity act = findActivityOrThrow(id);
        long count = registrationRepository.countByActivityIdAndStatusIn(act.getId(), ACTIVE_SLOT_STATUSES);
        return CommunityActivityResponse.from(act, count, null);
    }

    @Transactional
    public VolunteerRegistrationResponse registerForActivity(Long activityId, String userEmail) {
        User participant = authService.getByEmailOrThrow(userEmail);
        CommunityActivity activity = findActivityOrThrow(activityId);

        if (activity.getStatus() == ActivityStatus.COMPLETED || activity.getStatus() == ActivityStatus.CANCELLED) {
            throw new BadRequestException("Registration is closed because this activity is " + activity.getStatus() + ".");
        }

        Optional<VolunteerRegistration> existingOpt =
                registrationRepository.findByActivityIdAndParticipantId(activity.getId(), participant.getId());

        if (existingOpt.isPresent()) {
            VolunteerRegistration existing = existingOpt.get();
            if (existing.getStatus() == VolunteerRegistrationStatus.REGISTERED
                    || existing.getStatus() == VolunteerRegistrationStatus.ATTENDED) {
                throw new ConflictException("You are already registered for this community activity.");
            }
            long activeCount = registrationRepository.countByActivityIdAndStatusIn(activity.getId(), ACTIVE_SLOT_STATUSES);
            if (activeCount >= activity.getMaxCapacity()) {
                throw new ConflictException("All volunteer slots for this activity are currently full.");
            }
            existing.setStatus(VolunteerRegistrationStatus.REGISTERED);
            existing.setCancelledAt(null);
            existing.setRegisteredAt(LocalDateTime.now());
            return VolunteerRegistrationResponse.from(registrationRepository.save(existing));
        }

        long activeCount = registrationRepository.countByActivityIdAndStatusIn(activity.getId(), ACTIVE_SLOT_STATUSES);
        if (activeCount >= activity.getMaxCapacity()) {
            throw new ConflictException("All volunteer slots for this activity are currently full.");
        }

        // Registrations never pre-award trees planted or cleanup impact; only Admin verification updates impact.
        VolunteerRegistration reg = new VolunteerRegistration();
        reg.setActivity(activity);
        reg.setParticipant(participant);
        reg.setStatus(VolunteerRegistrationStatus.REGISTERED);
        reg.setVerifiedTreesPlanted(0);
        reg.setVerifiedCleanupCompleted(false);

        return VolunteerRegistrationResponse.from(registrationRepository.save(reg));
    }

    @Transactional
    public VolunteerRegistrationResponse cancelRegistration(Long activityId, String userEmail) {
        User participant = authService.getByEmailOrThrow(userEmail);
        CommunityActivity activity = findActivityOrThrow(activityId);

        if (activity.getStatus() == ActivityStatus.COMPLETED) {
            throw new BadRequestException("Cannot cancel registration after an activity has been completed.");
        }

        VolunteerRegistration reg = registrationRepository
                .findByActivityIdAndParticipantId(activity.getId(), participant.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Volunteer registration not found for this activity."));

        if (reg.getStatus() == VolunteerRegistrationStatus.ATTENDED) {
            throw new BadRequestException("Verified attendance cannot be cancelled.");
        }
        if (reg.getStatus() == VolunteerRegistrationStatus.CANCELLED) {
            throw new BadRequestException("Registration is already cancelled.");
        }

        reg.setStatus(VolunteerRegistrationStatus.CANCELLED);
        reg.setCancelledAt(LocalDateTime.now());
        return VolunteerRegistrationResponse.from(registrationRepository.save(reg));
    }

    @Transactional(readOnly = true)
    public ParticipantCommunitySummaryResponse getParticipantCommunitySummary(String userEmail) {
        User participant = authService.getByEmailOrThrow(userEmail);
        List<VolunteerRegistration> regs = registrationRepository.findByParticipantIdOrderByRegisteredAtDesc(participant.getId());

        long activeJoined = regs.stream()
                .filter(r -> r.getStatus() != VolunteerRegistrationStatus.CANCELLED)
                .count();
        long upcoming = regs.stream()
                .filter(r -> r.getStatus() == VolunteerRegistrationStatus.REGISTERED
                        && (r.getActivity().getStatus() == ActivityStatus.OPEN
                        || r.getActivity().getStatus() == ActivityStatus.UPCOMING))
                .count();
        long completed = regs.stream()
                .filter(r -> r.getStatus() == VolunteerRegistrationStatus.ATTENDED
                        || (r.getStatus() == VolunteerRegistrationStatus.REGISTERED
                        && r.getActivity().getStatus() == ActivityStatus.COMPLETED))
                .count();
        long verifiedTrees = regs.stream()
                .mapToLong(r -> r.getVerifiedTreesPlanted() != null ? r.getVerifiedTreesPlanted() : 0)
                .sum();
        long verifiedCleanups = regs.stream()
                .filter(VolunteerRegistration::isVerifiedCleanupCompleted)
                .count();

        return new ParticipantCommunitySummaryResponse(
                activeJoined,
                upcoming,
                completed,
                verifiedTrees,
                verifiedCleanups,
                regs.stream().map(VolunteerRegistrationResponse::from).toList()
        );
    }

    @Transactional
    public CommunityActivityResponse createActivity(SaveCommunityActivityRequest request) {
        ActivityCategory category = findCategoryOrThrow(request.categoryId());
        CommunityActivity activity = new CommunityActivity();
        applyActivityFields(activity, category, request);
        if (activity.getImagePath() == null) {
            activity.setImagePath(defaultImageForCategory(category.getCode()));
        }
        CommunityActivity saved = activityRepository.save(activity);
        return CommunityActivityResponse.from(saved, 0L, null);
    }

    @Transactional
    public CommunityActivityResponse updateActivity(Long id, SaveCommunityActivityRequest request) {
        CommunityActivity activity = findActivityOrThrow(id);
        ActivityCategory category = findCategoryOrThrow(request.categoryId());
        applyActivityFields(activity, category, request);
        CommunityActivity saved = activityRepository.save(activity);
        long count = registrationRepository.countByActivityIdAndStatusIn(saved.getId(), ACTIVE_SLOT_STATUSES);
        return CommunityActivityResponse.from(saved, count, null);
    }

    @Transactional
    public CommunityActivityResponse uploadActivityImage(Long id, MultipartFile file) {
        CommunityActivity activity = findActivityOrThrow(id);
        String filename = storageService.storeActivityImage(file);
        activity.setImagePath(filename);
        CommunityActivity saved = activityRepository.save(activity);
        long count = registrationRepository.countByActivityIdAndStatusIn(saved.getId(), ACTIVE_SLOT_STATUSES);
        return CommunityActivityResponse.from(saved, count, null);
    }

    @Transactional
    public CommunityActivityResponse updateActivityStatus(Long id, ActivityStatus status) {
        CommunityActivity activity = findActivityOrThrow(id);
        activity.setStatus(status);
        CommunityActivity saved = activityRepository.save(activity);
        long count = registrationRepository.countByActivityIdAndStatusIn(saved.getId(), ACTIVE_SLOT_STATUSES);
        return CommunityActivityResponse.from(saved, count, null);
    }

    @Transactional
    public void deleteActivity(Long id) {
        CommunityActivity activity = findActivityOrThrow(id);
        impactRecordRepository.deleteByActivityId(activity.getId());
        registrationRepository.deleteByActivityId(activity.getId());
        activityRepository.delete(activity);
    }

    @Transactional(readOnly = true)
    public List<VolunteerRegistrationResponse> listActivityVolunteers(Long activityId) {
        findActivityOrThrow(activityId);
        return registrationRepository.findByActivityIdOrderByRegisteredAtDesc(activityId)
                .stream()
                .map(VolunteerRegistrationResponse::from)
                .toList();
    }

    @Transactional
    public CommunityActivityResponse recordActivityImpact(
            Long activityId,
            String adminEmail,
            RecordActivityImpactRequest request
    ) {
        User admin = authService.getByEmailOrThrow(adminEmail);
        CommunityActivity activity = findActivityOrThrow(activityId);

        int trees = request.treesPlanted() != null ? request.treesPlanted() : 0;
        BigDecimal wasteKg = request.wasteCollectedKg() != null ? request.wasteCollectedKg() : BigDecimal.ZERO;
        BigDecimal hours = request.volunteerHours() != null ? request.volunteerHours() : BigDecimal.ZERO;

        activity.setTotalTreesPlanted(activity.getTotalTreesPlanted() + trees);
        activity.setTotalWasteCollectedKg(activity.getTotalWasteCollectedKg().add(wasteKg));
        if (request.notes() != null && !request.notes().isBlank()) {
            activity.setCleanupSummary(request.notes().trim());
        }
        if (Boolean.TRUE.equals(request.markCompleted())) {
            activity.setStatus(ActivityStatus.COMPLETED);
        }

        ImpactRecord record = new ImpactRecord();
        record.setActivity(activity);
        record.setTreesPlanted(trees);
        record.setWasteCollectedKg(wasteKg);
        record.setVolunteerHours(hours);
        record.setNotes(request.notes() != null && !request.notes().isBlank() ? request.notes().trim() : null);
        record.setRecordedBy(admin);
        impactRecordRepository.save(record);

        CommunityActivity saved = activityRepository.save(activity);
        long count = registrationRepository.countByActivityIdAndStatusIn(saved.getId(), ACTIVE_SLOT_STATUSES);
        return CommunityActivityResponse.from(saved, count, null);
    }

    @Transactional
    public VolunteerRegistrationResponse verifyVolunteerParticipation(
            Long registrationId,
            String adminEmail,
            VerifyVolunteerRequest request
    ) {
        User admin = authService.getByEmailOrThrow(adminEmail);
        VolunteerRegistration reg = registrationRepository.findById(registrationId)
                .orElseThrow(() -> new ResourceNotFoundException("Volunteer registration not found: " + registrationId));

        if (reg.getStatus() == VolunteerRegistrationStatus.CANCELLED) {
            throw new BadRequestException("Cannot verify impact on a cancelled registration.");
        }

        reg.setStatus(Boolean.TRUE.equals(request.attended())
                ? VolunteerRegistrationStatus.ATTENDED
                : VolunteerRegistrationStatus.REGISTERED);
        reg.setVerifiedTreesPlanted(request.verifiedTreesPlanted() != null ? request.verifiedTreesPlanted() : 0);
        reg.setVerifiedCleanupCompleted(Boolean.TRUE.equals(request.verifiedCleanupCompleted()));
        reg.setImpactNotes(request.impactNotes() != null && !request.impactNotes().isBlank()
                ? request.impactNotes().trim() : null);
        reg.setVerifiedAt(LocalDateTime.now());
        reg.setVerifiedBy(admin);

        return VolunteerRegistrationResponse.from(registrationRepository.save(reg));
    }

    private void applyActivityFields(
            CommunityActivity activity,
            ActivityCategory category,
            SaveCommunityActivityRequest request
    ) {
        activity.setCategory(category);
        activity.setTitle(request.title().trim());
        activity.setDescription(request.description().trim());
        activity.setActivityDate(request.activityDate());
        activity.setStartTime(request.startTime().trim());
        activity.setLocation(request.location().trim());
        activity.setWaterBodyName(blankToNull(request.waterBodyName()));
        activity.setMeetingPoint(blankToNull(request.meetingPoint()));
        activity.setSafetyInstructions(blankToNull(request.safetyInstructions()));
        activity.setOrganizerName(request.organizerName().trim());
        activity.setOrganizerContact(request.organizerContact().trim());
        activity.setMaxCapacity(request.maxCapacity());
        activity.setLatitude(request.latitude());
        activity.setLongitude(request.longitude());
        activity.setFeatured(Boolean.TRUE.equals(request.featured()));
        activity.setStatus(request.status() != null
                ? request.status()
                : (request.activityDate().isAfter(LocalDate.now()) ? ActivityStatus.UPCOMING : ActivityStatus.OPEN));
    }

    private Map<Long, Long> groupedCounts() {
        Map<Long, Long> map = new HashMap<>();
        for (Object[] row : registrationRepository.countActiveGroupedByActivity(ACTIVE_SLOT_STATUSES)) {
            map.put((Long) row[0], ((Number) row[1]).longValue());
        }
        return map;
    }

    private ActivityCategory findCategoryOrThrow(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Activity category not found with ID: " + categoryId));
    }

    private CommunityActivity findActivityOrThrow(Long id) {
        return activityRepository.findWithCategoryById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Community activity not found with ID: " + id));
    }

    private static String blankToNull(String value) {
        return value != null && !value.isBlank() ? value.trim() : null;
    }

    private static String defaultImageForCategory(String code) {
        if ("RIVER_CLEANING".equals(code) || "LAKE_CLEANING".equals(code)) {
            return "assets/images/event-coastal.jpg";
        }
        return "assets/images/event-trail.jpg";
    }
}
