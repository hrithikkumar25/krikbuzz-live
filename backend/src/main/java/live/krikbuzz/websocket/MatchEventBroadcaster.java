package live.krikbuzz.websocket;

import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class MatchEventBroadcaster {

    private final MatchWebSocketHandler webSocketHandler;

    public MatchEventBroadcaster(MatchWebSocketHandler webSocketHandler) {
        this.webSocketHandler = webSocketHandler;
    }

    public void broadcast(String matchId, Map<String, Object> event) {
        webSocketHandler.broadcast(matchId, event);
    }

    public int getConnectedCount(String matchId) {
        return webSocketHandler.getConnectedCount(matchId);
    }
}
