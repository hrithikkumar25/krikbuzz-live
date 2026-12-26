package live.krikbuzz.controller;

import live.krikbuzz.simulator.CricketSimulatorService;

import live.krikbuzz.dto.response.MatchDtos;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/matches")
public class SimulatorController {

    private final CricketSimulatorService simulatorService;

    public SimulatorController(CricketSimulatorService simulatorService) {
        this.simulatorService = simulatorService;
    }

    @PostMapping("/{id}/simulate")
    @PreAuthorize("hasRole('ADMIN')")
    public MatchDtos.MatchSummaryDto simulate(
            @PathVariable String id,
            @RequestBody(required = false) MatchDtos.SimulatorCommandRequest request
    ) {
        String action = (request != null && request.action() != null) ? request.action() : "STEP";
        return simulatorService.controlSimulator(id, action);
    }
}
