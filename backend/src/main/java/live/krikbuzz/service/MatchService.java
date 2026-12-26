package live.krikbuzz.service;

import live.krikbuzz.dto.response.DeliveryDto;
import live.krikbuzz.dto.response.MatchDtos;
import live.krikbuzz.entity.AiCommentary;
import live.krikbuzz.entity.Delivery;
import live.krikbuzz.entity.Match;
import live.krikbuzz.repository.AiCommentaryRepository;
import live.krikbuzz.repository.DeliveryRepository;
import live.krikbuzz.repository.MatchRepository;
import live.krikbuzz.util.CricketScoreCalculator;

import live.krikbuzz.exception.ApiException;
import live.krikbuzz.entity.Innings;
import live.krikbuzz.repository.InningsRepository;
import live.krikbuzz.entity.Player;
import live.krikbuzz.repository.PlayerRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class MatchService {

    private final MatchRepository matchRepository;
    private final InningsRepository inningsRepository;
    private final DeliveryRepository deliveryRepository;
    private final PlayerRepository playerRepository;
    private final AiCommentaryRepository aiCommentaryRepository;

    public MatchService(
            MatchRepository matchRepository,
            InningsRepository inningsRepository,
            DeliveryRepository deliveryRepository,
            PlayerRepository playerRepository,
            AiCommentaryRepository aiCommentaryRepository
    ) {
        this.matchRepository = matchRepository;
        this.inningsRepository = inningsRepository;
        this.deliveryRepository = deliveryRepository;
        this.playerRepository = playerRepository;
        this.aiCommentaryRepository = aiCommentaryRepository;
    }

    @Transactional(readOnly = true)
    public List<MatchDtos.MatchSummaryDto> listMatches() {
        List<Match> matches = matchRepository.findAll();
        return matches.stream()
                .map(m -> CricketScoreCalculator.toMatchSummary(
                        m,
                        inningsRepository.findByMatchIdOrderByInningsNumberAsc(m.getId())
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public Match getMatchOrThrow(String matchId) {
        return matchRepository.findById(matchId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "MATCH_NOT_FOUND", "Match not found: " + matchId));
    }

    @Transactional(readOnly = true)
    public MatchDtos.MatchSummaryDto getMatchSummary(String matchId) {
        Match m = getMatchOrThrow(matchId);
        List<Innings> inningsList = inningsRepository.findByMatchIdOrderByInningsNumberAsc(matchId);
        return CricketScoreCalculator.toMatchSummary(m, inningsList);
    }

    @Transactional(readOnly = true)
    public MatchDtos.ScoreboardDto getScoreboard(String matchId) {
        Match m = getMatchOrThrow(matchId);
        List<Innings> inningsList = inningsRepository.findByMatchIdOrderByInningsNumberAsc(matchId);
        Innings active = inningsList.stream()
                .filter(i -> i.getInningsNumber() == m.getCurrentInnings())
                .findFirst()
                .orElse(inningsList.isEmpty() ? null : inningsList.get(0));

        long latestSeq = deliveryRepository.findMaxSeqNoByMatchId(matchId);
        List<MatchDtos.InningsBriefDto> briefs = inningsList.stream()
                .map(i -> new MatchDtos.InningsBriefDto(
                        i.getInningsNumber(),
                        i.getBattingTeam().getShortName(),
                        i.getTotalRuns(),
                        i.getWickets(),
                        CricketScoreCalculator.formatOvers(i.getLegalBalls()),
                        CricketScoreCalculator.calculateRunRate(i.getTotalRuns(), i.getLegalBalls()),
                        i.isCompleted()
                ))
                .toList();

        if (active == null) {
            return new MatchDtos.ScoreboardDto(
                    m.getId(), m.getTitle(), m.getStatus(), m.isDemo(), m.getVenue(),
                    m.getOversLimit(), m.getCurrentInnings(), 0, 0, "0.0",
                    m.getTeam1().getShortName(), m.getTeam1().getName(),
                    m.getTeam2().getShortName(), m.getTeam2().getName(),
                    0, 0, 0.0, m.getTargetRuns(), null,
                    m.getResultSummary(), m.isSimulatorRunning(), latestSeq,
                    null, null, null, new MatchDtos.PartnershipDto(0, 0, null, null),
                    List.of(), briefs, 50.0
            );
        }

        List<Delivery> inningsDeliveries = deliveryRepository
                .findByMatchIdAndInningsNumberOrderBySeqNoAsc(matchId, active.getInningsNumber());
        List<Player> battingSquad = playerRepository.findByTeamIdOrderByBattingOrderAsc(active.getBattingTeam().getId());
        List<MatchDtos.BatsmanScoreDto> battingCard = CricketScoreCalculator.buildBattingCard(battingSquad, inningsDeliveries, active);
        List<MatchDtos.BowlerFigureDto> bowlingCard = CricketScoreCalculator.buildBowlingCard(inningsDeliveries);

        MatchDtos.BatsmanScoreDto strikerDto = active.getStriker() == null ? null : battingCard.stream()
                .filter(b -> b.playerId().equals(active.getStriker().getId()))
                .findFirst()
                .orElse(new MatchDtos.BatsmanScoreDto(
                        active.getStriker().getId(), active.getStriker().getName(),
                        0, 0, 0, 0, 0.0, false, true, "not out *"
                ));

        MatchDtos.BatsmanScoreDto nonStrikerDto = active.getNonStriker() == null ? null : battingCard.stream()
                .filter(b -> b.playerId().equals(active.getNonStriker().getId()))
                .findFirst()
                .orElse(new MatchDtos.BatsmanScoreDto(
                        active.getNonStriker().getId(), active.getNonStriker().getName(),
                        0, 0, 0, 0, 0.0, false, false, "not out"
                ));

        MatchDtos.BowlerFigureDto bowlerDto = active.getCurrentBowler() == null ? null : bowlingCard.stream()
                .filter(b -> b.playerId().equals(active.getCurrentBowler().getId()))
                .findFirst()
                .orElse(new MatchDtos.BowlerFigureDto(
                        active.getCurrentBowler().getId(), active.getCurrentBowler().getName(),
                        "0.0", 0, 0, 0, 0.0, 0, 0
                ));

        int startIdx = Math.max(0, inningsDeliveries.size() - 6);
        List<MatchDtos.LastBallBadgeDto> lastSix = inningsDeliveries.subList(startIdx, inningsDeliveries.size()).stream()
                .map(d -> new MatchDtos.LastBallBadgeDto(
                        d.getSeqNo(),
                        CricketScoreCalculator.formatBallBadge(d),
                        d.isWicket(),
                        d.isFour() || d.isSix(),
                        d.getTotalRuns()
                ))
                .toList();

        double rr = CricketScoreCalculator.calculateRunRate(active.getTotalRuns(), active.getLegalBalls());
        Double rrr = active.getInningsNumber() == 2
                ? CricketScoreCalculator.calculateRequiredRunRate(m.getTargetRuns(), active.getTotalRuns(), active.getLegalBalls(), m.getOversLimit())
                : null;

        return new MatchDtos.ScoreboardDto(
                m.getId(),
                m.getTitle(),
                m.getStatus(),
                m.isDemo(),
                m.getVenue(),
                m.getOversLimit(),
                active.getInningsNumber(),
                active.getLegalBalls() / 6,
                active.getLegalBalls(),
                CricketScoreCalculator.formatOvers(active.getLegalBalls()),
                active.getBattingTeam().getShortName(),
                active.getBattingTeam().getName(),
                active.getBowlingTeam().getShortName(),
                active.getBowlingTeam().getName(),
                active.getTotalRuns(),
                active.getWickets(),
                rr,
                m.getTargetRuns(),
                rrr,
                m.getResultSummary(),
                m.isSimulatorRunning(),
                latestSeq,
                strikerDto,
                nonStrikerDto,
                bowlerDto,
                CricketScoreCalculator.calculateCurrentPartnership(inningsDeliveries),
                lastSix,
                briefs,
                CricketScoreCalculator.calculateWinProbability(
                        active.getInningsNumber(),
                        active.getTotalRuns(),
                        active.getWickets(),
                        active.getLegalBalls(),
                        m.getOversLimit(),
                        m.getTargetRuns()
                )
        );
    }

    @Transactional(readOnly = true)
    public List<DeliveryDto> getBallsSince(String matchId, long since) {
        getMatchOrThrow(matchId);
        List<Delivery> deliveries = deliveryRepository.findByMatchIdAndSeqNoGreaterThanOrderBySeqNoAsc(matchId, since);
        Map<Long, String> aiMap = new HashMap<>();
        for (AiCommentary ai : aiCommentaryRepository.findByMatchIdOrderBySeqNoAsc(matchId)) {
            aiMap.put(ai.getDelivery().getId(), ai.getText());
        }
        return deliveries.stream()
                .map(d -> DeliveryDto.from(d, aiMap.get(d.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public MatchDtos.ScorecardDto getScorecard(String matchId) {
        Match m = getMatchOrThrow(matchId);
        List<Innings> inningsList = inningsRepository.findByMatchIdOrderByInningsNumberAsc(matchId);
        List<MatchDtos.InningsScorecardDto> cards = new ArrayList<>();

        for (Innings inn : inningsList) {
            List<Delivery> deliveries = deliveryRepository
                    .findByMatchIdAndInningsNumberOrderBySeqNoAsc(matchId, inn.getInningsNumber());
            List<Player> squad = playerRepository.findByTeamIdOrderByBattingOrderAsc(inn.getBattingTeam().getId());
            cards.add(new MatchDtos.InningsScorecardDto(
                    inn.getInningsNumber(),
                    inn.getBattingTeam().getShortName(),
                    inn.getBattingTeam().getName(),
                    inn.getBowlingTeam().getShortName(),
                    inn.getTotalRuns(),
                    inn.getWickets(),
                    CricketScoreCalculator.formatOvers(inn.getLegalBalls()),
                    CricketScoreCalculator.calculateRunRate(inn.getTotalRuns(), inn.getLegalBalls()),
                    inn.getExtras(),
                    inn.getWides(),
                    inn.getNoBalls(),
                    inn.getByes(),
                    inn.getLegByes(),
                    inn.isCompleted(),
                    CricketScoreCalculator.buildBattingCard(squad, deliveries, inn),
                    CricketScoreCalculator.buildBowlingCard(deliveries),
                    CricketScoreCalculator.buildFallOfWickets(deliveries)
            ));
        }
        return new MatchDtos.ScorecardDto(m.getId(), m.getTitle(), m.getStatus(), cards);
    }

    @Transactional(readOnly = true)
    public MatchDtos.MatchStatsDto getStats(String matchId) {
        Match m = getMatchOrThrow(matchId);
        List<Innings> inningsList = inningsRepository.findByMatchIdOrderByInningsNumberAsc(matchId);
        Innings active = inningsList.stream()
                .filter(i -> i.getInningsNumber() == m.getCurrentInnings())
                .findFirst()
                .orElse(inningsList.isEmpty() ? null : inningsList.get(0));

        if (active == null) {
            return new MatchDtos.MatchStatsDto(matchId, m.getCurrentInnings(), 0.0, null, 0, 0, 0, 0, List.of(), null, null);
        }

        List<Delivery> deliveries = deliveryRepository
                .findByMatchIdAndInningsNumberOrderBySeqNoAsc(matchId, active.getInningsNumber());
        List<Player> squad = playerRepository.findByTeamIdOrderByBattingOrderAsc(active.getBattingTeam().getId());
        List<MatchDtos.BatsmanScoreDto> batting = CricketScoreCalculator.buildBattingCard(squad, deliveries, active);
        List<MatchDtos.BowlerFigureDto> bowling = CricketScoreCalculator.buildBowlingCard(deliveries);

        int fours = (int) deliveries.stream().filter(Delivery::isFour).count();
        int sixes = (int) deliveries.stream().filter(Delivery::isSix).count();
        double rr = CricketScoreCalculator.calculateRunRate(active.getTotalRuns(), active.getLegalBalls());
        Double rrr = active.getInningsNumber() == 2
                ? CricketScoreCalculator.calculateRequiredRunRate(m.getTargetRuns(), active.getTotalRuns(), active.getLegalBalls(), m.getOversLimit())
                : null;

        MatchDtos.BatsmanScoreDto topScorer = batting.stream()
                .max(Comparator.comparingInt(MatchDtos.BatsmanScoreDto::runs))
                .orElse(null);
        MatchDtos.BowlerFigureDto topBowler = bowling.stream()
                .max(Comparator.comparingInt(MatchDtos.BowlerFigureDto::wickets)
                        .thenComparing(Comparator.comparingDouble(MatchDtos.BowlerFigureDto::economy).reversed()))
                .orElse(null);

        return new MatchDtos.MatchStatsDto(
                matchId,
                active.getInningsNumber(),
                rr,
                rrr,
                fours,
                sixes,
                active.getExtras(),
                active.getWickets(),
                CricketScoreCalculator.buildOverSummaries(deliveries),
                topScorer,
                topBowler
        );
    }

    @Transactional(readOnly = true)
    public List<MatchDtos.TimelineBallDto> getTimeline(String matchId) {
        Match m = getMatchOrThrow(matchId);
        List<Delivery> all = deliveryRepository.findByMatchIdOrderBySeqNoAsc(matchId);
        Map<Long, String> aiMap = new HashMap<>();
        for (AiCommentary ai : aiCommentaryRepository.findByMatchIdOrderBySeqNoAsc(matchId)) {
            aiMap.put(ai.getDelivery().getId(), ai.getText());
        }

        List<MatchDtos.TimelineBallDto> result = new ArrayList<>();
        for (Delivery d : all) {
            String situation = "Innings " + d.getInningsNumber() + " • " + d.getScoreAtBall() + "/" + d.getWicketsAtBall()
                    + " (" + d.getOversAtBall() + " ov)";
            if (d.getInningsNumber() == 2 && m.getTargetRuns() != null) {
                int need = Math.max(0, m.getTargetRuns() - d.getScoreAtBall());
                situation += " • Need " + need + " runs";
            }
            result.add(new MatchDtos.TimelineBallDto(
                    d.getSeqNo(),
                    d.getInningsNumber(),
                    d.getOverNumber(),
                    d.getBallInOver(),
                    d.getOversAtBall(),
                    d.getScoreAtBall(),
                    d.getWicketsAtBall(),
                    d.getBatsman().getName(),
                    d.getNonStriker().getName(),
                    d.getBowler().getName(),
                    d.getTotalRuns(),
                    d.isFour(),
                    d.isSix(),
                    d.isWicket(),
                    d.getWicketType(),
                    d.getExtraType(),
                    CricketScoreCalculator.formatBallBadge(d),
                    d.getCommentaryText(),
                    aiMap.get(d.getId()),
                    situation
            ));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public List<MatchDtos.ExcitingMomentDto> getExcitingMoments(String matchId) {
        getMatchOrThrow(matchId);
        List<Delivery> all = deliveryRepository.findByMatchIdOrderBySeqNoAsc(matchId);
        List<MatchDtos.ExcitingMomentDto> moments = new ArrayList<>();
        for (int i = all.size() - 1; i >= 0; i--) {
            Delivery d = all.get(i);
            if (d.isWicket()) {
                moments.add(new MatchDtos.ExcitingMomentDto(
                        d.getSeqNo(), d.getInningsNumber(), d.getOversAtBall(),
                        "WICKET",
                        "WICKET! " + d.getBatsman().getName() + " departs",
                        d.getCommentaryText(),
                        d.getScoreAtBall(), d.getWicketsAtBall()
                ));
            } else if (d.isSix()) {
                moments.add(new MatchDtos.ExcitingMomentDto(
                        d.getSeqNo(), d.getInningsNumber(), d.getOversAtBall(),
                        "SIX",
                        "MAXIMUM! " + d.getBatsman().getName() + " launches a 6",
                        d.getCommentaryText(),
                        d.getScoreAtBall(), d.getWicketsAtBall()
                ));
            } else if (d.isFour()) {
                moments.add(new MatchDtos.ExcitingMomentDto(
                        d.getSeqNo(), d.getInningsNumber(), d.getOversAtBall(),
                        "FOUR",
                        "BOUNDARY! " + d.getBatsman().getName() + " smashes 4",
                        d.getCommentaryText(),
                        d.getScoreAtBall(), d.getWicketsAtBall()
                ));
            }
            if (moments.size() >= 15) break;
        }
        return moments;
    }
}
