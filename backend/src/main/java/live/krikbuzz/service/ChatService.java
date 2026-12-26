package live.krikbuzz.service;

import live.krikbuzz.entity.ChatMessage;
import live.krikbuzz.repository.ChatMessageRepository;
import live.krikbuzz.security.ChatRateLimiter;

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
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Service
public class ChatService {

    private final ChatMessageRepository chatRepository;
    private final MatchRepository matchRepository;
    private final ChatRateLimiter rateLimiter;
    private final AiService aiService;
    private final MatchEventBroadcaster broadcaster;

    public ChatService(
            ChatMessageRepository chatRepository,
            MatchRepository matchRepository,
            ChatRateLimiter rateLimiter,
            AiService aiService,
            MatchEventBroadcaster broadcaster
    ) {
        this.chatRepository = chatRepository;
        this.matchRepository = matchRepository;
        this.rateLimiter = rateLimiter;
        this.aiService = aiService;
        this.broadcaster = broadcaster;
    }

    public record ChatMessageDto(
            Long id,
            String matchId,
            Long userId,
            String userName,
            String userRole,
            String text,
            Instant createdAt
    ) {
        public static ChatMessageDto from(ChatMessage m) {
            return new ChatMessageDto(
                    m.getId(),
                    m.getMatch().getId(),
                    m.getUser().getId(),
                    m.getUserName(),
                    m.getUserRole(),
                    m.getText(),
                    m.getCreatedAt()
            );
        }
    }

    @Transactional
    public ChatMessageDto postMessage(String matchId, User user, String rawText) {
        String text = rawText == null ? "" : rawText.trim();
        AiService.ModerationResult mod = aiService.moderateText(text);
        if (!mod.allowed()) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "MODERATION_REJECTED", mod.reason());
        }

        if (!rateLimiter.tryAcquire(user.getId())) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED", "Rate limit exceeded: maximum 5 messages per 10 seconds");
        }

        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "MATCH_NOT_FOUND", "Match not found"));

        ChatMessage msg = new ChatMessage();
        msg.setMatch(match);
        msg.setUser(user);
        msg.setUserName(user.getName());
        msg.setUserRole(user.getRole().name());
        msg.setText(text);
        msg.setModerated(true);
        ChatMessage saved = chatRepository.save(msg);

        ChatMessageDto dto = ChatMessageDto.from(saved);
        broadcaster.broadcast(matchId, Map.of(
                "type", "CHAT",
                "matchId", matchId,
                "message", dto
        ));
        return dto;
    }

    @Transactional(readOnly = true)
    public List<ChatMessageDto> getRecentMessages(String matchId) {
        List<ChatMessage> latest = new ArrayList<>(chatRepository.findTop50ByMatchIdOrderByCreatedAtDesc(matchId));
        Collections.reverse(latest);
        return latest.stream().map(ChatMessageDto::from).toList();
    }
}
