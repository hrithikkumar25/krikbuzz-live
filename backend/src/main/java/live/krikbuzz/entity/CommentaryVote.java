package live.krikbuzz.entity;

import jakarta.persistence.*;
import live.krikbuzz.entity.User;
import java.time.Instant;

@Entity
@Table(name = "commentary_votes")
public class CommentaryVote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "commentary_id", nullable = false)
    private FanCommentary commentary;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public FanCommentary getCommentary() { return commentary; }
    public void setCommentary(FanCommentary commentary) { this.commentary = commentary; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public Instant getCreatedAt() { return createdAt; }
}
