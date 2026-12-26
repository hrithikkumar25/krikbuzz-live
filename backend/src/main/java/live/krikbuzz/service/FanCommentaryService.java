package live.krikbuzz.service;

import live.krikbuzz.entity.CommentaryVote;
import live.krikbuzz.entity.FanCommentary;
import live.krikbuzz.repository.CommentaryVoteRepository;
import live.krikbuzz.repository.FanCommentaryRepository;

import live.krikbuzz.service.AiService;
import live.krikbuzz.exception.ApiException;
import live.krikbuzz.entity.Match;
import live.krikbuzz.repository.MatchRepository;
import live.krikbuzz.entity.User;
import live.krikbuzz.websocket.MatchEventBroadcaster;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
public class FanCommentaryService {

    private final FanCommentaryRepository commentaryRepository;
    private final CommentaryVoteRepository voteRepository;
    private final MatchRepository matchRepository;
    private final AiService aiService;
    private final MatchEventBroadcaster broadcaster;

    public FanCommentaryService(
            FanCommentaryRepository commentaryRepository,
            CommentaryVoteRepository voteRepository,
            MatchRepository matchRepository,
            AiService aiService,
            MatchEventBroadcaster broadcaster
    ) {
        this.commentaryRepository = commentaryRepository;
        this.voteRepository = voteRepository;
        this.matchRepository = matchRepository;
        this.aiService = aiService;
        this.broadcaster = broadcaster;
    }

    public record FanCommentaryDto(
            Long id,
            String matchId,
            Long userId,
            String userName,
            int overNumber,
            String text,
            int votesCount,
            Instant createdAt
    ) {
        public static FanCommentaryDto from(FanCommentary fc) {
            return new FanCommentaryDto(
                    fc.getId(),
                    fc.getMatch().getId(),
                    fc.getUser().getId(),
                    fc.getUserName(),
                    fc.getOverNumber(),
                    fc.getText(),
                    fc.getVotesCount(),
                    fc.getCreatedAt()
            );
        }
    }

    @Transactional(readOnly = true)
    public List<FanCommentaryDto> list(String matchId, Integer overNumber) {
        List<FanCommentary> rows = (overNumber != null && overNumber > 0)
                ? commentaryRepository.findByMatchIdAndOverNumberOrderByVotesCountDescCreatedAtDesc(matchId, overNumber)
                : commentaryRepository.findByMatchIdOrderByVotesCountDescCreatedAtDesc(matchId);
        return rows.stream().map(FanCommentaryDto::from).toList();
    }

    @Transactional
    public FanCommentaryDto submit(String matchId, User user, int overNumber, String rawText) {
        String text = rawText == null ? "" : rawText.trim();
        AiService.ModerationResult mod = aiService.moderateText(text);
        if (!mod.allowed()) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "MODERATION_REJECTED", mod.reason());
        }

        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "MATCH_NOT_FOUND", "Match not found"));

        FanCommentary fc = new FanCommentary();
        fc.setMatch(match);
        fc.setUser(user);
        fc.setUserName(user.getName());
        fc.setOverNumber(Math.max(1, overNumber));
        fc.setText(text);
        fc.setVotesCount(0);
        FanCommentary saved = commentaryRepository.save(fc);

        FanCommentaryDto dto = FanCommentaryDto.from(saved);
        broadcaster.broadcast(matchId, Map.of(
                "type", "FAN_COMMENTARY",
                "matchId", matchId,
                "commentary", dto
        ));
        return dto;
    }

    @Transactional
    public FanCommentaryDto vote(String matchId, Long commentaryId, User user) {
        FanCommentary fc = commentaryRepository.findById(commentaryId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "COMMENTARY_NOT_FOUND", "Commentary not found"));

        if (!fc.getMatch().getId().equals(matchId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "MATCH_MISMATCH", "Commentary does not belong to this match");
        }

        if (voteRepository.existsByCommentaryIdAndUserId(commentaryId, user.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_VOTED", "You have already voted for this commentary");
        }

        CommentaryVote vote = new CommentaryVote();
        vote.setCommentary(fc);
        vote.setUser(user);
        voteRepository.save(vote);

        fc.setVotesCount(fc.getVotesCount() + 1);
        FanCommentary saved = commentaryRepository.save(fc);
        FanCommentaryDto dto = FanCommentaryDto.from(saved);

        broadcaster.broadcast(matchId, Map.of(
                "type", "COMMENTARY_VOTE",
                "matchId", matchId,
                "commentaryId", saved.getId(),
                "votesCount", saved.getVotesCount()
        ));
        return dto;
    }
}
