package live.krikbuzz.controller;

import live.krikbuzz.integration.GeminiClient;
import live.krikbuzz.repository.ChatMessageRepository;
import live.krikbuzz.repository.DeliveryRepository;
import live.krikbuzz.dto.response.MatchDtos;
import live.krikbuzz.service.MatchService;
import live.krikbuzz.repository.PredictionRepository;
import live.krikbuzz.repository.UserRepository;
import live.krikbuzz.websocket.MatchEventBroadcaster;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final MatchService matchService;
    private final MatchEventBroadcaster broadcaster;
    private final UserRepository userRepository;
    private final DeliveryRepository deliveryRepository;
    private final PredictionRepository predictionRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final GeminiClient geminiClient;

    public AdminController(
            MatchService matchService,
            MatchEventBroadcaster broadcaster,
            UserRepository userRepository,
            DeliveryRepository deliveryRepository,
            PredictionRepository predictionRepository,
            ChatMessageRepository chatMessageRepository,
            GeminiClient geminiClient
    ) {
        this.matchService = matchService;
        this.broadcaster = broadcaster;
        this.userRepository = userRepository;
        this.deliveryRepository = deliveryRepository;
        this.predictionRepository = predictionRepository;
        this.chatMessageRepository = chatMessageRepository;
        this.geminiClient = geminiClient;
    }

    public record AdminOverviewDto(
            long totalUsers,
            long totalDeliveries,
            long totalPredictions,
            long totalChatMessages,
            int demoConnectedFans,
            boolean aiConfigured,
            List<MatchDtos.MatchSummaryDto> matches
    ) {}

    @GetMapping("/overview")
    public AdminOverviewDto overview() {
        return new AdminOverviewDto(
                userRepository.count(),
                deliveryRepository.count(),
                predictionRepository.count(),
                chatMessageRepository.count(),
                broadcaster.getConnectedCount("demo"),
                geminiClient.isConfigured(),
                matchService.listMatches()
        );
    }
}
