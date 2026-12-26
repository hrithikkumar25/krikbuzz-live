package live.krikbuzz.repository;

import live.krikbuzz.entity.Delivery;
import live.krikbuzz.entity.Match;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface DeliveryRepository extends JpaRepository<Delivery, Long> {
    List<Delivery> findByMatchIdAndSeqNoGreaterThanOrderBySeqNoAsc(String matchId, long sinceSeq);
    List<Delivery> findByMatchIdOrderBySeqNoAsc(String matchId);
    List<Delivery> findByMatchIdAndInningsNumberOrderBySeqNoAsc(String matchId, int inningsNumber);
    List<Delivery> findByMatchIdAndInningsNumberAndOverNumberOrderBySeqNoAsc(String matchId, int inningsNumber, int overNumber);
    Optional<Delivery> findByMatchIdAndSeqNo(String matchId, long seqNo);

    @Query("SELECT COALESCE(MAX(d.seqNo), 0) FROM Delivery d WHERE d.match.id = :matchId")
    long findMaxSeqNoByMatchId(@Param("matchId") String matchId);

    void deleteByMatchId(String matchId);
}
