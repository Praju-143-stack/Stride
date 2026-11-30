package com.virtualrun.platform.certificate;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CertificateRepository extends JpaRepository<Certificate, Long> {

    Optional<Certificate> findBySubmissionId(Long submissionId);

    @EntityGraph(attributePaths = {"event", "participant", "submission"})
    Optional<Certificate> findByCertificateNumber(String certificateNumber);

    @EntityGraph(attributePaths = {"event", "submission"})
    List<Certificate> findByParticipantIdOrderByIssueDateDesc(Long participantId);

    @EntityGraph(attributePaths = {"event", "participant", "submission"})
    List<Certificate> findAllByOrderByIssueDateDescIdDesc();

    @Query("SELECT c.participant.id, COUNT(c) FROM Certificate c GROUP BY c.participant.id")
    List<Object[]> countGroupedByParticipantId();

    long deleteByEventId(Long eventId);
}
