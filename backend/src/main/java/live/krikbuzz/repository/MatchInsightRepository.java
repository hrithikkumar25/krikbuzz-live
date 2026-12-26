package live.krikbuzz.repository;

import live.krikbuzz.entity.MatchInsight;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MatchInsightRepository extends JpaRepository<MatchInsight, Long> {
    List<MatchInsight> findByMatchIdOrderByUpdatedAtDesc(String matchId);
}
