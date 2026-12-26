package live.krikbuzz.service;

import live.krikbuzz.entity.Player;
import live.krikbuzz.entity.Role;
import live.krikbuzz.repository.PlayerRepository;

import live.krikbuzz.exception.ApiException;
import live.krikbuzz.util.CricketScoreCalculator;
import live.krikbuzz.entity.Delivery;
import live.krikbuzz.repository.DeliveryRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PlayerService {

    private final PlayerRepository playerRepository;
    private final DeliveryRepository deliveryRepository;

    public PlayerService(PlayerRepository playerRepository, DeliveryRepository deliveryRepository) {
        this.playerRepository = playerRepository;
        this.deliveryRepository = deliveryRepository;
    }

    public record PlayerProfileDto(
            Long id,
            String name,
            String teamCode,
            String teamName,
            String teamColor,
            String teamLogoUrl,
            String role,
            String battingStyle,
            String bowlingStyle,
            Integer jerseyNumber,
            int runsScored,
            int ballsFaced,
            int fours,
            int sixes,
            double strikeRate,
            int wicketsTaken,
            int runsConceded,
            String oversBowled,
            double economy,
            double impactRating
    ) {}

    @Transactional(readOnly = true)
    public List<PlayerProfileDto> listPlayers() {
        List<Delivery> allDeliveries = deliveryRepository.findAll();
        return playerRepository.findAll().stream()
                .map(p -> buildProfile(p, allDeliveries))
                .toList();
    }

    @Transactional(readOnly = true)
    public PlayerProfileDto getPlayer(Long id) {
        Player p = playerRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "PLAYER_NOT_FOUND", "Player not found"));
        return buildProfile(p, deliveryRepository.findAll());
    }

    private PlayerProfileDto buildProfile(Player p, List<Delivery> allDeliveries) {
        int runs = 0;
        int balls = 0;
        int fours = 0;
        int sixes = 0;
        int wickets = 0;
        int conceded = 0;
        int legalBowled = 0;

        for (Delivery d : allDeliveries) {
            if (d.getBatsman().getId().equals(p.getId())) {
                runs += d.getRunsBatter();
                if (!"WIDE".equals(d.getExtraType())) balls++;
                if (d.isFour()) fours++;
                if (d.isSix()) sixes++;
            }
            if (d.getBowler().getId().equals(p.getId())) {
                if (d.isLegalBall()) legalBowled++;
                conceded += d.getRunsBatter();
                if ("WIDE".equals(d.getExtraType()) || "NO_BALL".equals(d.getExtraType())) {
                    conceded += d.getRunsExtras();
                }
                if (d.isWicket() && !"RUN_OUT".equals(d.getWicketType())) {
                    wickets++;
                }
            }
        }

        double sr = balls > 0 ? CricketScoreCalculator.round2((runs * 100.0) / balls) : 0.0;
        double econ = legalBowled > 0 ? CricketScoreCalculator.round2((conceded * 6.0) / legalBowled) : 0.0;
        double impact = CricketScoreCalculator.round2(runs + (wickets * 20.0) + (sixes * 2.5));

        return new PlayerProfileDto(
                p.getId(),
                p.getName(),
                p.getTeam().getCode(),
                p.getTeam().getName(),
                p.getTeam().getPrimaryColor(),
                p.getTeam().getLogoUrl(),
                p.getRole(),
                p.getBattingStyle(),
                p.getBowlingStyle(),
                p.getJerseyNumber(),
                runs,
                balls,
                fours,
                sixes,
                sr,
                wickets,
                conceded,
                CricketScoreCalculator.formatOvers(legalBowled),
                econ,
                impact
        );
    }
}
