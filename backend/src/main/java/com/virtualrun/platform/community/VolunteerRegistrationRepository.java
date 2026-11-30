package com.virtualrun.platform.community;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VolunteerRegistrationRepository extends JpaRepository<VolunteerRegistration, Long> {

    Optional<VolunteerRegistration> findByActivityIdAndParticipantId(Long activityId, Long participantId);

    long countByActivityIdAndStatusIn(Long activityId, Collection<VolunteerRegistrationStatus> statuses);

    @Query("""
            SELECT v.activity.id, COUNT(v)
            FROM VolunteerRegistration v
            WHERE v.status IN :statuses
            GROUP BY v.activity.id
            """)
    List<Object[]> countActiveGroupedByActivity(@Param("statuses") Collection<VolunteerRegistrationStatus> statuses);

    @EntityGraph(attributePaths = {"activity", "activity.category"})
    List<VolunteerRegistration> findByParticipantIdOrderByRegisteredAtDesc(Long participantId);

    @EntityGraph(attributePaths = {"participant"})
    List<VolunteerRegistration> findByActivityIdOrderByRegisteredAtDesc(Long activityId);

    long deleteByActivityId(Long activityId);
}
