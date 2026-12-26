package live.krikbuzz.repository;

import live.krikbuzz.entity.FanReaction;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface FanReactionRepository extends JpaRepository<FanReaction, Long> {
    Optional<FanReaction> findByMatchIdAndDeliverySeqNoAndUserId(String matchId, long deliverySeqNo, Long userId);
    List<FanReaction> findByMatchId(String matchId);
    List<FanReaction> findByMatchIdAndDeliverySeqNo(String matchId, long deliverySeqNo);
}
