package live.krikbuzz.controller;

import live.krikbuzz.dto.response.PredictionDtos;
import live.krikbuzz.service.PredictionService;

import jakarta.validation.Valid;
import live.krikbuzz.entity.User;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/matches/{id}/predictions")
public class PredictionController {

    private final PredictionService predictionService;

    public PredictionController(PredictionService predictionService) {
        this.predictionService = predictionService;
    }

    @PostMapping
    public ResponseEntity<PredictionDtos.PredictionViewDto> placePrediction(
            @PathVariable String id,
            @AuthenticationPrincipal User user,
            @Valid @RequestBody PredictionDtos.PlacePredictionRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(predictionService.placePrediction(id, user, request));
    }

    @GetMapping("/me")
    public List<PredictionDtos.PredictionViewDto> myPredictions(
            @PathVariable String id,
            @AuthenticationPrincipal User user
    ) {
        return predictionService.getUserPredictions(id, user.getId());
    }
}
