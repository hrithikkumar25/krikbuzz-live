package live.krikbuzz.service;

import live.krikbuzz.dto.request.AuthDtos;
import live.krikbuzz.entity.OtpToken;
import live.krikbuzz.repository.OtpTokenRepository;
import live.krikbuzz.security.JwtService;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import live.krikbuzz.exception.ApiException;
import live.krikbuzz.entity.Role;
import live.krikbuzz.entity.User;
import live.krikbuzz.dto.response.UserDto;
import live.krikbuzz.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final OtpTokenRepository otpTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final ObjectMapper objectMapper;
    private final String googleClientId;
    private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    public AuthService(
            UserRepository userRepository,
            OtpTokenRepository otpTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            ObjectMapper objectMapper,
            @Value("${krikbuzz.google.client-id:}") String googleClientId
    ) {
        this.userRepository = userRepository;
        this.otpTokenRepository = otpTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.objectMapper = objectMapper;
        this.googleClientId = googleClientId != null ? googleClientId.trim() : "";
    }

    @Transactional
    public AuthDtos.AuthResponse signup(AuthDtos.SignupRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ApiException(HttpStatus.CONFLICT, "EMAIL_EXISTS", "An account with this email already exists");
        }

        User user = new User();
        user.setEmail(normalizedEmail);
        user.setName(request.name().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.FAN);

        User saved = userRepository.save(user);
        String token = jwtService.generateToken(saved);
        return new AuthDtos.AuthResponse(token, UserDto.from(saved));
    }

    @Transactional(readOnly = true)
    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid email or password");
        }

        String token = jwtService.generateToken(user);
        return new AuthDtos.AuthResponse(token, UserDto.from(user));
    }

    @Transactional
    public Map<String, Object> requestOtp(AuthDtos.OtpRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        String code = String.format("%06d", RANDOM.nextInt(1_000_000));

        OtpToken token = new OtpToken();
        token.setEmail(normalizedEmail);
        token.setOtpHash(passwordEncoder.encode(code));
        token.setExpiresAt(Instant.now().plusSeconds(300));
        token.setUsed(false);
        otpTokenRepository.save(token);

        log.info("OTP generated for {} -> {} (expires in 5 minutes)", normalizedEmail, code);
        return Map.of(
                "status", "sent",
                "message", "6-digit OTP generated (check backend console log if SMTP is not configured)",
                "expiresInSeconds", 300
        );
    }

    @Transactional
    public AuthDtos.AuthResponse verifyOtp(AuthDtos.OtpVerifyRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        OtpToken otpToken = otpTokenRepository
                .findTopByEmailIgnoreCaseAndUsedFalseOrderByCreatedAtDesc(normalizedEmail)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "OTP_NOT_FOUND", "No active OTP found for this email"));

        if (otpToken.getExpiresAt().isBefore(Instant.now())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "OTP_EXPIRED", "OTP has expired. Please request a new one.");
        }
        if (!passwordEncoder.matches(request.otp().trim(), otpToken.getOtpHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_OTP", "Invalid OTP code");
        }

        otpToken.setUsed(true);
        otpTokenRepository.save(otpToken);

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail).orElseGet(() -> {
            User u = new User();
            u.setEmail(normalizedEmail);
            String fallbackName = normalizedEmail.substring(0, normalizedEmail.indexOf('@'));
            u.setName((request.name() != null && !request.name().isBlank()) ? request.name().trim() : fallbackName);
            u.setPasswordHash(passwordEncoder.encode(UUID.randomUUID().toString()));
            u.setRole(Role.FAN);
            return userRepository.save(u);
        });

        String jwt = jwtService.generateToken(user);
        return new AuthDtos.AuthResponse(jwt, UserDto.from(user));
    }

    @Transactional
    public AuthDtos.AuthResponse loginWithGoogle(AuthDtos.GoogleLoginRequest request) {
        try {
            String url = "https://oauth2.googleapis.com/tokeninfo?id_token="
                    + URLEncoder.encode(request.idToken(), StandardCharsets.UTF_8);
            HttpRequest httpReq = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(5))
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(httpReq, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new ApiException(HttpStatus.UNAUTHORIZED, "GOOGLE_TOKEN_INVALID", "Invalid Google ID token");
            }
            JsonNode root = objectMapper.readTree(response.body());
            String email = root.path("email").asText("").trim().toLowerCase();
            boolean emailVerified = "true".equalsIgnoreCase(root.path("email_verified").asText(""));
            String aud = root.path("aud").asText("");
            String name = root.path("name").asText("Google Fan").trim();

            if (email.isEmpty() || !emailVerified) {
                throw new ApiException(HttpStatus.UNAUTHORIZED, "GOOGLE_EMAIL_UNVERIFIED", "Google email is not verified");
            }
            if (!googleClientId.isEmpty() && !googleClientId.equals(aud)) {
                throw new ApiException(HttpStatus.UNAUTHORIZED, "GOOGLE_AUDIENCE_MISMATCH", "Google token audience mismatch");
            }

            User user = userRepository.findByEmailIgnoreCase(email).orElseGet(() -> {
                User u = new User();
                u.setEmail(email);
                u.setName(name.isEmpty() ? "Google Fan" : name);
                u.setPasswordHash(passwordEncoder.encode(UUID.randomUUID().toString()));
                u.setRole(Role.FAN);
                return userRepository.save(u);
            });

            String jwt = jwtService.generateToken(user);
            return new AuthDtos.AuthResponse(jwt, UserDto.from(user));
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "GOOGLE_VERIFY_FAILED", "Could not verify Google token");
        }
    }
}
