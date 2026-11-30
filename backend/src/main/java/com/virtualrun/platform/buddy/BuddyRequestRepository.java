package com.virtualrun.platform.buddy;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BuddyRequestRepository extends JpaRepository<BuddyRequest, Long> {

    @EntityGraph(attributePaths = {"sender", "receiver"})
    List<BuddyRequest> findByReceiverIdOrderByCreatedAtDesc(Long receiverId);

    @EntityGraph(attributePaths = {"sender", "receiver"})
    List<BuddyRequest> findBySenderIdOrderByCreatedAtDesc(Long senderId);

    @Query("""
            SELECT r FROM BuddyRequest r
            WHERE ((r.sender.id = :u1 AND r.receiver.id = :u2) OR (r.sender.id = :u2 AND r.receiver.id = :u1))
              AND r.status = 'PENDING'
            """)
    Optional<BuddyRequest> findPendingBetween(@Param("u1") Long u1, @Param("u2") Long u2);

    @Query("""
            SELECT r FROM BuddyRequest r
            WHERE ((r.sender.id = :u1 AND r.receiver.id = :u2) OR (r.sender.id = :u2 AND r.receiver.id = :u1))
              AND r.status = 'PENDING'
            """)
    List<BuddyRequest> findAllPendingBetween(@Param("u1") Long u1, @Param("u2") Long u2);
}
