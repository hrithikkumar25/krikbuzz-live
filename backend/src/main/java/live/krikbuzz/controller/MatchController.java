package live.krikbuzz.controller;

import live.krikbuzz.dto.response.MatchDtos;
import live.krikbuzz.service.MatchService;

import live.krikbuzz.dto.response.DeliveryDto;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/matches")
public class MatchController {

    private final MatchService matchService;

    public MatchController(MatchService matchService) {
        this.matchService = matchService;
    }

    @GetMapping
    public List<MatchDtos.MatchSummaryDto> listMatches() {
        return matchService.listMatches();
    }

    @GetMapping("/{id}")
    public MatchDtos.MatchSummaryDto getMatch(@PathVariable String id) {
        return matchService.getMatchSummary(id);
    }

    @GetMapping("/{id}/scoreboard")
    public MatchDtos.ScoreboardDto getScoreboard(@PathVariable String id) {
        return matchService.getScoreboard(id);
    }

    @GetMapping("/{id}/balls")
    public Map<String, List<DeliveryDto>> getBalls(
            @PathVariable String id,
            @RequestParam(defaultValue = "0") long since
    ) {
        return Map.of("balls", matchService.getBallsSince(id, since));
    }

    @GetMapping("/{id}/scorecard")
    public MatchDtos.ScorecardDto getScorecard(@PathVariable String id) {
        return matchService.getScorecard(id);
    }

    @GetMapping("/{id}/stats")
    public MatchDtos.MatchStatsDto getStats(@PathVariable String id) {
        return matchService.getStats(id);
    }

    @GetMapping("/{id}/timeline")
    public List<MatchDtos.TimelineBallDto> getTimeline(@PathVariable String id) {
        return matchService.getTimeline(id);
    }

    @GetMapping("/{id}/moments")
    public List<MatchDtos.ExcitingMomentDto> getMoments(@PathVariable String id) {
        return matchService.getExcitingMoments(id);
    }
}
