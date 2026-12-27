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
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

@Component
public class NeonAuthClient {

    public record NeonUser(String email, String name) {}

    // ASN.1 DER SubjectPublicKeyInfo header for Ed25519 (32-byte raw key follows)
    private static final byte[] ED25519_X509_PREFIX = new byte[]{
            0x30, 0x2a, 0x30, 0x05, 0x06, 0x03, 0x2b, 0x65, 0x70, 0x03, 0x21, 0x00
    };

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
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_NEON_TOKEN", "Missing Neon Auth token.");
        }

        if (trimmed.chars().filter(ch -> ch == '.').count() == 2) {
            return verifyJwtWithJwks(trimmed);
        }
        return verifyViaGetSession(trimmed);
    }

    private NeonUser verifyJwtWithJwks(String jwt) {
        try {
            String[] parts = jwt.split("\\.");
            if (parts.length != 3) {
                throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_NEON_TOKEN", "Malformed Neon Auth JWT.");
            }

            Base64.Decoder urlDecoder = Base64.getUrlDecoder();
            JsonNode header = objectMapper.readTree(urlDecoder.decode(parts[0]));
            JsonNode payload = objectMapper.readTree(urlDecoder.decode(parts[1]));
            byte[] signatureBytes = urlDecoder.decode(parts[2]);

            String kid = header.path("kid").asText("");
            String alg = header.path("alg").asText("");
            if (!"EdDSA".equalsIgnoreCase(alg)) {
                throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_NEON_TOKEN", "Unsupported Neon Auth JWT algorithm.");
            }

            PublicKey publicKey = fetchEd25519PublicKey(kid);
            Signature verifier = Signature.getInstance("Ed25519");
            verifier.initVerify(publicKey);
            verifier.update((parts[0] + "." + parts[1]).getBytes(StandardCharsets.UTF_8));
            if (!verifier.verify(signatureBytes)) {
                throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_NEON_TOKEN", "Invalid Neon Auth JWT signature.");
            }

            long exp = payload.path("exp").asLong(0);
            if (exp > 0 && Instant.ofEpochSecond(exp).isBefore(Instant.now())) {
                throw new ApiException(HttpStatus.UNAUTHORIZED, "EXPIRED_NEON_TOKEN", "Neon Auth JWT has expired.");
            }

            return extractUser(payload);
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_NEON_TOKEN", "Failed to verify Neon Auth JWT.");
        }
    }

    private PublicKey fetchEd25519PublicKey(String kid) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(neonAuthUrl + "/.well-known/jwks.json"))
                .timeout(Duration.ofSeconds(6))
                .header("Accept", "application/json")
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "NEON_AUTH_ERROR", "Failed to fetch Neon Auth JWKS.");
        }

        JsonNode keys = objectMapper.readTree(response.body()).path("keys");
        JsonNode matched = null;
        for (JsonNode key : keys) {
            if ("OKP".equalsIgnoreCase(key.path("kty").asText())
                    && "Ed25519".equalsIgnoreCase(key.path("crv").asText())) {
                if (kid.isBlank() || kid.equals(key.path("kid").asText())) {
                    matched = key;
                    break;
                }
            }
        }
        if (matched == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_NEON_TOKEN", "No matching Neon Auth signing key found.");
        }

        byte[] rawX = Base64.getUrlDecoder().decode(matched.path("x").asText());
        byte[] der = new byte[ED25519_X509_PREFIX.length + rawX.length];
        System.arraycopy(ED25519_X509_PREFIX, 0, der, 0, ED25519_X509_PREFIX.length);
        System.arraycopy(rawX, 0, der, ED25519_X509_PREFIX.length, rawX.length);

        return KeyFactory.getInstance("Ed25519").generatePublic(new X509EncodedKeySpec(der));
    }

    private NeonUser verifyViaGetSession(String sessionToken) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(neonAuthUrl + "/get-session"))
                    .timeout(Duration.ofSeconds(6))
                    .header("Accept", "application/json")
                    .header("Authorization", "Bearer " + sessionToken)
                    .header("Cookie", "__Secure-better-auth.session_token=" + sessionToken + "; better-auth.session_token=" + sessionToken)
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_NEON_SESSION", "Neon Auth session is invalid or expired.");
            }

            JsonNode root = objectMapper.readTree(response.body());
            return extractUser(root.path("user"));
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "NEON_AUTH_ERROR", "Failed to verify Neon Auth session.");
        }
    }

    private NeonUser extractUser(JsonNode userNode) {
        String email = userNode.path("email").asText("").trim();
        if (email.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_NEON_SESSION", "Neon Auth session has no verified user email.");
        }
        String name = userNode.path("name").asText("").trim();
        if (name.isBlank()) {
            name = email.substring(0, email.indexOf('@'));
        }
        return new NeonUser(email, name);
    }
}
