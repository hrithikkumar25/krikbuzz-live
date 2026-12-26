package live.krikbuzz.util;

import live.krikbuzz.entity.Delivery;

import live.krikbuzz.entity.Innings;
import live.krikbuzz.entity.Match;
import live.krikbuzz.dto.response.MatchDtos;
import live.krikbuzz.entity.Player;

import java.util.*;

public final class CricketScoreCalculator {

    private CricketScoreCalculator() {}

    public static String formatOvers(int legalBalls) {
        int overs = legalBalls / 6;
        int balls = legalBalls % 6;
        return overs + "." + balls;
    }

    public static double calculateRunRate(int totalRuns, int legalBalls) {
        if (legalBalls <= 0) {
            return 0.0;
        }
        return round2((totalRuns * 6.0) / legalBalls);
    }

    public static Double calculateRequiredRunRate(Integer targetRuns, int totalRuns, int legalBalls, int oversLimit) {
        if (targetRuns == null) {
            return null;
        }
        int remainingRuns = Math.max(0, targetRuns - totalRuns);
        int remainingBalls = Math.max(0, oversLimit * 6 - legalBalls);
        if (remainingRuns == 0) {
            return 0.0;
        }
        if (remainingBalls == 0) {
            return null;
        }
        return round2((remainingRuns * 6.0) / remainingBalls);
    }

    public static MatchDtos.PartnershipDto calculateCurrentPartnership(List<Delivery> deliveries) {
        if (deliveries.isEmpty()) {
            return new MatchDtos.PartnershipDto(0, 0, null, null);
        }
        int runs = 0;
        int balls = 0;
        for (int i = deliveries.size() - 1; i >= 0; i--) {
            Delivery d = deliveries.get(i);
            if (d.isWicket()) {
                break;
            }
            runs += d.getTotalRuns();
            if (!"WIDE".equals(d.getExtraType())) {
                balls++;
            }
        }
        Delivery last = deliveries.get(deliveries.size() - 1);
        return new MatchDtos.PartnershipDto(
                runs,
                balls,
                last.getBatsman().getName(),
                last.getNonStriker().getName()
        );
    }

    public static List<MatchDtos.BatsmanScoreDto> buildBattingCard(
            List<Player> squad,
            List<Delivery> deliveries,
            Innings innings
    ) {
        Map<Long, BatterAcc> map = new LinkedHashMap<>();
        for (Player p : squad) {
            map.put(p.getId(), new BatterAcc(p));
        }

        for (Delivery d : deliveries) {
            BatterAcc acc = map.computeIfAbsent(d.getBatsman().getId(), k -> new BatterAcc(d.getBatsman()));
            acc.batted = true;
            if (!"WIDE".equals(d.getExtraType())) {
                acc.balls++;
            }
            acc.runs += d.getRunsBatter();
            if (d.isFour()) acc.fours++;
            if (d.isSix()) acc.sixes++;

            if (d.isWicket() && d.getDismissedPlayer() != null) {
                BatterAcc dismissed = map.computeIfAbsent(
                        d.getDismissedPlayer().getId(),
                        k -> new BatterAcc(d.getDismissedPlayer())
                );
                dismissed.batted = true;
                dismissed.out = true;
                dismissed.dismissalText = formatDismissal(d);
            }
        }

        if (innings.getStriker() != null) {
            BatterAcc s = map.get(innings.getStriker().getId());
            if (s != null) {
                s.batted = true;
                s.onStrike = true;
            }
        }
        if (innings.getNonStriker() != null) {
            BatterAcc ns = map.get(innings.getNonStriker().getId());
            if (ns != null) {
                ns.batted = true;
            }
        }

        List<MatchDtos.BatsmanScoreDto> result = new ArrayList<>();
        for (BatterAcc acc : map.values()) {
            if (!acc.batted) continue;
            double sr = acc.balls > 0 ? round2((acc.runs * 100.0) / acc.balls) : 0.0;
            String status = acc.out ? acc.dismissalText : (acc.onStrike ? "not out *" : "not out");
            result.add(new MatchDtos.BatsmanScoreDto(
                    acc.player.getId(),
                    acc.player.getName(),
                    acc.runs,
                    acc.balls,
                    acc.fours,
                    acc.sixes,
                    sr,
                    acc.out,
                    acc.onStrike,
                    status
            ));
        }
        return result;
    }

    public static List<MatchDtos.BowlerFigureDto> buildBowlingCard(List<Delivery> deliveries) {
        Map<Long, BowlerAcc> map = new LinkedHashMap<>();
        Map<String, Integer> overRunsMap = new HashMap<>();
        Map<String, Integer> overBallsMap = new HashMap<>();
        Map<String, Long> overBowlerMap = new HashMap<>();

        for (Delivery d : deliveries) {
            BowlerAcc acc = map.computeIfAbsent(d.getBowler().getId(), k -> new BowlerAcc(d.getBowler()));
            if (d.isLegalBall()) {
                acc.legalBalls++;
            }
            int runsConceded = d.getRunsBatter();
            if ("WIDE".equals(d.getExtraType())) {
                acc.wides++;
                runsConceded += d.getRunsExtras();
            } else if ("NO_BALL".equals(d.getExtraType())) {
                acc.noBalls++;
                runsConceded += d.getRunsExtras();
            }
            acc.runs += runsConceded;
            if (d.isWicket() && !"RUN_OUT".equals(d.getWicketType())) {
                acc.wickets++;
            }

            String overKey = d.getInningsNumber() + ":" + d.getOverNumber();
            overRunsMap.merge(overKey, runsConceded, Integer::sum);
            if (d.isLegalBall()) {
                overBallsMap.merge(overKey, 1, Integer::sum);
            }
            overBowlerMap.put(overKey, d.getBowler().getId());
        }

        for (Map.Entry<String, Integer> entry : overBallsMap.entrySet()) {
            if (entry.getValue() == 6 && overRunsMap.getOrDefault(entry.getKey(), 1) == 0) {
                Long bowlerId = overBowlerMap.get(entry.getKey());
                BowlerAcc acc = map.get(bowlerId);
                if (acc != null) {
                    acc.maidens++;
                }
            }
        }

        List<MatchDtos.BowlerFigureDto> result = new ArrayList<>();
        for (BowlerAcc acc : map.values()) {
            double econ = acc.legalBalls > 0 ? round2((acc.runs * 6.0) / acc.legalBalls) : 0.0;
            result.add(new MatchDtos.BowlerFigureDto(
                    acc.player.getId(),
                    acc.player.getName(),
                    formatOvers(acc.legalBalls),
                    acc.maidens,
                    acc.runs,
                    acc.wickets,
                    econ,
                    acc.wides,
                    acc.noBalls
            ));
        }
        return result;
    }

    public static List<MatchDtos.OverSummaryDto> buildOverSummaries(List<Delivery> deliveries) {
        Map<Integer, List<Delivery>> byOver = new TreeMap<>();
        for (Delivery d : deliveries) {
            byOver.computeIfAbsent(d.getOverNumber(), k -> new ArrayList<>()).add(d);
        }
        List<MatchDtos.OverSummaryDto> list = new ArrayList<>();
        int cumulative = 0;
        for (Map.Entry<Integer, List<Delivery>> entry : byOver.entrySet()) {
            int overRuns = 0;
            int overWickets = 0;
            int legalBallsEnd = 0;
            for (Delivery d : entry.getValue()) {
                overRuns += d.getTotalRuns();
                if (d.isWicket()) overWickets++;
                legalBallsEnd = d.getOverNumber() * 6 + d.getBallInOver();
            }
            cumulative += overRuns;
            double rr = calculateRunRate(cumulative, Math.max(1, legalBallsEnd));
            list.add(new MatchDtos.OverSummaryDto(
                    entry.getKey() + 1,
                    overRuns,
                    cumulative,
                    overWickets,
                    rr
            ));
        }
        return list;
    }

    public static String formatBallBadge(Delivery d) {
        if (d.isWicket()) return "W";
        if ("WIDE".equals(d.getExtraType())) return d.getRunsExtras() > 1 ? d.getRunsExtras() + "Wd" : "Wd";
        if ("NO_BALL".equals(d.getExtraType())) return d.getRunsBatter() > 0 ? (d.getRunsBatter() + 1) + "Nb" : "Nb";
        if ("BYE".equals(d.getExtraType())) return d.getRunsExtras() + "B";
        if ("LEG_BYE".equals(d.getExtraType())) return d.getRunsExtras() + "Lb";
        return String.valueOf(d.getRunsBatter());
    }

    public static MatchDtos.MatchSummaryDto toMatchSummary(Match m, List<Innings> inningsList) {
        Innings active = inningsList.stream()
                .filter(i -> i.getInningsNumber() == m.getCurrentInnings())
                .findFirst()
                .orElse(inningsList.isEmpty() ? null : inningsList.get(0));

        List<MatchDtos.InningsBriefDto> briefs = inningsList.stream()
                .map(i -> new MatchDtos.InningsBriefDto(
                        i.getInningsNumber(),
                        i.getBattingTeam().getShortName(),
                        i.getTotalRuns(),
                        i.getWickets(),
                        formatOvers(i.getLegalBalls()),
                        calculateRunRate(i.getTotalRuns(), i.getLegalBalls()),
                        i.isCompleted()
                ))
                .toList();

        return new MatchDtos.MatchSummaryDto(
                m.getId(),
                m.getTitle(),
                m.getSeriesName(),
                m.getFormat(),
                m.getVenue(),
                m.getStatus(),
                m.isDemo(),
                m.getOversLimit(),
                MatchDtos.TeamDto.from(m.getTeam1()),
                MatchDtos.TeamDto.from(m.getTeam2()),
                m.getCurrentInnings(),
                m.getTargetRuns(),
                m.getResultSummary(),
                m.isSimulatorRunning(),
                active != null ? active.getTotalRuns() : 0,
                active != null ? active.getWickets() : 0,
                active != null ? formatOvers(active.getLegalBalls()) : "0.0",
                briefs
        );
    }

    private static String formatDismissal(Delivery d) {
        String wt = d.getWicketType() != null ? d.getWicketType() : "OUT";
        String bowler = d.getBowler().getName();
        return switch (wt) {
            case "BOWLED" -> "b " + bowler;
            case "LBW" -> "lbw b " + bowler;
            case "CAUGHT" -> "c & b " + bowler;
            case "RUN_OUT" -> "run out";
            case "STUMPED" -> "st b " + bowler;
            default -> "out (" + wt.toLowerCase() + ") b " + bowler;
        };
    }

    public static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    public static List<MatchDtos.FallOfWicketDto> buildFallOfWickets(List<Delivery> deliveries) {
        List<MatchDtos.FallOfWicketDto> fow = new ArrayList<>();
        for (Delivery d : deliveries) {
            if (d.isWicket()) {
                String playerName = d.getDismissedPlayer() != null
                        ? d.getDismissedPlayer().getName()
                        : d.getBatsman().getName();
                fow.add(new MatchDtos.FallOfWicketDto(
                        d.getWicketsAtBall(),
                        d.getScoreAtBall(),
                        d.getOversAtBall(),
                        playerName,
                        d.getSeqNo()
                ));
            }
        }
        return fow;
    }

    public static double calculateWinProbability(
            int inningsNumber,
            int totalRuns,
            int wickets,
            int legalBalls,
            int oversLimit,
            Integer targetRuns
    ) {
        if (legalBalls == 0 && totalRuns == 0 && wickets == 0) {
            return 50.0;
        }
        if (inningsNumber == 1) {
            double rr = calculateRunRate(totalRuns, Math.max(1, legalBalls));
            double prob = 50.0 + (rr - 8.0) * 3.2 - (wickets * 3.5);
            return round2(Math.max(10.0, Math.min(90.0, prob)));
        }
        if (targetRuns == null) {
            return 50.0;
        }
        if (totalRuns >= targetRuns) {
            return 100.0;
        }
        int remainingBalls = Math.max(1, oversLimit * 6 - legalBalls);
        int runsNeeded = targetRuns - totalRuns;
        double rrr = (runsNeeded * 6.0) / remainingBalls;
        double prob = 55.0 - (rrr - 8.5) * 5.0 - (wickets * 4.0);
        return round2(Math.max(5.0, Math.min(95.0, prob)));
    }

    private static class BatterAcc {
        final Player player;
        boolean batted;
        boolean out;
        boolean onStrike;
        int runs;
        int balls;
        int fours;
        int sixes;
        String dismissalText;

        BatterAcc(Player player) {
            this.player = player;
        }
    }

    private static class BowlerAcc {
        final Player player;
        int legalBalls;
        int maidens;
        int runs;
        int wickets;
        int wides;
        int noBalls;

        BowlerAcc(Player player) {
            this.player = player;
        }
    }
}
