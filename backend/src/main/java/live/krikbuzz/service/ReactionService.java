package live.krikbuzz.service;

import live.krikbuzz.entity.FanReaction;
import live.krikbuzz.repository.FanReactionRepository;

import live.krikbuzz.exception.ApiException;
import live.krikbuzz.entity.Match;
import live.krikbuzz.repository.MatchRepository;
import live.krikbuzz.entity.User;
import live.krikbuzz.websocket.MatchEventBroadcaster;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class ReactionService {

    private static final Set<String> ALLOWED = Set.of("FIRE", "SHOCK", "HEART", "LAUGH", "SLEEPY");

    private final FanReactionRepository reactionRepository;
    private final MatchRepository matchRepository;
    private final MatchEventBroadcaster broadcaster;

    public ReactionService(
            FanReactionRepository reactionRepository,
            MatchRepository matchRepository,
            MatchEventBroadcaster broadcaster
    ) {
        this.reactionRepository = reactionRepository;
        this.matchRepository = matchRepository;
        this.broadcaster = broadcaster;
    }

    public record ReactionSummaryDto(
            String matchId,
            long deliverySeqNo,
            Map<String, Long> counts,
            long totalReactions,
            int roarPulsePercent
    ) {}

    @Transactional
    public ReactionSummaryDto react(String matchId, long seqNo, User user, String rawType) {
        String type = rawType == null ? "" : rawType.trim().toUpperCase();
        if (!ALLOWED.contains(type)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_REACTION", "Reaction must be FIRE, SHOCK, HEART, LAUGH, or SLEEPY");
        }

        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "MATCH_NOT_FOUND", "Match not found"));

        FanReaction reaction = reactionRepository
                .findByMatchIdAndDeliverySeqNoAndUserId(matchId, seqNo, user.getId())
                .orElseGet(() -> {
                    FanReaction r = new FanReaction();
                    r.setMatch(match);
                    r.setDeliverySeqNo(seqNo);
                    r.setUser(user);
                    return r;
                });
        reaction.setReactionType(type);
        reactionRepository.save(reaction);

        ReactionSummaryDto summary = getSummary(matchId, seqNo);
        broadcaster.broadcast(matchId, Map.of(
                "type", "REACTION",
                "matchId", matchId,
                "summary", summary
        ));
        return summary;
    }

    @Transactional(readOnly = true)
    public ReactionSummaryDto getSummary(String matchId, long seqNo) {
        List<FanReaction> list = seqNo > 0
                ? reactionRepository.findByMatchIdAndDeliverySeqNo(matchId, seqNo)
                : reactionRepository.findByMatchId(matchId);

        Map<String, Long> counts = new LinkedHashMap<>();
        counts.put("FIRE", 0L);
        counts.put("SHOCK", 0L);
        counts.put("HEART", 0L);
        counts.put("LAUGH", 0L);
        counts.put("SLEEPY", 0L);

        for (FanReaction r : list) {
            counts.merge(r.getReactionType(), 1L, Long::sum);
        }

        long total = list.size();
        long hype = counts.get("FIRE") * 2 + counts.get("SHOCK") * 2 + counts.get("HEART") + counts.get("LAUGH");
        int roar = total == 0 ? 15 : (int) Math.min(100, Math.max(10, Math.round((hype * 50.0) / total) + Math.min(40, total * 4)));
        return new ReactionSummaryDto(matchId, seqNo, counts, total, roar);
    }
}
