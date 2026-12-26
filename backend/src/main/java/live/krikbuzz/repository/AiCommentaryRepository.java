package live.krikbuzz.repository;

import live.krikbuzz.entity.AiCommentary;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AiCommentaryRepository extends JpaRepository<AiCommentary, Long> {
    List<AiCommentary> findByMatchIdOrderBySeqNoAsc(String matchId);
    Optional<AiCommentary> findByDeliveryId(Long deliveryId);
}
