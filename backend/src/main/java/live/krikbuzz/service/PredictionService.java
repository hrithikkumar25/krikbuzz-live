package live.krikbuzz.service;

import live.krikbuzz.dto.response.PredictionDtos;
import live.krikbuzz.entity.Prediction;
import live.krikbuzz.entity.PredictionResult;
import live.krikbuzz.repository.PredictionRepository;
import live.krikbuzz.repository.PredictionResultRepository;

import live.krikbuzz.exception.ApiException;
import live.krikbuzz.entity.Delivery;
import live.krikbuzz.repository.DeliveryRepository;
import live.krikbuzz.entity.Innings;
import live.krikbuzz.repository.InningsRepository;
import live.krikbuzz.entity.Match;
import live.krikbuzz.repository.MatchRepository;
import live.krikbuzz.simulator.DeliveryRecordedEvent;
import live.krikbuzz.entity.User;
import live.krikbuzz.websocket.MatchEventBroadcaster;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class PredictionService {

    private static final List<String> BUCKETS = List.of("0-5", "6-10", "11+");

    private final PredictionRepository predictionRepository;
    private final PredictionResultRepository resultRepository;
    private final MatchRepository matchRepository;
    private final InningsRepository inningsRepository;
    private final DeliveryRepository deliveryRepository;
    private final MatchEventBroadcaster broadcaster;

    public PredictionService(
            PredictionRepository predictionRepository,
            PredictionResultRepository resultRepository,
            MatchRepository matchRepository,
            InningsRepository inningsRepository,
            DeliveryRepository deliveryRepository,
            MatchEventBroadcaster broadcaster
    ) {
        this.predictionRepository = predictionRepository;
        this.resultRepository = resultRepository;
        this.matchRepository = matchRepository;
        this.inningsRepository = inningsRepository;
        this.deliveryRepository = deliveryRepository;
        this.broadcaster = broadcaster;
    }

    @Transactional
    public PredictionDtos.PredictionViewDto placePrediction(
            String matchId,
            User user,
            PredictionDtos.PlacePredictionRequest req
    ) {
        String bucket = req.bucket().trim();
        if (!BUCKETS.contains(bucket)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_BUCKET", "Bucket must be one of: 0-5, 6-10, 11+");
        }

        Match match = matchRepository.findById(matchId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "MATCH_NOT_FOUND", "Match not found"));

        if (!"LIVE".equals(match.getStatus())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "MATCH_NOT_LIVE", "Predictions are only open for live matches");
        }
        if (req.over() > match.getOversLimit()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_OVER", "Over exceeds match limit");
        }
        if (req.innings() < match.getCurrentInnings()) {
            throw new ApiException(HttpStatus.CONFLICT, "PREDICTION_LOCKED", "This innings is already completed");
        }

        if (req.innings() == match.getCurrentInnings()) {
            Innings active = inningsRepository.findByMatchIdAndInningsNumber(matchId, match.getCurrentInnings())
                    .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "INNINGS_NOT_FOUND", "Active innings not found"));
            int legalBalls = active.getLegalBalls();
            int nextOpenOver = (legalBalls / 6) + 1;
            boolean overAlreadyStarted = (legalBalls % 6) > 0;
            if (req.over() < nextOpenOver || (req.over() == nextOpenOver && overAlreadyStarted)) {
                throw new ApiException(HttpStatus.CONFLICT, "PREDICTION_LOCKED", "Predictions for over " + req.over() + " are locked because the over has already started");
            }
        }

        if (predictionRepository.existsByMatchIdAndUserIdAndInningsNumberAndOverNumber(
                matchId, user.getId(), req.innings(), req.over())) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_PREDICTION", "You already predicted this over");
        }

        Prediction p = new Prediction();
        p.setMatch(match);
        p.setUser(user);
        p.setInningsNumber(req.innings());
        p.setOverNumber(req.over());
        p.setBucket(bucket);
        Prediction saved = predictionRepository.save(p);

        return new PredictionDtos.PredictionViewDto(
                saved.getId(),
                matchId,
                saved.getInningsNumber(),
                saved.getOverNumber(),
                saved.getBucket(),
                saved.getCreatedAt(),
                false,
                null,
                null,
                null,
                null
        );
    }

    @Transactional(readOnly = true)
    public List<PredictionDtos.PredictionViewDto> getUserPredictions(String matchId, Long userId) {
        return predictionRepository.findByMatchIdAndUserIdOrderByCreatedAtDesc(matchId, userId).stream()
                .map(p -> {
                    PredictionResult r = resultRepository.findByPredictionId(p.getId()).orElse(null);
                    return new PredictionDtos.PredictionViewDto(
                            p.getId(),
                            matchId,
                            p.getInningsNumber(),
                            p.getOverNumber(),
                            p.getBucket(),
                            p.getCreatedAt(),
                            r != null,
                            r != null ? r.getActualRuns() : null,
                            r != null ? r.getActualBucket() : null,
                            r != null ? r.getPointsAwarded() : null,
                            r != null ? r.getOutcome() : null
                    );
                })
                .toList();
    }

    @EventListener
    @Transactional
    public void onDeliveryRecorded(DeliveryRecordedEvent event) {
        if (!event.overCompleted()) {
            return;
        }
        settleOver(event.matchId(), event.inningsNumber(), event.overNumber());
    }

    @Transactional
    public void settleOver(String matchId, int inningsNumber, int zeroBasedOverNumber) {
        int displayOver = zeroBasedOverNumber + 1;
        List<Prediction> predictions = predictionRepository
                .findByMatchIdAndInningsNumberAndOverNumber(matchId, inningsNumber, displayOver);
        if (predictions.isEmpty()) {
            return;
        }

        List<Delivery> overDeliveries = deliveryRepository
                .findByMatchIdAndInningsNumberAndOverNumberOrderBySeqNoAsc(matchId, inningsNumber, zeroBasedOverNumber);
        int actualRuns = overDeliveries.stream().mapToInt(Delivery::getTotalRuns).sum();
        String actualBucket = bucketForRuns(actualRuns);

        for (Prediction p : predictions) {
            if (resultRepository.findByPredictionId(p.getId()).isPresent()) {
                continue;
            }
            int points = scorePrediction(p.getBucket(), actualBucket);
            String outcome = points == 10 ? "EXACT" : (points == 3 ? "ADJACENT" : "MISS");

            PredictionResult result = new PredictionResult();
            result.setPrediction(p);
            result.setMatch(p.getMatch());
            result.setUser(p.getUser());
            result.setInningsNumber(inningsNumber);
            result.setOverNumber(displayOver);
            result.setPredictedBucket(p.getBucket());
            result.setActualRuns(actualRuns);
            result.setActualBucket(actualBucket);
            result.setPointsAwarded(points);
            result.setOutcome(outcome);
            resultRepository.save(result);
        }

        broadcaster.broadcast(matchId, Map.of(
                "type", "PREDICTION_SETTLED",
                "matchId", matchId,
                "inningsNumber", inningsNumber,
                "overNumber", displayOver,
                "actualRuns", actualRuns,
                "actualBucket", actualBucket
        ));
    }

    public static String bucketForRuns(int runs) {
        if (runs <= 5) return "0-5";
        if (runs <= 10) return "6-10";
        return "11+";
    }

    public static int scorePrediction(String predicted, String actual) {
        int pIdx = BUCKETS.indexOf(predicted);
        int aIdx = BUCKETS.indexOf(actual);
        if (pIdx < 0 || aIdx < 0) return 0;
        int diff = Math.abs(pIdx - aIdx);
        if (diff == 0) return 10;
        if (diff == 1) return 3;
        return 0;
    }
}
