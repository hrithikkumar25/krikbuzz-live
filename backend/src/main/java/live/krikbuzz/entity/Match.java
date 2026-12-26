package live.krikbuzz.entity;

import jakarta.persistence.*;
import live.krikbuzz.entity.Team;
import java.time.Instant;

@Entity
@Table(name = "matches")
public class Match {

    @Id
    @Column(length = 64)
    private String id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(name = "series_name", nullable = false, length = 150)
    private String seriesName;

    @Column(nullable = false, length = 20)
    private String format = "T20";

    @Column(nullable = false, length = 160)
    private String venue;

    @Column(nullable = false, length = 30)
    private String status = "LIVE";

    @Column(name = "is_demo", nullable = false)
    private boolean demo = true;

    @Column(name = "overs_limit", nullable = false)
    private int oversLimit = 20;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "team1_id", nullable = false)
    private Team team1;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "team2_id", nullable = false)
    private Team team2;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "toss_winner_team_id")
    private Team tossWinnerTeam;

    @Column(name = "toss_decision", length = 20)
    private String tossDecision;

    @Column(name = "current_innings", nullable = false)
    private int currentInnings = 1;

    @Column(name = "target_runs")
    private Integer targetRuns;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "winner_team_id")
    private Team winnerTeam;

    @Column(name = "result_summary")
    private String resultSummary;

    @Column(name = "simulator_running", nullable = false)
    private boolean simulatorRunning = false;

    @Column(name = "last_seq_no", nullable = false)
    private long lastSeqNo = 0L;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getSeriesName() { return seriesName; }
    public String getFormat() { return format; }
    public String getVenue() { return venue; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public boolean isDemo() { return demo; }
    public int getOversLimit() { return oversLimit; }
    public Team getTeam1() { return team1; }
    public Team getTeam2() { return team2; }
    public Team getTossWinnerTeam() { return tossWinnerTeam; }
    public String getTossDecision() { return tossDecision; }
    public int getCurrentInnings() { return currentInnings; }
    public void setCurrentInnings(int currentInnings) { this.currentInnings = currentInnings; }
    public Integer getTargetRuns() { return targetRuns; }
    public void setTargetRuns(Integer targetRuns) { this.targetRuns = targetRuns; }
    public Team getWinnerTeam() { return winnerTeam; }
    public void setWinnerTeam(Team winnerTeam) { this.winnerTeam = winnerTeam; }
    public String getResultSummary() { return resultSummary; }
    public void setResultSummary(String resultSummary) { this.resultSummary = resultSummary; }
    public boolean isSimulatorRunning() { return simulatorRunning; }
    public void setSimulatorRunning(boolean simulatorRunning) { this.simulatorRunning = simulatorRunning; }
    public long getLastSeqNo() { return lastSeqNo; }
    public void setLastSeqNo(long lastSeqNo) { this.lastSeqNo = lastSeqNo; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
