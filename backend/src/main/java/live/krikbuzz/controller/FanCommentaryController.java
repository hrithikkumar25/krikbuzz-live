package live.krikbuzz.controller;

import live.krikbuzz.service.FanCommentaryService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import live.krikbuzz.entity.User;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/matches/{id}/commentary")
public class FanCommentaryController {

    private final FanCommentaryService service;

    public FanCommentaryController(FanCommentaryService service) {
        this.service = service;
    }

    public record SubmitCommentaryRequest(
            @Min(1) int overNumber,
            @NotBlank @Size(max = 300) String text
    ) {}

    @GetMapping
    public List<FanCommentaryService.FanCommentaryDto> list(
            @PathVariable String id,
            @RequestParam(required = false) Integer overNumber
    ) {
        return service.list(id, overNumber);
    }

    @PostMapping
    public ResponseEntity<FanCommentaryService.FanCommentaryDto> submit(
            @PathVariable String id,
            @AuthenticationPrincipal User user,
            @Valid @RequestBody SubmitCommentaryRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.submit(id, user, request.overNumber(), request.text()));
    }

    @PostMapping("/{commentaryId}/vote")
    public FanCommentaryService.FanCommentaryDto vote(
            @PathVariable String id,
            @PathVariable Long commentaryId,
            @AuthenticationPrincipal User user
    ) {
        return service.vote(id, commentaryId, user);
    }
}
