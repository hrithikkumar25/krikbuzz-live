package live.krikbuzz.service;

import live.krikbuzz.dto.request.AuthDtos;
import live.krikbuzz.dto.response.UserDto;
import live.krikbuzz.entity.OtpToken;
import live.krikbuzz.entity.Role;
import live.krikbuzz.entity.User;
import live.krikbuzz.exception.ApiException;
import live.krikbuzz.integration.EmailService;
import live.krikbuzz.repository.OtpTokenRepository;
import live.krikbuzz.repository.UserRepository;
import live.krikbuzz.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
public class AuthService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final OtpTokenRepository otpTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final EmailService emailService;
    private final long expirySeconds;
    private final long cooldownSeconds;
    private final int maxAttempts;

    public AuthService(
            UserRepository userRepository,
            OtpTokenRepository otpTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            EmailService emailService,
            @Value("${krikbuzz.otp.expiry-seconds:300}") long expirySeconds,
            @Value("${krikbuzz.otp.cooldown-seconds:30}") long cooldownSeconds,
            @Value("${krikbuzz.otp.max-attempts:5}") int maxAttempts
    ) {
        this.userRepository = userRepository;
        this.otpTokenRepository = otpTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.emailService = emailService;
        this.expirySeconds = expirySeconds;
        this.cooldownSeconds = cooldownSeconds;
        this.maxAttempts = maxAttempts;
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

        otpTokenRepository.findTopByEmailIgnoreCaseOrderByCreatedAtDesc(normalizedEmail).ifPresent(latest -> {
            Instant allowedAt = latest.getCreatedAt().plusSeconds(cooldownSeconds);
            if (allowedAt.isAfter(Instant.now())) {
                long waitSeconds = Math.max(1, allowedAt.getEpochSecond() - Instant.now().getEpochSecond());
                throw new ApiException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "OTP_COOLDOWN",
                        "Please wait " + waitSeconds + "s before requesting another OTP."
                );
            }
        });

        String code = String.format("%06d", RANDOM.nextInt(1_000_000));

        OtpToken token = new OtpToken();
        token.setEmail(normalizedEmail);
        token.setOtpHash(passwordEncoder.encode(code));
        token.setExpiresAt(Instant.now().plusSeconds(expirySeconds));
        token.setUsed(false);
        token.setAttempts(0);
        otpTokenRepository.save(token);

        boolean emailed = emailService.sendOtpEmail(normalizedEmail, code, (int) Math.max(1, expirySeconds / 60));
        if (!emailed) {
            throw new ApiException(
                    HttpStatus.BAD_GATEWAY,
                    "EMAIL_DELIVERY_FAILED",
                    "Email delivery failed. Please try again later."
            );
        }

        return Map.of(
                "status", "sent",
                "delivery", "EMAIL",
                "message", "OTP sent successfully.",
                "expiresInSeconds", expirySeconds,
                "cooldownSeconds", cooldownSeconds
        );
    }

    @Transactional(noRollbackFor = ApiException.class)
    public AuthDtos.AuthResponse verifyOtp(AuthDtos.OtpVerifyRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        OtpToken otpToken = otpTokenRepository
                .findTopByEmailIgnoreCaseAndUsedFalseOrderByCreatedAtDesc(normalizedEmail)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "OTP_NOT_FOUND", "No active OTP found for this email"));

        if (otpToken.getExpiresAt().isBefore(Instant.now())) {
            otpToken.setUsed(true);
            otpTokenRepository.save(otpToken);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "OTP_EXPIRED", "OTP has expired. Please request a new one.");
        }

        if (otpToken.getAttempts() >= maxAttempts) {
            otpToken.setUsed(true);
            otpTokenRepository.save(otpToken);
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "OTP_MAX_ATTEMPTS", "Maximum OTP attempts exceeded. Please request a new OTP.");
        }

        if (!passwordEncoder.matches(request.otp().trim(), otpToken.getOtpHash())) {
            int nextAttempts = otpToken.getAttempts() + 1;
            otpToken.setAttempts(nextAttempts);
            if (nextAttempts >= maxAttempts) {
                otpToken.setUsed(true);
            }
            otpTokenRepository.save(otpToken);
            int remaining = Math.max(0, maxAttempts - nextAttempts);
            throw new ApiException(
                    HttpStatus.UNAUTHORIZED,
                    "INVALID_OTP",
                    remaining > 0
                            ? "Invalid OTP code. " + remaining + " attempt(s) remaining."
                            : "Maximum OTP attempts exceeded. Please request a new OTP."
            );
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
}
