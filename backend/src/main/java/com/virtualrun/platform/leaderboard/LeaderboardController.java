package com.virtualrun.platform.leaderboard;

import com.virtualrun.platform.leaderboard.dto.LeaderboardEntryResponse;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/leaderboard")
public class LeaderboardController {

    private final LeaderboardService leaderboardService;

    public LeaderboardController(LeaderboardService leaderboardService) {
        this.leaderboardService = leaderboardService;
    }

    @GetMapping
    public ResponseEntity<List<LeaderboardEntryResponse>> getLeaderboard(
            @RequestParam(value = "eventId", required = false) Long eventId,
            @RequestParam(value = "category", required = false) String category
    ) {
        return ResponseEntity.ok(leaderboardService.getVerifiedLeaderboard(eventId, category));
    }
}
