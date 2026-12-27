package live.krikbuzz.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import live.krikbuzz.entity.User;
import live.krikbuzz.integration.NeonAuthClient;
import live.krikbuzz.repository.UserRepository;
import org.junit.jupiter.api.Test;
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
    private PasswordEncoder passwordEncoder;

    @MockBean
    private NeonAuthClient neonAuthClient;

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
    void neonAuthCreatesAndSignsInFanUser() throws Exception {
        String googleEmail = "google.fan@example.com";
        when(neonAuthClient.verifySession("valid-neon-session-token"))
                .thenReturn(new NeonAuthClient.NeonUser(googleEmail, "Google Fan"));

        mockMvc.perform(post("/api/auth/neon")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"valid-neon-session-token\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value(googleEmail))
                .andExpect(jsonPath("$.user.name").value("Google Fan"))
                .andExpect(jsonPath("$.user.role").value("FAN"));

        assertThat(userRepository.findByEmailIgnoreCase(googleEmail)).isPresent();
    }
}
