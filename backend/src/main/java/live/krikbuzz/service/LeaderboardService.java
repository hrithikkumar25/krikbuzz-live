package live.krikbuzz.service;

import live.krikbuzz.entity.PredictionResult;
import live.krikbuzz.repository.PredictionResultRepository;
import live.krikbuzz.entity.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class LeaderboardService {

    private final PredictionResultRepository resultRepository;

    public LeaderboardService(PredictionResultRepository resultRepository) {
        this.resultRepository = resultRepository;
    }

    public record LeaderboardEntryDto(
            int rank,
            Long userId,
            String name,
            int totalPoints,
            int totalPredictions,
            int exactPredictions,
            int adjacentPredictions,
            double winPercentage,
            int currentStreak
    ) {}

    public record UserStatsDto(
            Long userId,
            int totalPoints,
            int totalPredictions,
            int exactPredictions,
            double winPercentage,
            int currentStreak,
            Integer rank
    ) {}

    @Transactional(readOnly = true)
    public List<LeaderboardEntryDto> getMatchLeaderboard(String matchId) {
        return aggregate(resultRepository.findByMatchId(matchId));
    }

    @Transactional(readOnly = true)
    public List<LeaderboardEntryDto> getGlobalLeaderboard() {
        return aggregate(resultRepository.findAll());
    }

    @Transactional(readOnly = true)
    public UserStatsDto getUserStats(Long userId) {
        List<LeaderboardEntryDto> global = getGlobalLeaderboard();
        for (LeaderboardEntryDto entry : global) {
            if (entry.userId().equals(userId)) {
                return new UserStatsDto(
                        userId,
                        entry.totalPoints(),
                        entry.totalPredictions(),
                        entry.exactPredictions(),
                        entry.winPercentage(),
                        entry.currentStreak(),
                        entry.rank()
                );
            }
        }
        return new UserStatsDto(userId, 0, 0, 0, 0.0, 0, null);
    }

    private List<LeaderboardEntryDto> aggregate(List<PredictionResult> results) {
        Map<Long, List<PredictionResult>> byUser = new HashMap<>();
        for (PredictionResult r : results) {
            byUser.computeIfAbsent(r.getUser().getId(), k -> new ArrayList<>()).add(r);
        }

        List<LeaderboardEntryDto> unsorted = new ArrayList<>();
        for (Map.Entry<Long, List<PredictionResult>> entry : byUser.entrySet()) {
            List<PredictionResult> list = entry.getValue();
            list.sort(Comparator.comparing(PredictionResult::getSettledAt));
            User u = list.get(0).getUser();

            int points = 0;
            int exact = 0;
            int adjacent = 0;
            int streak = 0;
            for (PredictionResult r : list) {
                points += r.getPointsAwarded();
                if ("EXACT".equals(r.getOutcome())) {
                    exact++;
                    streak++;
                } else if ("ADJACENT".equals(r.getOutcome())) {
                    adjacent++;
                    streak++;
                } else {
                    streak = 0;
                }
            }
            int total = list.size();
            double winPct = total > 0 ? Math.round(((exact + adjacent) * 10000.0) / total) / 100.0 : 0.0;
            unsorted.add(new LeaderboardEntryDto(0, u.getId(), u.getName(), points, total, exact, adjacent, winPct, streak));
        }

        unsorted.sort(Comparator.comparingInt(LeaderboardEntryDto::totalPoints).reversed()
                .thenComparing(Comparator.comparingInt(LeaderboardEntryDto::exactPredictions).reversed())
                .thenComparing(LeaderboardEntryDto::name));

        List<LeaderboardEntryDto> ranked = new ArrayList<>();
        for (int i = 0; i < unsorted.size(); i++) {
            LeaderboardEntryDto e = unsorted.get(i);
            ranked.add(new LeaderboardEntryDto(
                    i + 1, e.userId(), e.name(), e.totalPoints(),
                    e.totalPredictions(), e.exactPredictions(), e.adjacentPredictions(),
                    e.winPercentage(), e.currentStreak()
            ));
        }
        return ranked;
    }
}
