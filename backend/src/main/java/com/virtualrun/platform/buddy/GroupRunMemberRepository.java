package com.virtualrun.platform.buddy;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GroupRunMemberRepository extends JpaRepository<GroupRunMember, Long> {

    @EntityGraph(attributePaths = {"user"})
    List<GroupRunMember> findByGroupRunIdOrderByJoinedAtAsc(Long groupRunId);

    @EntityGraph(attributePaths = {"groupRun", "groupRun.creator"})
    List<GroupRunMember> findByUserId(Long userId);

    Optional<GroupRunMember> findByGroupRunIdAndUserId(Long groupRunId, Long userId);

    long countByGroupRunId(Long groupRunId);
}
