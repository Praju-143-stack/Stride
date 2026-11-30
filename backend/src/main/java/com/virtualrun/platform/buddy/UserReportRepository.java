package com.virtualrun.platform.buddy;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserReportRepository extends JpaRepository<UserReport, Long> {

    @EntityGraph(attributePaths = {"reporter", "reportedUser", "reviewedBy"})
    List<UserReport> findAllByOrderByCreatedAtDesc();

    long countByReportedUserId(Long reportedUserId);
}
