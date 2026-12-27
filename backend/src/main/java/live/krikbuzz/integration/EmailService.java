package live.krikbuzz.integration;

import live.krikbuzz.exception.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;
    private final String smtpHost;
    private final String smtpUsername;
    private final String smtpPassword;
    private final boolean smtpAuth;
    private final String fromEmail;

    public EmailService(
            @Autowired(required = false) JavaMailSender mailSender,
            @Value("${spring.mail.host:}") String smtpHost,
            @Value("${spring.mail.username:}") String smtpUsername,
            @Value("${spring.mail.password:}") String smtpPassword,
            @Value("${spring.mail.properties.mail.smtp.auth:true}") boolean smtpAuth,
            @Value("${krikbuzz.otp.from-email:noreply@krikbuzz.live}") String fromEmail
    ) {
        this.mailSender = mailSender;
        this.smtpHost = smtpHost != null ? smtpHost.trim() : "";
        this.smtpUsername = smtpUsername != null ? smtpUsername.trim() : "";
        this.smtpPassword = smtpPassword != null ? smtpPassword.trim() : "";
        this.smtpAuth = smtpAuth;
        String resolvedFrom = fromEmail != null ? fromEmail.trim() : "";
        this.fromEmail = resolvedFrom.isEmpty() ? this.smtpUsername : resolvedFrom;
    }

    public boolean isSmtpConfigured() {
        if (mailSender == null || smtpHost.isEmpty()) {
            return false;
        }
        if (smtpAuth && (smtpUsername.isEmpty() || smtpPassword.isEmpty())) {
            return false;
        }
        return true;
    }

    public boolean sendOtpEmail(String toEmail, String otpCode, int expiryMinutes) {
        if (!isSmtpConfigured()) {
            log.warn("SMTP is not configured; cannot dispatch OTP email to {}", toEmail);
            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "SMTP_NOT_CONFIGURED",
                    "Email delivery failed: SMTP is not configured. Set SMTP_HOST, SMTP_PORT, SMTP_USERNAME, SMTP_PASSWORD, and MAIL_FROM."
            );
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(toEmail);
            message.setSubject("Krikbuzz Live — Your One-Time Login Code");
            message.setText(
                    "Your Krikbuzz Live verification code is: " + otpCode + "\n\n"
                    + "This code expires in " + expiryMinutes + " minutes.\n"
                    + "If you did not request this code, you can safely ignore this email."
            );
            mailSender.send(message);
            log.info("OTP email dispatched successfully to {}", toEmail);
            return true;
        } catch (MailAuthenticationException e) {
            log.error("SMTP authentication failed while sending OTP email to {}: {}", toEmail, e.getMessage());
            throw new ApiException(
                    HttpStatus.BAD_GATEWAY,
                    "EMAIL_DELIVERY_FAILED",
                    "Email delivery failed: SMTP authentication failed. Check SMTP_USERNAME and Gmail App Password."
            );
        } catch (MailException e) {
            log.error("SMTP delivery failed while sending OTP email to {}: {}", toEmail, e.getMessage());
            throw new ApiException(
                    HttpStatus.BAD_GATEWAY,
                    "EMAIL_DELIVERY_FAILED",
                    "Email delivery failed: Unable to send OTP email right now. Please try again."
            );
        }
    }
}
