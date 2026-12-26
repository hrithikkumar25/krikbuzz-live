package live.krikbuzz.simulator;

import live.krikbuzz.dto.response.DeliveryDto;
import live.krikbuzz.entity.Delivery;
import live.krikbuzz.repository.DeliveryRepository;
import live.krikbuzz.util.CricketScoreCalculator;

import live.krikbuzz.exception.ApiException;
import live.krikbuzz.entity.Innings;
import live.krikbuzz.repository.InningsRepository;
import live.krikbuzz.entity.Match;
import live.krikbuzz.dto.response.MatchDtos;
import live.krikbuzz.repository.MatchRepository;
import live.krikbuzz.service.MatchService;
import live.krikbuzz.entity.Player;
import live.krikbuzz.repository.PlayerRepository;
import live.krikbuzz.repository.PredictionRepository;
import live.krikbuzz.repository.PredictionResultRepository;
import live.krikbuzz.websocket.MatchEventBroadcaster;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class CricketSimulatorService {

    private static final Logger log = LoggerFactory.getLogger(CricketSimulatorService.class);

    private final MatchRepository matchRepository;
    private final InningsRepository inningsRepository;
    private final DeliveryRepository deliveryRepository;
    private final PlayerRepository playerRepository;
    private final PredictionRepository predictionRepository;
    private final PredictionResultRepository predictionResultRepository;
    private final MatchService matchService;
    private final MatchEventBroadcaster broadcaster;
    private final ApplicationEventPublisher eventPublisher;
    private final boolean autoStart;
    private final boolean autoRestartDemo;
    private final AtomicBoolean tickRunning = new AtomicBoolean(false);
    private final Object resetLock = new Object();

    public CricketSimulatorService(
            MatchRepository matchRepository,
            InningsRepository inningsRepository,
            DeliveryRepository deliveryRepository,
            PlayerRepository playerRepository,
            PredictionRepository predictionRepository,
            PredictionResultRepository predictionResultRepository,
            MatchService matchService,
            MatchEventBroadcaster broadcaster,
            ApplicationEventPublisher eventPublisher,
            @Value("${krikbuzz.simulator.auto-start:true}") boolean autoStart,
            @Value("${krikbuzz.simulator.auto-restart-demo:true}") boolean autoRestartDemo
    ) {
        this.matchRepository = matchRepository;
        this.inningsRepository = inningsRepository;
        this.deliveryRepository = deliveryRepository;
        this.playerRepository = playerRepository;
        this.predictionRepository = predictionRepository;
        this.predictionResultRepository = predictionResultRepository;
        this.matchService = matchService;
        this.broadcaster = broadcaster;
        this.eventPublisher = eventPublisher;
        this.autoStart = autoStart;
        this.autoRestartDemo = autoRestartDemo;
    }

    @Scheduled(fixedDelayString = "${krikbuzz.simulator.interval-ms:3000}")
    public void scheduledTick() {
        if (!autoStart) {
            return;
        }
        if (!tickRunning.compareAndSet(false, true)) {
            return;
        }
        try {
            if (autoRestartDemo) {
                ensureDemoLiveIfCompleted();
            }
            List<Match> activeMatches = matchRepository.findBySimulatorRunningTrueAndStatus("LIVE");
            for (Match match : activeMatches) {
                try {
                    stepMatch(match.getId(), null);
                } catch (Exception e) {
                    log.error("Simulator tick failed for match {}: {}", match.getId(), e.getMessage(), e);
                }
            }
        } finally {
            tickRunning.set(false);
        }
    }

    @Transactional
    public void ensureDemoLiveIfCompleted() {
        synchronized (resetLock) {
            matchRepository.findById("demo").ifPresent(demo -> {
                if ("COMPLETED".equals(demo.getStatus())) {
                    log.info("Auto-restarting completed 'demo' match (preserving lastSeqNo={})", demo.getLastSeqNo());
                    resetMatch(demo);
                }
            });
        }
    }

    @Transactional
    public MatchDtos.MatchSummaryDto controlSimulator(String matchId, String action) {
        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "MATCH_NOT_FOUND", "Match not found"));

        String normalized = action == null ? "STEP" : action.trim().toUpperCase();
        switch (normalized) {
            case "START" -> {
                if ("COMPLETED".equals(match.getStatus())) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "MATCH_COMPLETED", "Cannot start a completed match; reset it first");
                }
                match.setSimulatorRunning(true);
                match.setUpdatedAt(Instant.now());
                matchRepository.save(match);
            }
            case "STOP", "PAUSE" -> {
                match.setSimulatorRunning(false);
                match.setUpdatedAt(Instant.now());
                matchRepository.save(match);
            }
            case "STEP" -> {
                if (!"COMPLETED".equals(match.getStatus())) {
                    stepMatch(matchId, null);
                }
            }
            case "RESET" -> resetMatch(match);
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_ACTION", "Unsupported simulator action: " + action);
        }
        return matchService.getMatchSummary(matchId);
    }

    @Transactional
    public DeliveryDto stepMatch(String matchId, CricketOutcome forcedOutcome) {
        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "MATCH_NOT_FOUND", "Match not found"));

        if (!"LIVE".equals(match.getStatus())) {
            return null;
        }

        Innings innings = inningsRepository.findByMatchIdAndInningsNumber(matchId, match.getCurrentInnings())
                .orElseThrow(() -> new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "INNINGS_MISSING", "Active innings missing"));

        if (innings.isCompleted()) {
            return null;
        }

        Player striker = innings.getStriker();
        Player nonStriker = innings.getNonStriker();
        Player bowler = innings.getCurrentBowler();
        if (striker == null || nonStriker == null || bowler == null) {
            return null;
        }

        CricketOutcome outcome = forcedOutcome != null ? forcedOutcome : generateRealisticOutcome();

        int legalBefore = innings.getLegalBalls();
        int overNumber = legalBefore / 6;
        int legalAfter = outcome.legalBall() ? legalBefore + 1 : legalBefore;
        int ballInOver = outcome.legalBall() ? ((legalAfter - 1) % 6) + 1 : (legalBefore % 6);

        int totalRunsThisBall = outcome.runsBatter() + outcome.runsExtras();
        int newScore = innings.getTotalRuns() + totalRunsThisBall;
        int newWickets = innings.getWickets() + (outcome.wicket() ? 1 : 0);
        String oversAtBall = CricketScoreCalculator.formatOvers(legalAfter);

        long nextSeq = Math.max(match.getLastSeqNo(), deliveryRepository.findMaxSeqNoByMatchId(matchId)) + 1;
        match.setLastSeqNo(nextSeq);

        Delivery delivery = new Delivery();
        delivery.setMatch(match);
        delivery.setInnings(innings);
        delivery.setInningsNumber(innings.getInningsNumber());
        delivery.setSeqNo(nextSeq);
        delivery.setOverNumber(overNumber);
        delivery.setBallInOver(ballInOver);
        delivery.setLegalBall(outcome.legalBall());
        delivery.setBatsman(striker);
        delivery.setNonStriker(nonStriker);
        delivery.setBowler(bowler);
        delivery.setRunsBatter(outcome.runsBatter());
        delivery.setRunsExtras(outcome.runsExtras());
        delivery.setTotalRuns(totalRunsThisBall);
        delivery.setExtraType(outcome.extraType());
        delivery.setWicket(outcome.wicket());
        delivery.setWicketType(outcome.wicketType());
        delivery.setDismissedPlayer(outcome.wicket() ? striker : null);
        delivery.setFour(outcome.runsBatter() == 4);
        delivery.setSix(outcome.runsBatter() == 6);
        delivery.setScoreAtBall(newScore);
        delivery.setWicketsAtBall(newWickets);
        delivery.setOversAtBall(oversAtBall);
        delivery.setCommentaryText(buildBaseCommentary(overNumber, ballInOver, striker, bowler, outcome));

        Delivery saved = deliveryRepository.save(delivery);

        // Update innings totals
        innings.setTotalRuns(newScore);
        innings.setWickets(newWickets);
        innings.setLegalBalls(legalAfter);
        innings.setExtras(innings.getExtras() + outcome.runsExtras());
        if ("WIDE".equals(outcome.extraType())) innings.setWides(innings.getWides() + outcome.runsExtras());
        if ("NO_BALL".equals(outcome.extraType())) innings.setNoBalls(innings.getNoBalls() + outcome.runsExtras());
        if ("BYE".equals(outcome.extraType())) innings.setByes(innings.getByes() + outcome.runsExtras());
        if ("LEG_BYE".equals(outcome.extraType())) innings.setLegByes(innings.getLegByes() + outcome.runsExtras());

        // Handle wicket & next batter
        if (outcome.wicket()) {
            Player nextBatter = findNextBatter(innings, striker, nonStriker);
            innings.setStriker(nextBatter);
        } else {
            // Rotate strike on odd batter runs or odd bye/leg-bye
            int rotationRuns = outcome.runsBatter() > 0
                    ? outcome.runsBatter()
                    : (("BYE".equals(outcome.extraType()) || "LEG_BYE".equals(outcome.extraType())) ? outcome.runsExtras() : 0);
            if (rotationRuns % 2 == 1) {
                Player tmp = innings.getStriker();
                innings.setStriker(innings.getNonStriker());
                innings.setNonStriker(tmp);
            }
        }

        boolean overCompleted = outcome.legalBall() && (legalAfter % 6 == 0);
        if (overCompleted) {
            // Rotate strike at end of over
            Player tmp = innings.getStriker();
            innings.setStriker(innings.getNonStriker());
            innings.setNonStriker(tmp);
            // Rotate bowler
            innings.setCurrentBowler(pickNextBowler(innings, bowler));
        }

        // Check innings / match completion
        boolean allOut = newWickets >= 10 || innings.getStriker() == null;
        boolean oversDone = legalAfter >= match.getOversLimit() * 6;
        boolean targetChased = innings.getInningsNumber() == 2 && match.getTargetRuns() != null && newScore >= match.getTargetRuns();

        if (allOut || oversDone || targetChased) {
            innings.setCompleted(true);
            handleInningsEnd(match, innings);
        }

        innings.setUpdatedAt(Instant.now());
        inningsRepository.save(innings);
        match.setUpdatedAt(Instant.now());
        matchRepository.save(match);

        DeliveryDto dto = DeliveryDto.from(saved, null);
        MatchDtos.ScoreboardDto scoreboard = matchService.getScoreboard(matchId);

        broadcaster.broadcast(matchId, Map.of(
                "type", "BALL",
                "matchId", matchId,
                "seqNo", dto.seqNo(),
                "replay", false,
                "delivery", dto,
                "scoreboard", scoreboard
        ));

        eventPublisher.publishEvent(new DeliveryRecordedEvent(
                matchId,
                saved.getId(),
                saved.getSeqNo(),
                innings.getInningsNumber(),
                overNumber,
                overCompleted
        ));

        return dto;
    }

    private void handleInningsEnd(Match match, Innings completedInnings) {
        if (completedInnings.getInningsNumber() == 1) {
            int target = completedInnings.getTotalRuns() + 1;
            match.setTargetRuns(target);
            match.setCurrentInnings(2);

            List<Player> team2Batters = playerRepository.findByTeamIdOrderByBattingOrderAsc(completedInnings.getBowlingTeam().getId());
            List<Player> team1Bowlers = playerRepository.findByTeamIdOrderByBattingOrderAsc(completedInnings.getBattingTeam().getId());

            Innings second = new Innings();
            second.setMatch(match);
            second.setInningsNumber(2);
            second.setBattingTeam(completedInnings.getBowlingTeam());
            second.setBowlingTeam(completedInnings.getBattingTeam());
            second.setStriker(team2Batters.get(0));
            second.setNonStriker(team2Batters.get(1));
            second.setCurrentBowler(pickOpeningBowler(team1Bowlers));
            inningsRepository.save(second);
        } else {
            match.setStatus("COMPLETED");
            match.setSimulatorRunning(false);
            int target = match.getTargetRuns() != null ? match.getTargetRuns() : 0;
            int chasingScore = completedInnings.getTotalRuns();
            if (chasingScore >= target) {
                int wicketsLeft = Math.max(1, 10 - completedInnings.getWickets());
                match.setWinnerTeam(completedInnings.getBattingTeam());
                match.setResultSummary(completedInnings.getBattingTeam().getName() + " won by " + wicketsLeft + " wickets");
            } else if (chasingScore == target - 1) {
                match.setResultSummary("Match Tied!");
            } else {
                int margin = (target - 1) - chasingScore;
                match.setWinnerTeam(completedInnings.getBowlingTeam());
                match.setResultSummary(completedInnings.getBowlingTeam().getName() + " won by " + margin + " runs");
            }
        }
    }

    private void resetMatch(Match match) {
        synchronized (resetLock) {
            predictionResultRepository.deleteByMatchId(match.getId());
            predictionResultRepository.flush();
            predictionRepository.deleteByMatchId(match.getId());
            predictionRepository.flush();
            deliveryRepository.deleteByMatchId(match.getId());
            deliveryRepository.flush();
            List<Innings> existing = inningsRepository.findByMatchIdOrderByInningsNumberAsc(match.getId());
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

            broadcaster.broadcast(match.getId(), Map.of(
                    "type", "MATCH_RESET",
                    "matchId", match.getId(),
                    "scoreboard", matchService.getScoreboard(match.getId())
            ));
        }
    }

    private Player findNextBatter(Innings innings, Player dismissed, Player survivor) {
        List<Player> squad = playerRepository.findByTeamIdOrderByBattingOrderAsc(innings.getBattingTeam().getId());
        Set<Long> outIds = new HashSet<>();
        for (Delivery d : deliveryRepository.findByMatchIdAndInningsNumberOrderBySeqNoAsc(
                innings.getMatch().getId(), innings.getInningsNumber())) {
            if (d.isWicket() && d.getDismissedPlayer() != null) {
                outIds.add(d.getDismissedPlayer().getId());
            }
        }
        outIds.add(dismissed.getId());
        for (Player p : squad) {
            if (!outIds.contains(p.getId()) && !p.getId().equals(survivor.getId())) {
                return p;
            }
        }
        return null;
    }

    private Player pickOpeningBowler(List<Player> squad) {
        return squad.stream()
                .filter(p -> "BOWLER".equals(p.getRole()) || "ALL_ROUNDER".equals(p.getRole()))
                .reduce((first, second) -> second)
                .orElse(squad.get(squad.size() - 1));
    }

    private Player pickNextBowler(Innings innings, Player currentBowler) {
        List<Player> squad = playerRepository.findByTeamIdOrderByBattingOrderAsc(innings.getBowlingTeam().getId());
        List<Player> bowlers = squad.stream()
                .filter(p -> ("BOWLER".equals(p.getRole()) || "ALL_ROUNDER".equals(p.getRole()))
                        && !p.getId().equals(currentBowler.getId()))
                .toList();
        if (bowlers.isEmpty()) {
            return squad.stream().filter(p -> !p.getId().equals(currentBowler.getId())).findFirst().orElse(currentBowler);
        }
        int idx = ThreadLocalRandom.current().nextInt(bowlers.size());
        return bowlers.get(idx);
    }

    private CricketOutcome generateRealisticOutcome() {
        int roll = ThreadLocalRandom.current().nextInt(100);
        if (roll < 30) return CricketOutcome.dot();
        if (roll < 62) return CricketOutcome.runs(1);
        if (roll < 74) return CricketOutcome.runs(2);
        if (roll < 76) return CricketOutcome.runs(3);
        if (roll < 87) return CricketOutcome.runs(4);
        if (roll < 92) return CricketOutcome.runs(6);
        if (roll < 95) return CricketOutcome.wide(1);
        if (roll < 97) return CricketOutcome.noBall(ThreadLocalRandom.current().nextBoolean() ? 1 : 0);
        if (roll < 98) return CricketOutcome.legBye(1);
        String[] types = {"CAUGHT", "BOWLED", "LBW", "RUN_OUT"};
        return CricketOutcome.wicket(types[ThreadLocalRandom.current().nextInt(types.length)]);
    }

    private String buildBaseCommentary(int over, int ball, Player striker, Player bowler, CricketOutcome o) {
        String prefix = (over) + "." + ball + " " + bowler.getName() + " to " + striker.getName() + ", ";
        if (o.wicket()) {
            return prefix + "OUT! " + striker.getName() + " is dismissed (" + o.wicketType().toLowerCase().replace('_', ' ') + ")!";
        }
        if ("WIDE".equals(o.extraType())) {
            return prefix + "WIDE! Drifts down the leg side, 1 extra run.";
        }
        if ("NO_BALL".equals(o.extraType())) {
            return prefix + "NO BALL! Overstepped by the bowler" + (o.runsBatter() > 0 ? ", " + o.runsBatter() + " run(s) scored off it." : ".");
        }
        if ("LEG_BYE".equals(o.extraType())) {
            return prefix + "LEG BYE! Clips the pad and they scamper through for " + o.runsExtras() + ".";
        }
        return switch (o.runsBatter()) {
            case 0 -> prefix + "dot ball, defended solidly back down the pitch.";
            case 1 -> prefix + "1 run, nudged into the gap for a quick single.";
            case 2 -> prefix + "2 runs, placed nicely into the deep for a brace.";
            case 3 -> prefix + "3 runs, great running between the wickets!";
            case 4 -> prefix + "FOUR! Cracked through the covers to the boundary!";
            case 6 -> prefix + "SIX! Launched high and handsome over the ropes!";
            default -> prefix + o.runsBatter() + " runs.";
        };
    }
}
