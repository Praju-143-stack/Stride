package com.virtualrun.platform.community;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ActivityCategoryRepository extends JpaRepository<ActivityCategory, Long> {
    List<ActivityCategory> findAllByOrderByDisplayOrderAsc();

    Optional<ActivityCategory> findByCode(String code);
}
