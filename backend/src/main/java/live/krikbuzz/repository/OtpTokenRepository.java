package live.krikbuzz.repository;

import live.krikbuzz.entity.OtpToken;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface OtpTokenRepository extends JpaRepository<OtpToken, Long> {
    Optional<OtpToken> findTopByEmailIgnoreCaseAndUsedFalseOrderByCreatedAtDesc(String email);
    Optional<OtpToken> findTopByEmailIgnoreCaseOrderByCreatedAtDesc(String email);
}
