package live.krikbuzz.chat;

import live.krikbuzz.service.ChatService;

import live.krikbuzz.integration.GeminiClient;
import live.krikbuzz.exception.ApiException;
import live.krikbuzz.entity.Role;
import live.krikbuzz.entity.User;
import live.krikbuzz.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class ChatAndModerationTest {

    @Autowired
    private ChatService chatService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockBean
    private GeminiClient geminiClient;

    private User createFan(String email) {
        User u = new User();
        u.setEmail(email);
        u.setName("Chat Fan");
        u.setPasswordHash(passwordEncoder.encode("pass123"));
        u.setRole(Role.FAN);
        return userRepository.save(u);
    }

    @Test
    void rateLimitingAndModerationWorkEvenWhenGeminiUnavailable() {
        when(geminiClient.isConfigured()).thenReturn(true);
        when(geminiClient.generateText(anyString())).thenReturn(Optional.empty());

        User fan = createFan("chatfan@example.com");

        // Abusive message rejected with 422
        assertThatThrownBy(() -> chatService.postMessage("demo", fan, "You are an idiot"))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY));

        // 5 valid messages succeed within 10s
        for (int i = 1; i <= 5; i++) {
            ChatService.ChatMessageDto dto = chatService.postMessage("demo", fan, "Great shot #" + i);
            assertThat(dto.text()).contains("Great shot");
        }

        // 6th message within 10s hits rate limit 429
        assertThatThrownBy(() -> chatService.postMessage("demo", fan, "Sixth message"))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS));
    }
}
