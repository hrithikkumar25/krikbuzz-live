package live.krikbuzz.controller;

import live.krikbuzz.service.LeaderboardService;

import live.krikbuzz.entity.User;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class LeaderboardController {

    private final LeaderboardService leaderboardService;

    public LeaderboardController(LeaderboardService leaderboardService) {
        this.leaderboardService = leaderboardService;
    }

    @GetMapping("/matches/{id}/leaderboard")
    public List<LeaderboardService.LeaderboardEntryDto> matchLeaderboard(@PathVariable String id) {
        return leaderboardService.getMatchLeaderboard(id);
    }

    @GetMapping("/leaderboard")
    public List<LeaderboardService.LeaderboardEntryDto> globalLeaderboard() {
        return leaderboardService.getGlobalLeaderboard();
    }

    @GetMapping("/users/me/stats")
    public LeaderboardService.UserStatsDto myStats(@AuthenticationPrincipal User user) {
        return leaderboardService.getUserStats(user.getId());
    }
}
