package com.virtualrun.platform.buddy;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GroupRunRepository extends JpaRepository<GroupRun, Long> {

    @EntityGraph(attributePaths = {"creator"})
    List<GroupRun> findAllByOrderByRunDateAscCreatedAtDesc();
}
