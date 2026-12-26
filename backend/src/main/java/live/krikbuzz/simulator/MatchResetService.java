package live.krikbuzz.simulator;

import live.krikbuzz.dto.response.MatchDtos;
import live.krikbuzz.entity.Innings;
import live.krikbuzz.entity.Match;
import live.krikbuzz.entity.Player;
import live.krikbuzz.exception.ApiException;
import live.krikbuzz.repository.DeliveryRepository;
import live.krikbuzz.repository.InningsRepository;
import live.krikbuzz.repository.MatchRepository;
import live.krikbuzz.repository.PlayerRepository;
import live.krikbuzz.repository.PredictionRepository;
import live.krikbuzz.repository.PredictionResultRepository;
import live.krikbuzz.service.MatchService;
import live.krikbuzz.websocket.MatchEventBroadcaster;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
public class MatchResetService {

    private static final Logger log = LoggerFactory.getLogger(MatchResetService.class);

    private final MatchRepository matchRepository;
    private final InningsRepository inningsRepository;
    private final DeliveryRepository deliveryRepository;
    private final PlayerRepository playerRepository;
    private final PredictionRepository predictionRepository;
    private final PredictionResultRepository predictionResultRepository;
    private final MatchService matchService;
    private final MatchEventBroadcaster broadcaster;
    private final Object resetLock = new Object();

    public MatchResetService(
            MatchRepository matchRepository,
            InningsRepository inningsRepository,
            DeliveryRepository deliveryRepository,
            PlayerRepository playerRepository,
            PredictionRepository predictionRepository,
            PredictionResultRepository predictionResultRepository,
            MatchService matchService,
            MatchEventBroadcaster broadcaster
    ) {
        this.matchRepository = matchRepository;
        this.inningsRepository = inningsRepository;
        this.deliveryRepository = deliveryRepository;
        this.playerRepository = playerRepository;
        this.predictionRepository = predictionRepository;
        this.predictionResultRepository = predictionResultRepository;
        this.matchService = matchService;
        this.broadcaster = broadcaster;
    }

    @Transactional
    public boolean ensureDemoLiveIfCompleted() {
        synchronized (resetLock) {
            Match demo = matchRepository.findById("demo").orElse(null);
            if (demo != null && "COMPLETED".equals(demo.getStatus())) {
                log.info("Auto-restarting completed 'demo' match atomically (preserving lastSeqNo={})", demo.getLastSeqNo());
                resetMatchInternal(demo);
                return true;
            }
            return false;
        }
    }

    @Transactional
    public void resetMatch(String matchId) {
        synchronized (resetLock) {
            Match match = matchRepository.findById(matchId)
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "MATCH_NOT_FOUND", "Match not found: " + matchId));
            resetMatchInternal(match);
        }
    }

    private void resetMatchInternal(Match match) {
        String matchId = match.getId();
        predictionResultRepository.deleteByMatchId(matchId);
        predictionResultRepository.flush();
        predictionRepository.deleteByMatchId(matchId);
        predictionRepository.flush();
        deliveryRepository.deleteByMatchId(matchId);
        deliveryRepository.flush();

        List<Innings> existing = inningsRepository.findByMatchIdOrderByInningsNumberAsc(matchId);
        inningsRepository.deleteAll(existing);
        inningsRepository.flush();

        List<Player> team1Squad = playerRepository.findByTeamIdOrderByBattingOrderAsc(match.getTeam1().getId());
        List<Player> team2Squad = playerRepository.findByTeamIdOrderByBattingOrderAsc(match.getTeam2().getId());

        Innings first = new Innings();
        first.setMatch(match);
        first.setInningsNumber(1);
        first.setBattingTeam(match.getTeam1());
        first.setBowlingTeam(match.getTeam2());
        first.setStriker(team1Squad.get(0));
        first.setNonStriker(team1Squad.get(1));
        first.setCurrentBowler(pickOpeningBowler(team2Squad));
        inningsRepository.save(first);

        match.setStatus("LIVE");
        match.setCurrentInnings(1);
        match.setTargetRuns(null);
        match.setWinnerTeam(null);
        match.setResultSummary(null);
        match.setSimulatorRunning(true);
        match.setUpdatedAt(Instant.now());
        matchRepository.save(match);
        matchRepository.flush();

        MatchDtos.ScoreboardDto scoreboard = matchService.getScoreboard(matchId);
        broadcaster.broadcast(matchId, Map.of(
                "type", "MATCH_RESET",
                "matchId", matchId,
                "scoreboard", scoreboard
        ));
    }

    private Player pickOpeningBowler(List<Player> squad) {
        return squad.stream()
                .filter(p -> "BOWLER".equals(p.getRole()) || "ALL_ROUNDER".equals(p.getRole()))
                .reduce((first, second) -> second)
                .orElse(squad.get(squad.size() - 1));
    }
}
