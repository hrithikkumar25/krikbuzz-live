package live.krikbuzz.simulator;

import live.krikbuzz.entity.Innings;
import live.krikbuzz.entity.Prediction;

import live.krikbuzz.dto.response.DeliveryDto;
import live.krikbuzz.entity.Match;
import live.krikbuzz.dto.response.MatchDtos;
import live.krikbuzz.repository.MatchRepository;
import live.krikbuzz.service.MatchService;
import live.krikbuzz.dto.response.PredictionDtos;
import live.krikbuzz.service.PredictionService;
import live.krikbuzz.entity.Role;
import live.krikbuzz.entity.User;
import live.krikbuzz.repository.ChatMessageRepository;
import live.krikbuzz.repository.DeliveryRepository;
import live.krikbuzz.repository.PredictionRepository;
import live.krikbuzz.repository.UserRepository;
import live.krikbuzz.service.ChatService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

@SpringBootTest
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class CricketSimulatorTest {

    @Autowired
    private CricketSimulatorService simulatorService;

    @Autowired
    private MatchService matchService;

    @Autowired
    private MatchRepository matchRepository;

    @Autowired
    private PredictionService predictionService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ChatService chatService;

    @Autowired
    private ChatMessageRepository chatMessageRepository;

    @Autowired
    private DeliveryRepository deliveryRepository;

    @Autowired
    private PredictionRepository predictionRepository;

    @SpyBean
    private live.krikbuzz.repository.InningsRepository inningsRepository;

    @BeforeEach
    void resetDemo() {
        simulatorService.controlSimulator("demo", "RESET");
    }

    @Test
    void legalBallsWidesNoBallsWicketsAndOverCompletionWorkCorrectly() {
        // Ball 1: 4 runs (legal)
        DeliveryDto d1 = simulatorService.stepMatch("demo", CricketOutcome.runs(4));
        long baseSeq = d1.seqNo();
        assertThat(baseSeq).isGreaterThanOrEqualTo(1L);
        assertThat(d1.oversAtBall()).isEqualTo("0.1");
        assertThat(d1.scoreAtBall()).isEqualTo(4);

        // Wide: should NOT increment legal ball count
        DeliveryDto d2 = simulatorService.stepMatch("demo", CricketOutcome.wide(1));
        assertThat(d2.seqNo()).isEqualTo(baseSeq + 1);
        assertThat(d2.legalBall()).isFalse();
        assertThat(d2.oversAtBall()).isEqualTo("0.1");
        assertThat(d2.scoreAtBall()).isEqualTo(5);

        // No-ball + 2 batter runs: should NOT increment legal ball count
        DeliveryDto d3 = simulatorService.stepMatch("demo", CricketOutcome.noBall(2));
        assertThat(d3.seqNo()).isEqualTo(baseSeq + 2);
        assertThat(d3.legalBall()).isFalse();
        assertThat(d3.oversAtBall()).isEqualTo("0.1");
        assertThat(d3.scoreAtBall()).isEqualTo(8);

        // Wicket on legal ball 2
        DeliveryDto d4 = simulatorService.stepMatch("demo", CricketOutcome.wicket("BOWLED"));
        assertThat(d4.seqNo()).isEqualTo(baseSeq + 3);
        assertThat(d4.legalBall()).isTrue();
        assertThat(d4.oversAtBall()).isEqualTo("0.2");
        assertThat(d4.wicketsAtBall()).isEqualTo(1);

        // Complete the remaining 4 legal balls of over 1
        simulatorService.stepMatch("demo", CricketOutcome.runs(1));
        simulatorService.stepMatch("demo", CricketOutcome.dot());
        simulatorService.stepMatch("demo", CricketOutcome.runs(2));
        DeliveryDto overEnd = simulatorService.stepMatch("demo", CricketOutcome.runs(6));

        assertThat(overEnd.oversAtBall()).isEqualTo("1.0");
        assertThat(overEnd.scoreAtBall()).isEqualTo(17);

        MatchDtos.ScoreboardDto sb = matchService.getScoreboard("demo");
        assertThat(sb.totalRuns()).isEqualTo(17);
        assertThat(sb.wickets()).isEqualTo(1);
        assertThat(sb.overs()).isEqualTo("1.0");

        List<MatchDtos.TimelineBallDto> timeline = matchService.getTimeline("demo");
        assertThat(timeline).hasSize(8);
        assertThat(timeline.get(0).seqNo()).isEqualTo(baseSeq);
        assertThat(timeline.get(7).seqNo()).isEqualTo(baseSeq + 7);
    }

    @Test
    void demoAutoRestartsAfterCompletionKeepingSeqStrictlyIncreasingAndClearingPredictions() {
        User fan = new User();
        fan.setEmail("loopfan@example.com");
        fan.setName("Loop Fan");
        fan.setPasswordHash(passwordEncoder.encode("pass123"));
        fan.setRole(Role.FAN);
        fan = userRepository.save(fan);

        predictionService.placePrediction("demo", fan, new PredictionDtos.PlacePredictionRequest(1, 1, "6-10"));
        chatService.postMessage("demo", fan, "Keep this fan chat intact!");
        DeliveryDto beforeReset = simulatorService.stepMatch("demo", CricketOutcome.runs(4));
        long seqBeforeReset = beforeReset.seqNo();

        Match demo = matchRepository.findById("demo").orElseThrow();
        demo.setStatus("COMPLETED");
        demo.setSimulatorRunning(false);
        matchRepository.save(demo);

        // Invoke non-@Transactional runTickOnce() directly as the scheduler does
        simulatorService.runTickOnce();

        Match restarted = matchRepository.findById("demo").orElseThrow();
        assertThat(restarted.getStatus()).isEqualTo("LIVE");
        assertThat(restarted.isSimulatorRunning()).isTrue();
        assertThat(restarted.getCurrentInnings()).isEqualTo(1);

        // runTickOnce() both resets demo and bowls 1 new ball with strictly higher seqNo
        assertThat(deliveryRepository.findByMatchIdOrderBySeqNoAsc("demo")).hasSize(1);
        long firstNewSeq = deliveryRepository.findByMatchIdOrderBySeqNoAsc("demo").get(0).getSeqNo();
        assertThat(firstNewSeq).isGreaterThan(seqBeforeReset);

        // Old predictions cleared; chat & users preserved; other matches untouched
        assertThat(predictionRepository.findByMatchIdAndUserIdOrderByCreatedAtDesc("demo", fan.getId())).isEmpty();
        assertThat(chatMessageRepository.findTop50ByMatchIdOrderByCreatedAtDesc("demo")).isNotEmpty();
        assertThat(userRepository.findById(fan.getId())).isPresent();
        assertThat(matchRepository.findById("demo-result-1").orElseThrow().getStatus()).isEqualTo("COMPLETED");

        // Fan can place a new prediction for Innings 1 Over 2 after restart
        PredictionDtos.PredictionViewDto pred = predictionService.placePrediction(
                "demo", fan, new PredictionDtos.PlacePredictionRequest(1, 2, "0-5")
        );
        assertThat(pred.over()).isEqualTo(2);
    }

    @Test
    void failedResetRollsBackAtomicallyWithoutLosingDeliveriesOrPredictions() {
        User fan = new User();
        fan.setEmail("rollback@example.com");
        fan.setName("Rollback Fan");
        fan.setPasswordHash(passwordEncoder.encode("pass123"));
        fan.setRole(Role.FAN);
        fan = userRepository.save(fan);

        predictionService.placePrediction("demo", fan, new PredictionDtos.PlacePredictionRequest(1, 1, "6-10"));
        simulatorService.stepMatch("demo", CricketOutcome.runs(4));

        assertThat(deliveryRepository.findByMatchIdOrderBySeqNoAsc("demo")).hasSize(1);
        assertThat(predictionRepository.findByMatchIdAndUserIdOrderByCreatedAtDesc("demo", fan.getId())).hasSize(1);

        doThrow(new RuntimeException("Simulated DB failure during reset"))
                .when(inningsRepository).save(any());

        assertThatThrownBy(() -> simulatorService.controlSimulator("demo", "RESET"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Simulated DB failure");

        // Transaction rolled back completely: deliveries and predictions remain intact
        assertThat(deliveryRepository.findByMatchIdOrderBySeqNoAsc("demo")).hasSize(1);
        assertThat(predictionRepository.findByMatchIdAndUserIdOrderByCreatedAtDesc("demo", fan.getId())).hasSize(1);
    }
}
