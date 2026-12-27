package live.krikbuzz.auth;

import live.krikbuzz.entity.Role;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import live.krikbuzz.entity.OtpToken;
import live.krikbuzz.entity.User;
import live.krikbuzz.exception.ApiException;
import live.krikbuzz.integration.EmailService;
import live.krikbuzz.repository.OtpTokenRepository;
import live.krikbuzz.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthAndSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private OtpTokenRepository otpTokenRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockBean
    private EmailService emailService;

    @Test
    void healthEndpointReturnsOk() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"));
    }

    @Test
    void signupHashesPasswordAndEnforcesRoleBasedAccess() throws Exception {
        String email = "fan.security@example.com";
        String signupJson = """
                {"email":"%s","password":"password123","name":"Fan Security"}
                """.formatted(email);

        MvcResult signupRes = mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(signupJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.role").value("FAN"))
                .andReturn();

        User saved = userRepository.findByEmailIgnoreCase(email).orElseThrow();
        assertThat(saved.getPasswordHash()).isNotEqualTo("password123");
        assertThat(passwordEncoder.matches("password123", saved.getPasswordHash())).isTrue();

        JsonNode signupNode = objectMapper.readTree(signupRes.getResponse().getContentAsString());
        String fanToken = signupNode.get("token").asText();

        // FAN must be forbidden from admin simulator and admin overview
        mockMvc.perform(post("/api/matches/demo/simulate")
                        .header("Authorization", "Bearer " + fanToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"STEP\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/overview")
                        .header("Authorization", "Bearer " + fanToken))
                .andExpect(status().isForbidden());

        // Login as bootstrapped ADMIN
        String adminLoginJson = """
                {"email":"admin@test.krikbuzz.live","password":"TestAdminPassword123!"}
                """;
        MvcResult adminRes = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(adminLoginJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("ADMIN"))
                .andReturn();

        String adminToken = objectMapper.readTree(adminRes.getResponse().getContentAsString()).get("token").asText();

        mockMvc.perform(get("/api/admin/overview")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matches").isArray());

        // Duplicate email signup must be rejected with 409 Conflict
        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(signupJson))
                .andExpect(status().isConflict());

        // Invalid JWT must be rejected on protected endpoints with 401 Unauthorized
        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void emailOtpSupportsCooldownAttemptLimitsAndPasswordlessJwtLogin() throws Exception {
        ArgumentCaptor<String> otpCaptor = ArgumentCaptor.forClass(String.class);
        when(emailService.sendOtpEmail(anyString(), otpCaptor.capture(), anyInt())).thenReturn(true);

        String otpEmail = "otp.fan@example.com";
        String reqBody = "{\"email\":\"%s\"}".formatted(otpEmail);

        // Request OTP
        mockMvc.perform(post("/api/auth/otp/request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reqBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("sent"))
                .andExpect(jsonPath("$.delivery").value("EMAIL"));

        String sentOtp = otpCaptor.getValue();
        assertThat(sentOtp).matches("\\d{6}");

        // Immediate resend blocked by 30s cooldown (429)
        mockMvc.perform(post("/api/auth/otp/request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reqBody))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.error").value("OTP_COOLDOWN"));

        // 4 failed attempts return 401; 5th failed attempt locks out with 401/429 and marks used
        for (int i = 1; i <= 5; i++) {
            mockMvc.perform(post("/api/auth/otp/verify")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"%s\",\"otp\":\"000000\"}".formatted(otpEmail)))
                    .andExpect(status().isUnauthorized());
        }
        // Further attempt after max attempts returns 401 OTP_NOT_FOUND (locked/used)
        mockMvc.perform(post("/api/auth/otp/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"otp\":\"%s\"}".formatted(otpEmail, sentOtp)))
                .andExpect(status().isUnauthorized());

        // Fresh email succeeds and provisions FAN role + JWT
        String freshEmail = "fresh.otp@example.com";
        mockMvc.perform(post("/api/auth/otp/request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\"}".formatted(freshEmail)))
                .andExpect(status().isOk());

        String freshOtp = otpCaptor.getAllValues().get(otpCaptor.getAllValues().size() - 1);
        mockMvc.perform(post("/api/auth/otp/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"otp\":\"%s\"}".formatted(freshEmail, freshOtp)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value(freshEmail))
                .andExpect(jsonPath("$.user.role").value("FAN"));
    }

    @Test
    void emailOtpReportsDeliveryFailureAndRejectsExpiredOtp() throws Exception {
        String failedEmail = "failed.smtp@example.com";
        when(emailService.sendOtpEmail(eq(failedEmail), anyString(), anyInt()))
                .thenThrow(new ApiException(HttpStatus.BAD_GATEWAY, "EMAIL_DELIVERY_FAILED", "Email delivery failed: SMTP authentication failed."));

        mockMvc.perform(post("/api/auth/otp/request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\"}".formatted(failedEmail)))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.error").value("EMAIL_DELIVERY_FAILED"));

        // Failed email delivery must roll back token so user is not stuck in cooldown
        assertThat(otpTokenRepository.findTopByEmailIgnoreCaseOrderByCreatedAtDesc(failedEmail)).isEmpty();

        // Expired OTP must be rejected with 401 OTP_EXPIRED
        String expiredEmail = "expired.otp@example.com";
        OtpToken expired = new OtpToken();
        expired.setEmail(expiredEmail);
        expired.setOtpHash(passwordEncoder.encode("123456"));
        expired.setExpiresAt(java.time.Instant.now().minusSeconds(60));
        expired.setUsed(false);
        otpTokenRepository.save(expired);

        mockMvc.perform(post("/api/auth/otp/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"otp\":\"123456\"}".formatted(expiredEmail)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("OTP_EXPIRED"));
    }
}
