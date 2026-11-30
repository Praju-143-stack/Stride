package com.virtualrun.platform.leaderboard;

import com.virtualrun.platform.leaderboard.dto.LeaderboardEntryResponse;
import com.virtualrun.platform.submission.RunSubmission;
import com.virtualrun.platform.submission.RunSubmissionRepository;
import com.virtualrun.platform.submission.VerificationStatus;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Generates official rankings exclusively from administrator-approved run submissions,
 * deduplicating by participant, event, and distance category so duplicate submissions
 * cannot inflate standings.
 */
@Service
public class LeaderboardService {

    private final RunSubmissionRepository submissionRepository;

    public LeaderboardService(RunSubmissionRepository submissionRepository) {
        this.submissionRepository = submissionRepository;
    }

    @Transactional(readOnly = true)
    public List<LeaderboardEntryResponse> getVerifiedLeaderboard(Long eventId, String category) {
        String normalizedCategory = (category != null && !category.isBlank()) ? category.trim() : null;
        List<RunSubmission> approved = submissionRepository.findApprovedForLeaderboard(eventId, normalizedCategory);

        List<LeaderboardEntryResponse> entries = new ArrayList<>();
        Set<String> seenParticipantEventCategory = new HashSet<>();

        for (RunSubmission submission : approved) {
            if (submission.getVerificationStatus() != VerificationStatus.APPROVED) {
                continue;
            }
            String dedupeKey = submission.getParticipant().getId()
                    + ":" + submission.getEvent().getId()
                    + ":" + submission.getCategory();
            if (!seenParticipantEventCategory.add(dedupeKey)) {
                continue;
            }
            entries.add(LeaderboardEntryResponse.from(entries.size() + 1, submission));
        }
        return entries;
    }
}
