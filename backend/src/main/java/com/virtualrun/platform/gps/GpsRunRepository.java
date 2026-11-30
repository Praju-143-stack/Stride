package com.virtualrun.platform.gps;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GpsRunRepository extends JpaRepository<GpsRun, Long> {

    @EntityGraph(attributePaths = {"event", "submission"})
    List<GpsRun> findByParticipantIdOrderByCreatedAtDesc(Long participantId);

    @EntityGraph(attributePaths = {"participant", "event", "submission"})
    List<GpsRun> findAllByOrderByCreatedAtDesc();
}
