package live.krikbuzz.entity;

import jakarta.persistence.*;
import live.krikbuzz.entity.Match;
import live.krikbuzz.entity.User;
import java.time.Instant;

@Entity
@Table(name = "prediction_results")
public class PredictionResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "prediction_id", nullable = false, unique = true)
    private Prediction prediction;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "innings_number", nullable = false)
    private int inningsNumber;

    @Column(name = "over_number", nullable = false)
    private int overNumber;

    @Column(name = "predicted_bucket", nullable = false, length = 16)
    private String predictedBucket;

    @Column(name = "actual_runs", nullable = false)
    private int actualRuns;

    @Column(name = "actual_bucket", nullable = false, length = 16)
    private String actualBucket;

    @Column(name = "points_awarded", nullable = false)
    private int pointsAwarded;

    @Column(nullable = false, length = 20)
    private String outcome;

    @Column(name = "settled_at", nullable = false)
    private Instant settledAt = Instant.now();

    public Long getId() { return id; }
    public Prediction getPrediction() { return prediction; }
    public void setPrediction(Prediction prediction) { this.prediction = prediction; }
    public Match getMatch() { return match; }
    public void setMatch(Match match) { this.match = match; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public int getInningsNumber() { return inningsNumber; }
    public void setInningsNumber(int inningsNumber) { this.inningsNumber = inningsNumber; }
    public int getOverNumber() { return overNumber; }
    public void setOverNumber(int overNumber) { this.overNumber = overNumber; }
    public String getPredictedBucket() { return predictedBucket; }
    public void setPredictedBucket(String predictedBucket) { this.predictedBucket = predictedBucket; }
    public int getActualRuns() { return actualRuns; }
    public void setActualRuns(int actualRuns) { this.actualRuns = actualRuns; }
    public String getActualBucket() { return actualBucket; }
    public void setActualBucket(String actualBucket) { this.actualBucket = actualBucket; }
    public int getPointsAwarded() { return pointsAwarded; }
    public void setPointsAwarded(int pointsAwarded) { this.pointsAwarded = pointsAwarded; }
    public String getOutcome() { return outcome; }
    public void setOutcome(String outcome) { this.outcome = outcome; }
    public Instant getSettledAt() { return settledAt; }
}
