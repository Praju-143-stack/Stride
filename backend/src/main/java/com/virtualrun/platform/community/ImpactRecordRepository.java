package com.virtualrun.platform.community;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ImpactRecordRepository extends JpaRepository<ImpactRecord, Long> {
    List<ImpactRecord> findByActivityIdOrderByRecordedAtDesc(Long activityId);

    long deleteByActivityId(Long activityId);
}
