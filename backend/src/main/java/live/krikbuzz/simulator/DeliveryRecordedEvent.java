package live.krikbuzz.simulator;

public record DeliveryRecordedEvent(
        String matchId,
        Long deliveryId,
        long seqNo,
        int inningsNumber,
        int overNumber,
        boolean overCompleted
) {}
