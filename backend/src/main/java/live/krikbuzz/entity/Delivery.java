package live.krikbuzz.entity;

import jakarta.persistence.*;
import live.krikbuzz.entity.Innings;
import live.krikbuzz.entity.Match;
import live.krikbuzz.entity.Player;
import java.time.Instant;

@Entity
@Table(name = "deliveries")
public class Delivery {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "innings_id", nullable = false)
    private Innings innings;

    @Column(name = "innings_number", nullable = false)
    private int inningsNumber;

    @Column(name = "seq_no", nullable = false)
    private long seqNo;

    @Column(name = "over_number", nullable = false)
    private int overNumber;

    @Column(name = "ball_in_over", nullable = false)
    private int ballInOver;

    @Column(name = "legal_ball", nullable = false)
    private boolean legalBall = true;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "batsman_id", nullable = false)
    private Player batsman;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "non_striker_id", nullable = false)
    private Player nonStriker;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "bowler_id", nullable = false)
    private Player bowler;

    @Column(name = "runs_batter", nullable = false)
    private int runsBatter;

    @Column(name = "runs_extras", nullable = false)
    private int runsExtras;

    @Column(name = "total_runs", nullable = false)
    private int totalRuns;

    @Column(name = "extra_type", length = 20)
    private String extraType;

    @Column(name = "is_wicket", nullable = false)
    private boolean wicket;

    @Column(name = "wicket_type", length = 40)
    private String wicketType;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "dismissed_player_id")
    private Player dismissedPlayer;

    @Column(name = "is_four", nullable = false)
    private boolean four;

    @Column(name = "is_six", nullable = false)
    private boolean six;

    @Column(name = "commentary_text", nullable = false, columnDefinition = "TEXT")
    private String commentaryText;

    @Column(name = "score_at_ball", nullable = false)
    private int scoreAtBall;

    @Column(name = "wickets_at_ball", nullable = false)
    private int wicketsAtBall;

    @Column(name = "overs_at_ball", nullable = false, length = 16)
    private String oversAtBall;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public Match getMatch() { return match; }
    public void setMatch(Match match) { this.match = match; }
    public Innings getInnings() { return innings; }
    public void setInnings(Innings innings) { this.innings = innings; }
    public int getInningsNumber() { return inningsNumber; }
    public void setInningsNumber(int inningsNumber) { this.inningsNumber = inningsNumber; }
    public long getSeqNo() { return seqNo; }
    public void setSeqNo(long seqNo) { this.seqNo = seqNo; }
    public int getOverNumber() { return overNumber; }
    public void setOverNumber(int overNumber) { this.overNumber = overNumber; }
    public int getBallInOver() { return ballInOver; }
    public void setBallInOver(int ballInOver) { this.ballInOver = ballInOver; }
    public boolean isLegalBall() { return legalBall; }
    public void setLegalBall(boolean legalBall) { this.legalBall = legalBall; }
    public Player getBatsman() { return batsman; }
    public void setBatsman(Player batsman) { this.batsman = batsman; }
    public Player getNonStriker() { return nonStriker; }
    public void setNonStriker(Player nonStriker) { this.nonStriker = nonStriker; }
    public Player getBowler() { return bowler; }
    public void setBowler(Player bowler) { this.bowler = bowler; }
    public int getRunsBatter() { return runsBatter; }
    public void setRunsBatter(int runsBatter) { this.runsBatter = runsBatter; }
    public int getRunsExtras() { return runsExtras; }
    public void setRunsExtras(int runsExtras) { this.runsExtras = runsExtras; }
    public int getTotalRuns() { return totalRuns; }
    public void setTotalRuns(int totalRuns) { this.totalRuns = totalRuns; }
    public String getExtraType() { return extraType; }
    public void setExtraType(String extraType) { this.extraType = extraType; }
    public boolean isWicket() { return wicket; }
    public void setWicket(boolean wicket) { this.wicket = wicket; }
    public String getWicketType() { return wicketType; }
    public void setWicketType(String wicketType) { this.wicketType = wicketType; }
    public Player getDismissedPlayer() { return dismissedPlayer; }
    public void setDismissedPlayer(Player dismissedPlayer) { this.dismissedPlayer = dismissedPlayer; }
    public boolean isFour() { return four; }
    public void setFour(boolean four) { this.four = four; }
    public boolean isSix() { return six; }
    public void setSix(boolean six) { this.six = six; }
    public String getCommentaryText() { return commentaryText; }
    public void setCommentaryText(String commentaryText) { this.commentaryText = commentaryText; }
    public int getScoreAtBall() { return scoreAtBall; }
    public void setScoreAtBall(int scoreAtBall) { this.scoreAtBall = scoreAtBall; }
    public int getWicketsAtBall() { return wicketsAtBall; }
    public void setWicketsAtBall(int wicketsAtBall) { this.wicketsAtBall = wicketsAtBall; }
    public String getOversAtBall() { return oversAtBall; }
    public void setOversAtBall(String oversAtBall) { this.oversAtBall = oversAtBall; }
    public Instant getCreatedAt() { return createdAt; }
}
