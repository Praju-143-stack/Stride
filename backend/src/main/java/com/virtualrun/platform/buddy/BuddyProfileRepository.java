package com.virtualrun.platform.buddy;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BuddyProfileRepository extends JpaRepository<BuddyProfile, Long> {

    @EntityGraph(attributePaths = {"user"})
    Optional<BuddyProfile> findByUserId(Long userId);

    @EntityGraph(attributePaths = {"user"})
    List<BuddyProfile> findByVisibleTrueOrderByUpdatedAtDesc();

    @EntityGraph(attributePaths = {"user"})
    List<BuddyProfile> findAllByOrderByUpdatedAtDesc();
}
