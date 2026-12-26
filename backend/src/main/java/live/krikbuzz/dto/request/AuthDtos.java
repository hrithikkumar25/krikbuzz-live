package live.krikbuzz.dto.request;

import live.krikbuzz.entity.User;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import live.krikbuzz.dto.response.UserDto;

public class AuthDtos {

    public record SignupRequest(
            @NotBlank(message = "Email is required")
            @Email(message = "Invalid email format")
            String email,

            @NotBlank(message = "Password is required")
            @Size(min = 6, max = 100, message = "Password must be between 6 and 100 characters")
            String password,

            @NotBlank(message = "Name is required")
            @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
            String name
    ) {}

    public record LoginRequest(
            @NotBlank(message = "Email is required")
            @Email(message = "Invalid email format")
            String email,

            @NotBlank(message = "Password is required")
            String password
    ) {}

    public record AuthResponse(
            String token,
            UserDto user
    ) {}

    public record OtpRequest(
            @NotBlank(message = "Email is required")
            @Email(message = "Invalid email format")
            String email
    ) {}

    public record OtpVerifyRequest(
            @NotBlank(message = "Email is required")
            @Email(message = "Invalid email format")
            String email,

            @NotBlank(message = "OTP is required")
            @Size(min = 6, max = 6, message = "OTP must be 6 digits")
            String otp,

            String name
    ) {}

    public record GoogleLoginRequest(
            @NotBlank(message = "Google ID token is required")
            String idToken
    ) {}
}
