package com.virtualrun.platform.registration;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface EventRegistrationRepository extends JpaRepository<EventRegistration, Long> {

    boolean existsByParticipantIdAndEventId(Long participantId, Long eventId);

    Optional<EventRegistration> findByParticipantIdAndEventId(Long participantId, Long eventId);

    @EntityGraph(attributePaths = {"event"})
    List<EventRegistration> findByParticipantIdOrderByRegistrationDateDesc(Long participantId);

    @EntityGraph(attributePaths = {"participant", "event"})
    List<EventRegistration> findAllByOrderByRegistrationDateDesc();

    @EntityGraph(attributePaths = {"participant", "event"})
    List<EventRegistration> findByEventIdOrderByRegistrationDateDesc(Long eventId);

    long countByEventId(Long eventId);

    long deleteByEventId(Long eventId);

    @Query("SELECT r.event.id, COUNT(r) FROM EventRegistration r GROUP BY r.event.id")
    List<Object[]> countGroupedByEventId();

    @Query("SELECT r.participant.id, COUNT(r) FROM EventRegistration r GROUP BY r.participant.id")
    List<Object[]> countGroupedByParticipantId();
}
