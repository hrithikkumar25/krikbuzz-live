package live.krikbuzz.repository;

import live.krikbuzz.entity.CommentaryVote;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CommentaryVoteRepository extends JpaRepository<CommentaryVote, Long> {
    boolean existsByCommentaryIdAndUserId(Long commentaryId, Long userId);
}
