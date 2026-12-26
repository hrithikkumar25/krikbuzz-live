package live.krikbuzz.dto.response;

import live.krikbuzz.entity.AiCommentary;
import live.krikbuzz.entity.Delivery;

import java.time.Instant;

public record DeliveryDto(
        Long id,
        String matchId,
        int inningsNumber,
        long seqNo,
        int overNumber,
        int ballInOver,
        boolean legalBall,
        Long batsmanId,
        String batsmanName,
        Long nonStrikerId,
        String nonStrikerName,
        Long bowlerId,
        String bowlerName,
        int runsBatter,
        int runsExtras,
        int totalRuns,
        String extraType,
        boolean wicket,
        String wicketType,
        Long dismissedPlayerId,
        String dismissedPlayerName,
        boolean four,
        boolean six,
        String commentaryText,
        int scoreAtBall,
        int wicketsAtBall,
        String oversAtBall,
        Instant createdAt,
        String aiCommentary
) {
    public static DeliveryDto from(Delivery d, String aiCommentary) {
        return new DeliveryDto(
                d.getId(),
                d.getMatch().getId(),
                d.getInningsNumber(),
                d.getSeqNo(),
                d.getOverNumber(),
                d.getBallInOver(),
                d.isLegalBall(),
                d.getBatsman().getId(),
                d.getBatsman().getName(),
                d.getNonStriker().getId(),
                d.getNonStriker().getName(),
                d.getBowler().getId(),
                d.getBowler().getName(),
                d.getRunsBatter(),
                d.getRunsExtras(),
                d.getTotalRuns(),
                d.getExtraType(),
                d.isWicket(),
                d.getWicketType(),
                d.getDismissedPlayer() != null ? d.getDismissedPlayer().getId() : null,
                d.getDismissedPlayer() != null ? d.getDismissedPlayer().getName() : null,
                d.isFour(),
                d.isSix(),
                d.getCommentaryText(),
                d.getScoreAtBall(),
                d.getWicketsAtBall(),
                d.getOversAtBall(),
                d.getCreatedAt(),
                aiCommentary
        );
    }
}
