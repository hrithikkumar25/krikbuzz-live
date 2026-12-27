package live.krikbuzz.integration;

import live.krikbuzz.exception.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class EmailServiceTest {

    @Test
    void throwsServiceUnavailableWhenSmtpNotConfigured() {
        EmailService service = new EmailService(null, "", "", "", true, "noreply@krikbuzz.live");

        assertThat(service.isSmtpConfigured()).isFalse();
        assertThatThrownBy(() -> service.sendOtpEmail("fan@gmail.com", "123456", 5))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> {
                    ApiException apiEx = (ApiException) ex;
                    assertThat(apiEx.getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
                    assertThat(apiEx.getCode()).isEqualTo("SMTP_NOT_CONFIGURED");
                });
    }

    @Test
    void throwsBadGatewayOnSmtpAuthenticationFailure() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        doThrow(new MailAuthenticationException("Invalid credentials"))
                .when(mailSender).send(any(SimpleMailMessage.class));

        EmailService service = new EmailService(
                mailSender, "smtp.gmail.com", "user@gmail.com", "bad-pass", true, "user@gmail.com"
        );

        assertThatThrownBy(() -> service.sendOtpEmail("fan@gmail.com", "123456", 5))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> {
                    ApiException apiEx = (ApiException) ex;
                    assertThat(apiEx.getStatus()).isEqualTo(HttpStatus.BAD_GATEWAY);
                    assertThat(apiEx.getCode()).isEqualTo("EMAIL_DELIVERY_FAILED");
                });
    }

    @Test
    void throwsBadGatewayOnSmtpTransportFailure() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        doThrow(new MailSendException("Connection timed out"))
                .when(mailSender).send(any(SimpleMailMessage.class));

        EmailService service = new EmailService(
                mailSender, "smtp.gmail.com", "user@gmail.com", "app-pass", true, "user@gmail.com"
        );

        assertThatThrownBy(() -> service.sendOtpEmail("fan@gmail.com", "123456", 5))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> {
                    ApiException apiEx = (ApiException) ex;
                    assertThat(apiEx.getStatus()).isEqualTo(HttpStatus.BAD_GATEWAY);
                    assertThat(apiEx.getCode()).isEqualTo("EMAIL_DELIVERY_FAILED");
                });
    }

    @Test
    void sendsOtpEmailSuccessfullyWhenConfigured() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        EmailService service = new EmailService(
                mailSender, "smtp.gmail.com", "user@gmail.com", "app-pass", true, "user@gmail.com"
        );

        boolean sent = service.sendOtpEmail("fan@gmail.com", "654321", 5);
        assertThat(sent).isTrue();
        verify(mailSender).send(any(SimpleMailMessage.class));
    }
}
