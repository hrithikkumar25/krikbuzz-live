package live.krikbuzz.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import live.krikbuzz.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Component
public class NeonAuthClient {

    public record NeonUser(String email, String name) {}

    private final String neonAuthUrl;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public NeonAuthClient(
            @Value("${krikbuzz.neon-auth.url:}") String neonAuthUrl,
            ObjectMapper objectMapper
    ) {
        this.neonAuthUrl = neonAuthUrl == null ? "" : neonAuthUrl.replaceAll("/+$", "");
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(6))
                .build();
    }

    public NeonUser verifySession(String token) {
        if (neonAuthUrl.isBlank()) {
            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "NEON_AUTH_UNCONFIGURED",
                    "Neon Auth URL is not configured on the server."
            );
        }

        String trimmed = token == null ? "" : token.trim();
        if (trimmed.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_NEON_TOKEN", "Missing Neon Auth session token.");
        }

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(neonAuthUrl + "/get-session"))
                    .timeout(Duration.ofSeconds(6))
                    .header("Accept", "application/json")
                    .header("Authorization", "Bearer " + trimmed)
                    .header("Cookie", "__Secure-better-auth.session_token=" + trimmed + "; better-auth.session_token=" + trimmed)
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_NEON_SESSION", "Neon Auth session is invalid or expired.");
            }

            JsonNode root = objectMapper.readTree(response.body());
            JsonNode userNode = root.path("user");
            String email = userNode.path("email").asText("").trim();
            if (email.isBlank()) {
                throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_NEON_SESSION", "Neon Auth session has no verified user email.");
            }
            String name = userNode.path("name").asText("").trim();
            if (name.isBlank()) {
                name = email.substring(0, email.indexOf('@'));
            }
            return new NeonUser(email, name);
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "NEON_AUTH_ERROR", "Failed to verify Neon Auth session.");
        }
    }
}
