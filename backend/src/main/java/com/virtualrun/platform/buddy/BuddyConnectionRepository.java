package com.virtualrun.platform.buddy;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BuddyConnectionRepository extends JpaRepository<BuddyConnection, Long> {

    @EntityGraph(attributePaths = {"userA", "userB"})
    @Query("SELECT c FROM BuddyConnection c WHERE c.userA.id = :userId OR c.userB.id = :userId ORDER BY c.createdAt DESC")
    List<BuddyConnection> findAllForUser(@Param("userId") Long userId);

    @Query("SELECT c FROM BuddyConnection c WHERE c.userA.id = :userAId AND c.userB.id = :userBId")
    Optional<BuddyConnection> findPair(@Param("userAId") Long userAId, @Param("userBId") Long userBId);
}
