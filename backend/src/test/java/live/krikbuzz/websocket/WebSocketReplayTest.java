package live.krikbuzz.websocket;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import live.krikbuzz.dto.response.DeliveryDto;
import live.krikbuzz.simulator.CricketOutcome;
import live.krikbuzz.simulator.CricketSimulatorService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class WebSocketReplayTest {

    @LocalServerPort
    private int port;

    @Autowired
    private CricketSimulatorService simulatorService;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void resetDemo() {
        simulatorService.controlSimulator("demo", "RESET");
    }

    @Test
    void reconnectReplaysMissedDeliveriesInOrderAndStreamsLiveBallEvents() throws Exception {
        // Generate 3 deliveries before WS client connects
        DeliveryDto d1 = simulatorService.stepMatch("demo", CricketOutcome.runs(1));
        DeliveryDto d2 = simulatorService.stepMatch("demo", CricketOutcome.runs(4));
        DeliveryDto d3 = simulatorService.stepMatch("demo", CricketOutcome.runs(6));

        List<Long> receivedSeqs = new ArrayList<>();
        List<String> receivedTypes = new ArrayList<>();
        CountDownLatch replayLatch = new CountDownLatch(2);
        CountDownLatch liveLatch = new CountDownLatch(3);

        StandardWebSocketClient client = new StandardWebSocketClient();
        WebSocketSession session = client.execute(new TextWebSocketHandler() {
            @Override
            protected void handleTextMessage(WebSocketSession s, TextMessage message) throws Exception {
                JsonNode node = objectMapper.readTree(message.getPayload());
                if ("ball".equals(node.path("type").asText())) {
                    assertThat(node.has("seq")).isTrue();
                    assertThat(node.path("seq").isIntegralNumber()).isTrue();
                    receivedTypes.add(node.path("type").asText());
                    receivedSeqs.add(node.path("seq").asLong());
                    replayLatch.countDown();
                    liveLatch.countDown();
                }
            }
        }, "ws://localhost:" + port + "/ws?matchId=demo&since=" + d1.seqNo()).get(5, TimeUnit.SECONDS);

        boolean replayed = replayLatch.await(5, TimeUnit.SECONDS);
        assertThat(replayed).isTrue();

        // Trigger 1 live ball after replay completes
        DeliveryDto d4 = simulatorService.stepMatch("demo", CricketOutcome.runs(2));
        boolean liveReceived = liveLatch.await(5, TimeUnit.SECONDS);
        session.close();

        assertThat(liveReceived).isTrue();
        assertThat(receivedTypes).containsExactly("ball", "ball", "ball");
        assertThat(receivedSeqs).containsExactly(d2.seqNo(), d3.seqNo(), d4.seqNo());
    }
}
