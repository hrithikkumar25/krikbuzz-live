package live.krikbuzz.repository;

import live.krikbuzz.entity.FanCommentary;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface FanCommentaryRepository extends JpaRepository<FanCommentary, Long> {
    List<FanCommentary> findByMatchIdOrderByVotesCountDescCreatedAtDesc(String matchId);
    List<FanCommentary> findByMatchIdAndOverNumberOrderByVotesCountDescCreatedAtDesc(String matchId, int overNumber);
}
