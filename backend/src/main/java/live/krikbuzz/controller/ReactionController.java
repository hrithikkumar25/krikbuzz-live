package live.krikbuzz.controller;

import live.krikbuzz.service.ReactionService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import live.krikbuzz.entity.User;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/matches/{id}/reactions")
public class ReactionController {

    private final ReactionService reactionService;

    public ReactionController(ReactionService reactionService) {
        this.reactionService = reactionService;
    }

    public record ReactRequest(long seqNo, @NotBlank String reactionType) {}

    @GetMapping
    public ReactionService.ReactionSummaryDto summary(
            @PathVariable String id,
            @RequestParam(defaultValue = "0") long seqNo
    ) {
        return reactionService.getSummary(id, seqNo);
    }

    @PostMapping
    public ReactionService.ReactionSummaryDto react(
            @PathVariable String id,
            @AuthenticationPrincipal User user,
            @Valid @RequestBody ReactRequest request
    ) {
        return reactionService.react(id, request.seqNo(), user, request.reactionType());
    }
}
