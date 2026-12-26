package live.krikbuzz.entity;

import jakarta.persistence.*;
import live.krikbuzz.entity.Team;
import java.time.Instant;

@Entity
@Table(name = "players")
public class Player {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_id", nullable = false)
    private Team team;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 40)
    private String role;

    @Column(name = "batting_style", length = 50)
    private String battingStyle;

    @Column(name = "bowling_style", length = 50)
    private String bowlingStyle;

    @Column(name = "jersey_number")
    private Integer jerseyNumber;

    @Column(name = "batting_order", nullable = false)
    private Integer battingOrder = 1;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public Team getTeam() { return team; }
    public String getName() { return name; }
    public String getRole() { return role; }
    public String getBattingStyle() { return battingStyle; }
    public String getBowlingStyle() { return bowlingStyle; }
    public Integer getJerseyNumber() { return jerseyNumber; }
    public Integer getBattingOrder() { return battingOrder; }
    public Instant getCreatedAt() { return createdAt; }
}
