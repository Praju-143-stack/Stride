package com.virtualrun.platform.safety;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmergencyContactRepository extends JpaRepository<EmergencyContact, Long> {

    List<EmergencyContact> findByParticipantIdOrderByPrimaryDescCreatedAtAsc(Long participantId);
}
