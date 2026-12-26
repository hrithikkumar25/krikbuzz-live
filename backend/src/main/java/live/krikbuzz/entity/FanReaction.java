package live.krikbuzz.entity;

import jakarta.persistence.*;
import live.krikbuzz.entity.Match;
import live.krikbuzz.entity.User;
import java.time.Instant;

@Entity
@Table(name = "fan_reactions")
public class FanReaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @Column(name = "delivery_seq_no", nullable = false)
    private long deliverySeqNo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "reaction_type", nullable = false, length = 20)
    private String reactionType;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public Match getMatch() { return match; }
    public void setMatch(Match match) { this.match = match; }
    public long getDeliverySeqNo() { return deliverySeqNo; }
    public void setDeliverySeqNo(long deliverySeqNo) { this.deliverySeqNo = deliverySeqNo; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public String getReactionType() { return reactionType; }
    public void setReactionType(String reactionType) { this.reactionType = reactionType; }
    public Instant getCreatedAt() { return createdAt; }
}
