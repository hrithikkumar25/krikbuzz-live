package live.krikbuzz.repository;

import live.krikbuzz.entity.Prediction;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PredictionRepository extends JpaRepository<Prediction, Long> {
    boolean existsByMatchIdAndUserIdAndInningsNumberAndOverNumber(
            String matchId, Long userId, int inningsNumber, int overNumber
    );

    List<Prediction> findByMatchIdAndInningsNumberAndOverNumber(
            String matchId, int inningsNumber, int overNumber
    );

    List<Prediction> findByMatchIdAndUserIdOrderByCreatedAtDesc(String matchId, Long userId);

    void deleteByMatchId(String matchId);
}
