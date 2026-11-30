package com.virtualrun.platform.submission;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RunSubmissionRepository extends JpaRepository<RunSubmission, Long> {

    boolean existsByParticipantIdAndEventIdAndCategoryAndVerificationStatusIn(
            Long participantId,
            Long eventId,
            String category,
            Collection<VerificationStatus> statuses
    );

    @EntityGraph(attributePaths = {"event", "participant"})
    List<RunSubmission> findByParticipantIdOrderBySubmittedAtDesc(Long participantId);

    @EntityGraph(attributePaths = {"event", "participant"})
    List<RunSubmission> findAllByOrderBySubmittedAtDesc();

    @EntityGraph(attributePaths = {"event", "participant"})
    List<RunSubmission> findByVerificationStatusOrderBySubmittedAtDesc(VerificationStatus status);

    /**
     * Fetches ONLY administrator-verified (APPROVED) submissions for the leaderboard,
     * sorted by fastest duration, then highest distance, then earliest submission.
     */
    @EntityGraph(attributePaths = {"event", "participant"})
    @Query("""
            SELECT s FROM RunSubmission s
            WHERE s.verificationStatus = com.virtualrun.platform.submission.VerificationStatus.APPROVED
              AND (:eventId IS NULL OR s.event.id = :eventId)
              AND (:category IS NULL OR s.category = :category)
            ORDER BY s.durationSeconds ASC, s.distance DESC, s.submittedAt ASC
            """)
    List<RunSubmission> findApprovedForLeaderboard(
            @Param("eventId") Long eventId,
            @Param("category") String category
    );

    @Query("""
            SELECT s.participant.id, COUNT(s), COALESCE(SUM(s.distance), 0)
            FROM RunSubmission s
            WHERE s.verificationStatus = com.virtualrun.platform.submission.VerificationStatus.APPROVED
            GROUP BY s.participant.id
            """)
    List<Object[]> summarizeApprovedGroupedByParticipant();

    long countByVerificationStatus(VerificationStatus status);

    long deleteByEventId(Long eventId);
}
