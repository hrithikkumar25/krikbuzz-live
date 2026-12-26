package live.krikbuzz.prediction;

import live.krikbuzz.dto.response.PredictionDtos;
import live.krikbuzz.entity.Prediction;
import live.krikbuzz.service.PredictionService;

import live.krikbuzz.exception.ApiException;
import live.krikbuzz.service.LeaderboardService;
import live.krikbuzz.simulator.CricketOutcome;
import live.krikbuzz.simulator.CricketSimulatorService;
import live.krikbuzz.entity.Role;
import live.krikbuzz.entity.User;
import live.krikbuzz.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class PredictionServiceTest {

    @Autowired
    private PredictionService predictionService;

    @Autowired
    private CricketSimulatorService simulatorService;

    @Autowired
    private LeaderboardService leaderboardService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @org.junit.jupiter.api.BeforeEach
    void resetDemo() {
        simulatorService.controlSimulator("demo", "RESET");
    }

    private User createFan(String email, String name) {
        User u = new User();
        u.setEmail(email);
        u.setName(name);
        u.setPasswordHash(passwordEncoder.encode("pass123"));
        u.setRole(Role.FAN);
        return userRepository.save(u);
    }

    @Test
    void predictionLockingDuplicatePreventionAndScoringWork() {
        User fan1 = createFan("pred1@example.com", "Predictor One");
        User fan2 = createFan("pred2@example.com", "Predictor Two");

        // Before over 1 starts, both predict over 1
        predictionService.placePrediction("demo", fan1, new PredictionDtos.PlacePredictionRequest(1, 1, "6-10"));
        predictionService.placePrediction("demo", fan2, new PredictionDtos.PlacePredictionRequest(1, 1, "0-5"));

        // Duplicate prediction for same user/over must fail
        assertThatThrownBy(() -> predictionService.placePrediction(
                "demo", fan1, new PredictionDtos.PlacePredictionRequest(1, 1, "11+")))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("already predicted");

        // Bowl 1 ball of over 1 -> over 1 is now locked for new users
        simulatorService.stepMatch("demo", CricketOutcome.runs(2));
        User fan3 = createFan("pred3@example.com", "Late Fan");
        assertThatThrownBy(() -> predictionService.placePrediction(
                "demo", fan3, new PredictionDtos.PlacePredictionRequest(1, 1, "6-10")))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("locked");

        // Complete over 1 with total 8 runs (2 + 1 + 1 + 2 + 1 + 1 = 8 -> bucket "6-10")
        simulatorService.stepMatch("demo", CricketOutcome.runs(1));
        simulatorService.stepMatch("demo", CricketOutcome.runs(1));
        simulatorService.stepMatch("demo", CricketOutcome.runs(2));
        simulatorService.stepMatch("demo", CricketOutcome.runs(1));
        simulatorService.stepMatch("demo", CricketOutcome.runs(1));

        List<LeaderboardService.LeaderboardEntryDto> board = leaderboardService.getMatchLeaderboard("demo");
        assertThat(board).hasSize(2);
        assertThat(board.get(0).userId()).isEqualTo(fan1.getId());
        assertThat(board.get(0).totalPoints()).isEqualTo(10); // Exact: 6-10
        assertThat(board.get(1).userId()).isEqualTo(fan2.getId());
        assertThat(board.get(1).totalPoints()).isEqualTo(3);  // Adjacent: 0-5 vs 6-10
    }
}
