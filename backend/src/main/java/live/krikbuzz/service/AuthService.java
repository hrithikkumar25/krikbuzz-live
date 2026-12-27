package live.krikbuzz.service;

import live.krikbuzz.dto.request.AuthDtos;
import live.krikbuzz.dto.response.UserDto;
import live.krikbuzz.entity.Role;
import live.krikbuzz.entity.User;
import live.krikbuzz.exception.ApiException;
import live.krikbuzz.integration.NeonAuthClient;
import live.krikbuzz.repository.UserRepository;
import live.krikbuzz.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final NeonAuthClient neonAuthClient;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            NeonAuthClient neonAuthClient
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.neonAuthClient = neonAuthClient;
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
    public AuthDtos.AuthResponse loginWithNeon(AuthDtos.NeonAuthRequest request) {
        NeonAuthClient.NeonUser neonUser = neonAuthClient.verifySession(request.token());
        String normalizedEmail = neonUser.email().trim().toLowerCase();

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail).orElseGet(() -> {
            User u = new User();
            u.setEmail(normalizedEmail);
            u.setName(neonUser.name());
            u.setPasswordHash(passwordEncoder.encode(UUID.randomUUID().toString()));
            u.setRole(Role.FAN);
            return userRepository.save(u);
        });

        String jwt = jwtService.generateToken(user);
        return new AuthDtos.AuthResponse(jwt, UserDto.from(user));
    }
}
