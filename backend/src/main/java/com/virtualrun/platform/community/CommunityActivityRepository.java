package com.virtualrun.platform.community;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommunityActivityRepository extends JpaRepository<CommunityActivity, Long> {

    @EntityGraph(attributePaths = {"category"})
    List<CommunityActivity> findAllByOrderByActivityDateAsc();

    @EntityGraph(attributePaths = {"category"})
    Optional<CommunityActivity> findWithCategoryById(Long id);
}
