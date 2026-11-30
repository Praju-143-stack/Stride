package com.virtualrun.platform.safety;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmergencyIncidentRepository extends JpaRepository<EmergencyIncident, Long> {

    @EntityGraph(attributePaths = {"gpsRun"})
    List<EmergencyIncident> findByParticipantIdOrderByRequestedAtDesc(Long participantId);

    @EntityGraph(attributePaths = {"participant", "gpsRun"})
    List<EmergencyIncident> findAllByOrderByRequestedAtDesc();

    @EntityGraph(attributePaths = {"participant", "gpsRun"})
    Optional<EmergencyIncident> findByShareTokenAndLocationSharingActiveTrue(String shareToken);
}
