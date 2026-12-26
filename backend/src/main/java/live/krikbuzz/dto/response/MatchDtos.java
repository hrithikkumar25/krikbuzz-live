package live.krikbuzz.dto.response;

import live.krikbuzz.entity.AiCommentary;
import live.krikbuzz.entity.Innings;

import live.krikbuzz.dto.response.DeliveryDto;
import live.krikbuzz.entity.Team;

import java.util.List;

public class MatchDtos {

    public record TeamDto(
            Long id,
            String code,
            String name,
            String shortName,
            String primaryColor,
            String secondaryColor,
            String logoUrl
    ) {
        public static TeamDto from(Team t) {
            return new TeamDto(
                    t.getId(),
                    t.getCode(),
                    t.getName(),
                    t.getShortName(),
                    t.getPrimaryColor(),
                    t.getSecondaryColor(),
                    t.getLogoUrl()
            );
        }
    }

    public record InningsBriefDto(
            int inningsNumber,
            String battingTeamCode,
            int totalRuns,
            int wickets,
            String overs,
            double runRate,
            boolean completed
    ) {}

    public record MatchSummaryDto(
            String id,
            String title,
            String seriesName,
            String format,
            String venue,
            String status,
            boolean demo,
            int oversLimit,
            TeamDto team1,
            TeamDto team2,
            int currentInnings,
            Integer targetRuns,
            String resultSummary,
            boolean simulatorRunning,
            int score,
            int wickets,
            String overs,
            List<InningsBriefDto> innings
    ) {}

    public record PartnershipDto(
            int runs,
            int balls,
            String strikerName,
            String nonStrikerName
    ) {}

    public record BatsmanScoreDto(
            Long playerId,
            String name,
            int runs,
            int balls,
            int fours,
            int sixes,
            double strikeRate,
            boolean out,
            boolean onStrike,
            String dismissal
    ) {}

    public record BowlerFigureDto(
            Long playerId,
            String name,
            String overs,
            int maidens,
            int runs,
            int wickets,
            double economy,
            int wides,
            int noBalls
    ) {}

    public record LastBallBadgeDto(
            long seqNo,
            String label,
            boolean wicket,
            boolean boundary,
            int totalRuns
    ) {}

    public record ScoreboardDto(
            String matchId,
            String title,
            String status,
            boolean demo,
            String venue,
            int oversLimit,
            int currentInnings,
            int currentOver,
            int legalBalls,
            String overs,
            String battingTeamCode,
            String battingTeamName,
            String bowlingTeamCode,
            String bowlingTeamName,
            int totalRuns,
            int wickets,
            double runRate,
            Integer targetRuns,
            Double requiredRunRate,
            String resultSummary,
            boolean simulatorRunning,
            long latestSeqNo,
            BatsmanScoreDto striker,
            BatsmanScoreDto nonStriker,
            BowlerFigureDto currentBowler,
            PartnershipDto partnership,
            List<LastBallBadgeDto> lastSixBalls,
            List<InningsBriefDto> innings,
            double battingWinProbability
    ) {}

    public record FallOfWicketDto(
            int wicketNumber,
            int score,
            String overs,
            String playerName,
            long seqNo
    ) {}

    public record InningsScorecardDto(
            int inningsNumber,
            String battingTeamCode,
            String battingTeamName,
            String bowlingTeamCode,
            int totalRuns,
            int wickets,
            String overs,
            double runRate,
            int extras,
            int wides,
            int noBalls,
            int byes,
            int legByes,
            boolean completed,
            List<BatsmanScoreDto> batting,
            List<BowlerFigureDto> bowling,
            List<FallOfWicketDto> fallOfWickets
    ) {}

    public record ExcitingMomentDto(
            long seqNo,
            int inningsNumber,
            String oversAtBall,
            String type,
            String title,
            String description,
            int scoreAtBall,
            int wicketsAtBall
    ) {}

    public record ScorecardDto(
            String matchId,
            String title,
            String status,
            List<InningsScorecardDto> innings
    ) {}

    public record OverSummaryDto(
            int overNumber,
            int runsInOver,
            int cumulativeRuns,
            int wicketsInOver,
            double runRate
    ) {}

    public record MatchStatsDto(
            String matchId,
            int currentInnings,
            double currentRunRate,
            Double requiredRunRate,
            int totalFours,
            int totalSixes,
            int totalExtras,
            int totalWickets,
            List<OverSummaryDto> overProgression,
            BatsmanScoreDto topScorer,
            BowlerFigureDto topBowler
    ) {}

    public record TimelineBallDto(
            long seqNo,
            int inningsNumber,
            int overNumber,
            int ballInOver,
            String oversAtBall,
            int scoreAtBall,
            int wicketsAtBall,
            String batsmanName,
            String nonStrikerName,
            String bowlerName,
            int totalRuns,
            boolean four,
            boolean six,
            boolean wicket,
            String wicketType,
            String extraType,
            String badge,
            String commentaryText,
            String aiCommentary,
            String situationSummary
    ) {}

    public record SimulatorCommandRequest(
            String action
    ) {}
}
