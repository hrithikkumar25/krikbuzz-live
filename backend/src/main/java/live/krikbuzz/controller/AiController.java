package live.krikbuzz.controller;

import live.krikbuzz.service.AiService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/matches/{id}")
public class AiController {

    private final AiService aiService;

    public AiController(AiService aiService) {
        this.aiService = aiService;
    }

    public record AskRequest(@NotBlank(message = "Question is required") String question) {}

    @PostMapping("/ask")
    public AiService.AskResponse askMatch(
            @PathVariable String id,
            @Valid @RequestBody AskRequest request
    ) {
        return aiService.askMatch(id, request.question());
    }

    @GetMapping("/insights")
    public AiService.MatchInsightsDto insights(@PathVariable String id) {
        return aiService.getMatchInsights(id);
    }
}
