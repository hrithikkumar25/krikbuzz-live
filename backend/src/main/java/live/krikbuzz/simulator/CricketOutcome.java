package live.krikbuzz.simulator;

public record CricketOutcome(
        int runsBatter,
        int runsExtras,
        String extraType,
        boolean legalBall,
        boolean wicket,
        String wicketType
) {
    public static CricketOutcome dot() {
        return new CricketOutcome(0, 0, null, true, false, null);
    }

    public static CricketOutcome runs(int r) {
        return new CricketOutcome(r, 0, null, true, false, null);
    }

    public static CricketOutcome wide(int extras) {
        return new CricketOutcome(0, extras, "WIDE", false, false, null);
    }

    public static CricketOutcome noBall(int batterRuns) {
        return new CricketOutcome(batterRuns, 1, "NO_BALL", false, false, null);
    }

    public static CricketOutcome legBye(int extras) {
        return new CricketOutcome(0, extras, "LEG_BYE", true, false, null);
    }

    public static CricketOutcome wicket(String wicketType) {
        return new CricketOutcome(0, 0, null, true, true, wicketType);
    }
}
