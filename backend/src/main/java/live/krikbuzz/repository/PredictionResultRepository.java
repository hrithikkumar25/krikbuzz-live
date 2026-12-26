package live.krikbuzz.repository;

import live.krikbuzz.entity.PredictionResult;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PredictionResultRepository extends JpaRepository<PredictionResult, Long> {
    Optional<PredictionResult> findByPredictionId(Long predictionId);
    List<PredictionResult> findByMatchId(String matchId);
    List<PredictionResult> findByUserIdOrderBySettledAtDesc(Long userId);

    void deleteByMatchId(String matchId);
}
