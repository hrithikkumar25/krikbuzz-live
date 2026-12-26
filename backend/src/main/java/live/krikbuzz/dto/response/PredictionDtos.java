package live.krikbuzz.dto.response;

import live.krikbuzz.entity.Innings;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;

public class PredictionDtos {

    public record PlacePredictionRequest(
            @Min(1) int innings,
            @Min(1) int over,
            @NotBlank String bucket
    ) {}

    public record PredictionViewDto(
            Long id,
            String matchId,
            int innings,
            int over,
            String bucket,
            Instant createdAt,
            boolean settled,
            Integer actualRuns,
            String actualBucket,
            Integer pointsAwarded,
            String outcome
    ) {}
}
