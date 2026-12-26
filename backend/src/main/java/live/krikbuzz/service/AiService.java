package live.krikbuzz.service;

import live.krikbuzz.entity.AiCommentary;
import live.krikbuzz.entity.Delivery;
import live.krikbuzz.entity.Innings;
import live.krikbuzz.entity.Role;
import live.krikbuzz.entity.User;
import live.krikbuzz.integration.GeminiClient;
import live.krikbuzz.repository.AiCommentaryRepository;
import live.krikbuzz.repository.DeliveryRepository;

import com.fasterxml.jackson.databind.ObjectMapper;
import live.krikbuzz.entity.Match;
import live.krikbuzz.dto.response.MatchDtos;
import live.krikbuzz.repository.MatchRepository;
import live.krikbuzz.service.MatchService;
import live.krikbuzz.simulator.DeliveryRecordedEvent;
import live.krikbuzz.websocket.MatchEventBroadcaster;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.regex.Pattern;

@Service
public class AiService {

    private static final Logger log = LoggerFactory.getLogger(AiService.class);

    private static final Pattern BLOCKED_WORDS = Pattern.compile(
            "\\b(idiot|stupid|hate|kill|trash|loser|moron|dumb|abuse|scam|shit|fuck|bitch|asshole)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private final GeminiClient geminiClient;
    private final MatchService matchService;
    private final MatchRepository matchRepository;
    private final DeliveryRepository deliveryRepository;
    private final AiCommentaryRepository aiCommentaryRepository;
    private final MatchEventBroadcaster broadcaster;
    private final ObjectMapper objectMapper;

    public AiService(
            GeminiClient geminiClient,
            MatchService matchService,
            MatchRepository matchRepository,
            DeliveryRepository deliveryRepository,
            AiCommentaryRepository aiCommentaryRepository,
            MatchEventBroadcaster broadcaster,
            ObjectMapper objectMapper
    ) {
        this.geminiClient = geminiClient;
        this.matchService = matchService;
        this.matchRepository = matchRepository;
        this.deliveryRepository = deliveryRepository;
        this.aiCommentaryRepository = aiCommentaryRepository;
        this.broadcaster = broadcaster;
        this.objectMapper = objectMapper;
    }

    public record ModerationResult(boolean allowed, String reason) {}

    public record AskResponse(String answer, String source, boolean aiEnhanced) {}

    public record HiddenHeroDto(
            String playerName,
            String role,
            String verifiedStatLine,
            double impactScore,
            String explanation
    ) {}

    public record MatchInsightsDto(
            String matchId,
            boolean aiConfigured,
            HiddenHeroDto hiddenHero,
            List<String> highlights,
            String verifiedSummary,
            String aiExplanation
    ) {}

    public ModerationResult moderateText(String text) {
        if (text == null || text.isBlank()) {
            return new ModerationResult(false, "Message cannot be empty");
        }
        if (BLOCKED_WORDS.matcher(text).find()) {
            return new ModerationResult(false, "Message contains abusive or inappropriate language");
        }
        if (geminiClient.isConfigured()) {
            String prompt = "Classify the following cricket fan chat message as SAFE or ABUSIVE. " +
                    "Reply with only one word: SAFE or ABUSIVE.\nMessage: " + text;
            Optional<String> res = geminiClient.generateText(prompt);
            if (res.isPresent() && res.get().toUpperCase().contains("ABUSIVE")) {
                return new ModerationResult(false, "Message flagged by AI moderation");
            }
        }
        return new ModerationResult(true, "OK");
    }

    @Async("aiTaskExecutor")
    @EventListener
    @Transactional
    public void onDeliveryRecorded(DeliveryRecordedEvent event) {
        try {
            if (aiCommentaryRepository.findByDeliveryId(event.deliveryId()).isPresent()) {
                return;
            }
            Delivery d = deliveryRepository.findById(event.deliveryId()).orElse(null);
            if (d == null) return;

            String aiText = null;
            String provider = "DETERMINISTIC";

            if (geminiClient.isConfigured()) {
                String prompt = String.format(
                        "You are a crisp T20 cricket broadcaster. Write 1 short sentence (max 22 words) of commentary " +
                        "using ONLY these verified facts—do not invent any extra events or stats:\n" +
                        "Over: %s, Bowler: %s, Batter: %s, Runs: %d, Extras: %d (%s), Wicket: %s (%s), Score: %d/%d.",
                        d.getOversAtBall(), d.getBowler().getName(), d.getBatsman().getName(),
                        d.getRunsBatter(), d.getRunsExtras(), d.getExtraType(),
                        d.isWicket(), d.getWicketType(), d.getScoreAtBall(), d.getWicketsAtBall()
                );
                Optional<String> generated = geminiClient.generateText(prompt);
                if (generated.isPresent()) {
                    aiText = generated.get();
                    provider = "GEMINI";
                }
            }

            if (aiText == null) {
                aiText = buildDeterministicAiLine(d);
            }

            AiCommentary ac = new AiCommentary();
            ac.setMatch(d.getMatch());
            ac.setDelivery(d);
            ac.setSeqNo(d.getSeqNo());
            ac.setText(aiText);
            ac.setProvider(provider);
            aiCommentaryRepository.save(ac);

            broadcaster.broadcast(event.matchId(), Map.of(
                    "type", "AI_COMMENTARY",
                    "matchId", event.matchId(),
                    "seqNo", d.getSeqNo(),
                    "text", aiText,
                    "provider", provider
            ));
        } catch (Exception e) {
            log.warn("Async AI commentary failed safely for delivery {}: {}", event.deliveryId(), e.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public AskResponse askMatch(String matchId, String question) {
        MatchDtos.ScoreboardDto sb = matchService.getScoreboard(matchId);
        MatchDtos.ScorecardDto sc = matchService.getScorecard(matchId);
        MatchDtos.MatchStatsDto stats = matchService.getStats(matchId);
        List<Delivery> deliveries = deliveryRepository.findByMatchIdOrderBySeqNoAsc(matchId);

        String verifiedAnswer = answerDeterministically(question, sb, sc, stats, deliveries);

        if (geminiClient.isConfigured()) {
            try {
                String context = objectMapper.writeValueAsString(Map.of(
                        "scoreboard", sb,
                        "stats", stats,
                        "recentDeliveries", deliveries.subList(Math.max(0, deliveries.size() - 8), deliveries.size())
                                .stream().map(Delivery::getCommentaryText).toList()
                ));
                String prompt = "You are Krikbuzz Live's AI Match Analyst. Answer the user's question using ONLY the verified JSON match data below. " +
                        "If the data does not contain the answer, clearly state that it cannot be verified from current match records.\n\n" +
                        "Verified Match Data:\n" + context + "\n\nQuestion: " + question;
                Optional<String> aiAns = geminiClient.generateText(prompt);
                if (aiAns.isPresent()) {
                    return new AskResponse(aiAns.get(), "GEMINI_VERIFIED", true);
                }
            } catch (Exception e) {
                log.warn("Ask the Match Gemini call failed safely: {}", e.getMessage());
            }
        }

        return new AskResponse(verifiedAnswer, "VERIFIED_DB", false);
    }

    @Transactional(readOnly = true)
    public MatchInsightsDto getMatchInsights(String matchId) {
        Match match = matchService.getMatchOrThrow(matchId);
        MatchDtos.ScoreboardDto sb = matchService.getScoreboard(matchId);
        MatchDtos.ScorecardDto sc = matchService.getScorecard(matchId);
        MatchDtos.MatchStatsDto stats = matchService.getStats(matchId);

        HiddenHeroDto hiddenHero = computeHiddenHero(sc);
        List<String> highlights = buildVerifiedHighlights(sb, stats, sc);
        String verifiedSummary = String.format(
                "%s (%s): %s %d/%d in %s overs (RR %.2f).",
                match.getTitle(),
                match.getStatus(),
                sb.battingTeamCode(),
                sb.totalRuns(),
                sb.wickets(),
                sb.overs(),
                sb.runRate()
        );

        String aiExplanation = null;
        if (geminiClient.isConfigured() && sb.legalBalls() > 0) {
            String prompt = "Write a concise 2-sentence tactical cricket insight based ONLY on these verified facts:\n" +
                    verifiedSummary + "\nHighlights: " + String.join(" | ", highlights) +
                    (hiddenHero != null ? ("\nHidden Hero: " + hiddenHero.playerName() + " (" + hiddenHero.verifiedStatLine() + ")") : "");
            aiExplanation = geminiClient.generateText(prompt).orElse(null);
        }
        if (aiExplanation == null) {
            aiExplanation = sb.legalBalls() == 0
                    ? "Waiting for the first delivery to generate tactical match analysis."
                    : (hiddenHero != null
                        ? hiddenHero.playerName() + " is shaping the momentum with " + hiddenHero.verifiedStatLine() + "."
                        : "Innings momentum is building at " + sb.runRate() + " runs per over.");
        }

        return new MatchInsightsDto(
                matchId,
                geminiClient.isConfigured(),
                hiddenHero,
                highlights,
                verifiedSummary,
                aiExplanation
        );
    }

    private HiddenHeroDto computeHiddenHero(MatchDtos.ScorecardDto sc) {
        MatchDtos.BatsmanScoreDto bestBatter = null;
        double bestBatImpact = -1;
        MatchDtos.BowlerFigureDto bestBowler = null;
        double bestBowlImpact = -1;

        for (MatchDtos.InningsScorecardDto inn : sc.innings()) {
            for (MatchDtos.BatsmanScoreDto b : inn.batting()) {
                if (b.balls() == 0) continue;
                double impact = b.runs() + (b.strikeRate() > 140 ? (b.strikeRate() - 140) * 0.25 : 0) + (b.sixes() * 3.0);
                if (impact > bestBatImpact) {
                    bestBatImpact = impact;
                    bestBatter = b;
                }
            }
            for (MatchDtos.BowlerFigureDto bw : inn.bowling()) {
                if ("0.0".equals(bw.overs())) continue;
                double impact = (bw.wickets() * 22.0) + Math.max(0, (8.0 - bw.economy()) * 4.0) + (bw.maidens() * 8.0);
                if (impact > bestBowlImpact) {
                    bestBowlImpact = impact;
                    bestBowler = bw;
                }
            }
        }

        if (bestBowler != null && bestBowlImpact >= bestBatImpact) {
            String stat = bestBowler.wickets() + "/" + bestBowler.runs() + " in " + bestBowler.overs() + " ov (Econ " + bestBowler.economy() + ")";
            return new HiddenHeroDto(
                    bestBowler.name(),
                    "BOWLER",
                    stat,
                    Math.round(bestBowlImpact * 10.0) / 10.0,
                    "High-impact spell combining wicket-taking threat with tight economy."
            );
        }
        if (bestBatter != null) {
            String stat = bestBatter.runs() + " (" + bestBatter.balls() + "b, SR " + bestBatter.strikeRate() + ")";
            return new HiddenHeroDto(
                    bestBatter.name(),
                    "BATTER",
                    stat,
                    Math.round(bestBatImpact * 10.0) / 10.0,
                    "Crucial scoring tempo lifting the innings run rate."
            );
        }
        return null;
    }

    private List<String> buildVerifiedHighlights(
            MatchDtos.ScoreboardDto sb,
            MatchDtos.MatchStatsDto stats,
            MatchDtos.ScorecardDto sc
    ) {
        List<String> list = new ArrayList<>();
        list.add(String.format("Current Score: %s %d/%d (%s ov) at RR %.2f",
                sb.battingTeamCode(), sb.totalRuns(), sb.wickets(), sb.overs(), sb.runRate()));
        if (stats.topScorer() != null) {
            list.add(String.format("Top Scorer: %s with %d (%d balls, %d fours, %d sixes)",
                    stats.topScorer().name(), stats.topScorer().runs(), stats.topScorer().balls(),
                    stats.topScorer().fours(), stats.topScorer().sixes()));
        } else {
            list.add("Boundaries so far: " + stats.totalFours() + " fours, " + stats.totalSixes() + " sixes.");
        }
        if (stats.topBowler() != null) {
            list.add(String.format("Lead Bowler: %s (%d/%d in %s ov, Econ %.2f)",
                    stats.topBowler().name(), stats.topBowler().wickets(), stats.topBowler().runs(),
                    stats.topBowler().overs(), stats.topBowler().economy()));
        } else {
            list.add("Extras conceded: " + stats.totalExtras() + " | Wickets fallen: " + stats.totalWickets());
        }
        return list;
    }

    private String answerDeterministically(
            String question,
            MatchDtos.ScoreboardDto sb,
            MatchDtos.ScorecardDto sc,
            MatchDtos.MatchStatsDto stats,
            List<Delivery> deliveries
    ) {
        String q = question == null ? "" : question.toLowerCase();
        if (deliveries.isEmpty()) {
            return "No deliveries have been bowled yet in " + sb.title() + ". Current score is " + sb.battingTeamCode() + " 0/0 (0.0 overs).";
        }
        if (q.contains("highest scorer") || q.contains("top scorer") || q.contains("most runs")) {
            if (stats.topScorer() == null) {
                return "No batter has scored runs yet.";
            }
            var ts = stats.topScorer();
            return String.format("%s is the highest scorer with %d runs off %d balls (SR %.2f, %dx4, %dx6).",
                    ts.name(), ts.runs(), ts.balls(), ts.strikeRate(), ts.fours(), ts.sixes());
        }
        if (q.contains("wicket")) {
            if (stats.topBowler() == null) {
                return "No wickets or bowling figures recorded yet.";
            }
            var tb = stats.topBowler();
            return String.format("%s leads the bowling with %d wicket(s) for %d runs in %s overs (Econ %.2f).",
                    tb.name(), tb.wickets(), tb.runs(), tb.overs(), tb.economy());
        }
        if (q.contains("required") || q.contains("need") || q.contains("target")) {
            if (sb.targetRuns() == null) {
                return "This is the 1st innings (" + sb.battingTeamCode() + " " + sb.totalRuns() + "/" + sb.wickets() + "), so no target has been set yet.";
            }
            int need = Math.max(0, sb.targetRuns() - sb.totalRuns());
            return String.format("Target is %d. %s need %d more runs at a required run rate of %s.",
                    sb.targetRuns(), sb.battingTeamCode(), need, sb.requiredRunRate() != null ? sb.requiredRunRate() : "N/A");
        }
        if (q.contains("run rate") || q.contains("rr")) {
            return String.format("Current run rate is %.2f (%s %d/%d in %s overs).",
                    sb.runRate(), sb.battingTeamCode(), sb.totalRuns(), sb.wickets(), sb.overs());
        }
        if (q.contains("previous over") || q.contains("last over")) {
            int currentOver = sb.legalBalls() / 6;
            int targetOver = Math.max(0, currentOver - 1);
            List<Delivery> prev = deliveries.stream()
                    .filter(d -> d.getInningsNumber() == sb.currentInnings() && d.getOverNumber() == targetOver)
                    .toList();
            if (prev.isEmpty()) {
                return "No completed previous over data is available yet.";
            }
            int runs = prev.stream().mapToInt(Delivery::getTotalRuns).sum();
            long wkts = prev.stream().filter(Delivery::isWicket).count();
            return String.format("In Over %d, %d runs were scored with %d wicket(s). Last ball: %s",
                    targetOver + 1, runs, wkts, prev.get(prev.size() - 1).getCommentaryText());
        }
        return String.format("Verified match status: %s %d/%d (%s overs), Run Rate %.2f. %s",
                sb.battingTeamCode(), sb.totalRuns(), sb.wickets(), sb.overs(), sb.runRate(),
                sb.targetRuns() != null ? "Target: " + sb.targetRuns() + "." : "");
    }

    private String buildDeterministicAiLine(Delivery d) {
        if (d.isWicket()) {
            return String.format("Crucial breakthrough for %s as %s departs; score moves to %d/%d.",
                    d.getBowler().getName(), d.getBatsman().getName(), d.getScoreAtBall(), d.getWicketsAtBall());
        }
        if (d.isSix()) {
            return String.format("Momentum swing! %s clears the boundary off %s (%d/%d).",
                    d.getBatsman().getName(), d.getBowler().getName(), d.getScoreAtBall(), d.getWicketsAtBall());
        }
        if (d.isFour()) {
            return String.format("Crisp boundary by %s; %s/%s at %s overs.",
                    d.getBatsman().getName(), d.getScoreAtBall(), d.getWicketsAtBall(), d.getOversAtBall());
        }
        return String.format("%s keeps it tight to %s; %d/%d after %s overs.",
                d.getBowler().getName(), d.getBatsman().getName(), d.getScoreAtBall(), d.getWicketsAtBall(), d.getOversAtBall());
    }
}
