package live.krikbuzz.controller;

import live.krikbuzz.service.ChatService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import live.krikbuzz.entity.User;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/matches/{id}/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    public record PostChatRequest(
            @NotBlank(message = "Message text is required")
            @Size(max = 500, message = "Message too long")
            String text
    ) {}

    @GetMapping
    public List<ChatService.ChatMessageDto> list(@PathVariable String id) {
        return chatService.getRecentMessages(id);
    }

    @PostMapping
    public ResponseEntity<ChatService.ChatMessageDto> post(
            @PathVariable String id,
            @AuthenticationPrincipal User user,
            @Valid @RequestBody PostChatRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(chatService.postMessage(id, user, request.text()));
    }
}
