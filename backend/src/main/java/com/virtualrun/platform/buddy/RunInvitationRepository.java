package com.virtualrun.platform.buddy;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RunInvitationRepository extends JpaRepository<RunInvitation, Long> {

    @EntityGraph(attributePaths = {"sender", "receiver", "groupRun"})
    List<RunInvitation> findByReceiverIdOrderByCreatedAtDesc(Long receiverId);

    @EntityGraph(attributePaths = {"sender", "receiver", "groupRun"})
    List<RunInvitation> findBySenderIdOrderByCreatedAtDesc(Long senderId);
}
