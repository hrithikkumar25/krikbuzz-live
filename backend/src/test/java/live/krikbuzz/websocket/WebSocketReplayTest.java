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
    void reconnectReplaysMissedDeliveriesInOrder() throws Exception {
        // Generate 3 deliveries before WS client connects
        DeliveryDto d1 = simulatorService.stepMatch("demo", CricketOutcome.runs(1));
        DeliveryDto d2 = simulatorService.stepMatch("demo", CricketOutcome.runs(4));
        DeliveryDto d3 = simulatorService.stepMatch("demo", CricketOutcome.runs(6));

        List<Long> receivedSeqs = new ArrayList<>();
        CountDownLatch latch = new CountDownLatch(2);

        StandardWebSocketClient client = new StandardWebSocketClient();
        WebSocketSession session = client.execute(new TextWebSocketHandler() {
            @Override
            protected void handleTextMessage(WebSocketSession s, TextMessage message) throws Exception {
                JsonNode node = objectMapper.readTree(message.getPayload());
                if ("BALL".equals(node.path("type").asText())) {
                    receivedSeqs.add(node.path("seqNo").asLong());
                    latch.countDown();
                }
            }
        }, "ws://localhost:" + port + "/ws?matchId=demo&since=" + d1.seqNo()).get(5, TimeUnit.SECONDS);

        boolean completed = latch.await(5, TimeUnit.SECONDS);
        session.close();

        assertThat(completed).isTrue();
        assertThat(receivedSeqs).containsExactly(d2.seqNo(), d3.seqNo());
    }
}
