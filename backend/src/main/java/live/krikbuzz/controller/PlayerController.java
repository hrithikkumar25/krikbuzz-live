package live.krikbuzz.controller;

import live.krikbuzz.service.PlayerService;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/players")
public class PlayerController {

    private final PlayerService playerService;

    public PlayerController(PlayerService playerService) {
        this.playerService = playerService;
    }

    @GetMapping
    public List<PlayerService.PlayerProfileDto> listPlayers() {
        return playerService.listPlayers();
    }

    @GetMapping("/{id}")
    public PlayerService.PlayerProfileDto getPlayer(@PathVariable Long id) {
        return playerService.getPlayer(id);
    }
}
