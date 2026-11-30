package com.virtualrun.platform.buddy;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserBlockRepository extends JpaRepository<UserBlock, Long> {

    @EntityGraph(attributePaths = {"blocked"})
    List<UserBlock> findByBlockerIdOrderByCreatedAtDesc(Long blockerId);

    Optional<UserBlock> findByBlockerIdAndBlockedId(Long blockerId, Long blockedId);

    @Query("""
            SELECT COUNT(b) > 0 FROM UserBlock b
            WHERE (b.blocker.id = :u1 AND b.blocked.id = :u2)
               OR (b.blocker.id = :u2 AND b.blocked.id = :u1)
            """)
    boolean existsBlockBetween(@Param("u1") Long u1, @Param("u2") Long u2);

    @Query("SELECT b FROM UserBlock b WHERE b.blocker.id = :userId OR b.blocked.id = :userId")
    List<UserBlock> findAllInvolving(@Param("userId") Long userId);
}
