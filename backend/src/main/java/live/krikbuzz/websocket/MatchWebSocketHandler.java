package live.krikbuzz.websocket;

import live.krikbuzz.entity.Delivery;

import com.fasterxml.jackson.databind.ObjectMapper;
import live.krikbuzz.dto.response.DeliveryDto;
import live.krikbuzz.service.MatchService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class MatchWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(MatchWebSocketHandler.class);

    private final MatchService matchService;
    private final ObjectMapper objectMapper;
    private final Map<String, Set<WebSocketSession>> matchSessions = new ConcurrentHashMap<>();
    private final Map<String, Long> sessionLastSeq = new ConcurrentHashMap<>();

    public MatchWebSocketHandler(MatchService matchService, ObjectMapper objectMapper) {
        this.matchService = matchService;
        this.objectMapper = objectMapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        String matchId = extractQueryParam(session.getUri(), "matchId", "demo");
        long since = parseLong(extractQueryParam(session.getUri(), "since", "0"), 0L);

        session.getAttributes().put("matchId", matchId);
        sessionLastSeq.put(session.getId(), since);

        synchronized (session) {
            try {
                List<DeliveryDto> missed = matchService.getBallsSince(matchId, since);
                long lastSent = since;
                for (DeliveryDto dto : missed) {
                    Map<String, Object> payload = Map.of(
                            "type", "ball",
                            "matchId", matchId,
                            "seq", dto.seqNo(),
                            "replay", true,
                            "delivery", dto
                    );
                    session.sendMessage(new TextMessage(objectMapper.writeValueAsString(payload)));
                    lastSent = Math.max(lastSent, dto.seqNo());
                }
                sessionLastSeq.put(session.getId(), lastSent);
                matchSessions.computeIfAbsent(matchId, k -> ConcurrentHashMap.newKeySet()).add(session);
                log.debug("WS connected session={} matchId={} since={} replayed={}", session.getId(), matchId, since, missed.size());
            } catch (Exception e) {
                log.warn("WS replay failed for session {}: {}", session.getId(), e.getMessage());
            }
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        String matchId = (String) session.getAttributes().get("matchId");
        if (matchId != null) {
            Set<WebSocketSession> sessions = matchSessions.get(matchId);
            if (sessions != null) {
                sessions.remove(session);
            }
        }
        sessionLastSeq.remove(session.getId());
    }

    public void broadcast(String matchId, Map<String, Object> event) {
        Set<WebSocketSession> sessions = matchSessions.get(matchId);
        if (sessions == null || sessions.isEmpty()) {
            return;
        }
        String json;
        try {
            json = objectMapper.writeValueAsString(event);
        } catch (Exception e) {
            log.error("Failed to serialize WS event", e);
            return;
        }

        Object seqObj = event.get("seq") != null ? event.get("seq") : event.get("seqNo");
        Long eventSeq = seqObj instanceof Number n ? n.longValue() : null;
        String type = String.valueOf(event.get("type"));

        for (WebSocketSession session : sessions) {
            if (!session.isOpen()) {
                sessions.remove(session);
                continue;
            }
            synchronized (session) {
                try {
                    if ("ball".equals(type) && eventSeq != null) {
                        long last = sessionLastSeq.getOrDefault(session.getId(), 0L);
                        if (eventSeq <= last) {
                            continue;
                        }
                        sessionLastSeq.put(session.getId(), eventSeq);
                    }
                    session.sendMessage(new TextMessage(json));
                } catch (IOException e) {
                    log.debug("Removing closed/broken WS session {}", session.getId());
                    sessions.remove(session);
                }
            }
        }
    }

    public int getConnectedCount(String matchId) {
        Set<WebSocketSession> sessions = matchSessions.get(matchId);
        return sessions == null ? 0 : sessions.size();
    }

    private static String extractQueryParam(URI uri, String key, String defaultVal) {
        if (uri == null) return defaultVal;
        String val = UriComponentsBuilder.fromUri(uri).build().getQueryParams().getFirst(key);
        return (val == null || val.isBlank()) ? defaultVal : val.trim();
    }

    private static long parseLong(String val, long fallback) {
        try {
            return Long.parseLong(val);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
