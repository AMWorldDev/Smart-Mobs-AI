package com.smartanimals.ai.panic;

public final class PlayerThreatEvaluator {

    public record Intervals(int active, int low, int idle) {
    }

    public record Assessment(
            IntentState intent,
            int scanIntervalTicks,
            boolean immediateProximity,
            String reason
    ) {
    }

    private static final int CLOSE = 0;
    private static final int APPROACH = 1;
    private static final int RESUMING = 2;
    private static final int IDLE = 3;
    private static final int LOW = 4;
    private static final int LOOK_AWAY = 5;
    private static final int ARMED = 6;
    private static final int ACTIVE = 7;

    private PlayerThreatEvaluator() {
    }

    public static int scanInterval(
            PlayerActivityState activity,
            IntentState intent,
            boolean closeProximity,
            boolean armed,
            double distSq,
            double detectionRadius,
            Intervals intervals,
            boolean outsideLookCone
    ) {
        return interval(decide(activity, intent, closeProximity, armed, distSq, detectionRadius, outsideLookCone),
                intervals);
    }

    public static Assessment evaluate(
            PlayerActivityState activity,
            IntentState intent,
            boolean closeProximity,
            boolean armed,
            double distSq,
            double detectionRadius,
            Intervals intervals,
            boolean outsideLookCone
    ) {
        int code = decide(activity, intent, closeProximity, armed, distSq, detectionRadius, outsideLookCone);
        return new Assessment(intent, interval(code, intervals), code == CLOSE, reason(code, armed));
    }

    private static int decide(
            PlayerActivityState activity,
            IntentState intent,
            boolean closeProximity,
            boolean armed,
            double distSq,
            double detectionRadius,
            boolean outsideLookCone
    ) {
        if (closeProximity) {
            return CLOSE;
        }
        if (intent == IntentState.RUNNING_TOWARD
                || intent == IntentState.LOOKING_AND_MOVING_TOWARD
                || intent == IntentState.MOVING_TOWARD) {
            return APPROACH;
        }
        if (activity == PlayerActivityState.RESUMING) {
            return RESUMING;
        }
        if (activity == PlayerActivityState.IDLE
                && (intent == IntentState.STATIONARY
                || intent == IntentState.MOVING_AWAY
                || intent == IntentState.UNKNOWN)) {
            return IDLE;
        }
        if (activity == PlayerActivityState.LOW_ACTIVITY
                || activity == PlayerActivityState.INTERACTING) {
            return LOW;
        }

        if (outsideLookCone && !armed
                && (intent == IntentState.STATIONARY
                || intent == IntentState.MOVING_AWAY
                || intent == IntentState.MOVING_PAST)) {
            return LOOK_AWAY;
        }
        if (armed && distSq <= detectionRadius * detectionRadius) {
            return ARMED;
        }
        return ACTIVE;
    }

    private static int interval(int code, Intervals intervals) {
        return switch (code) {
            case IDLE -> intervals.idle();
            case LOW, LOOK_AWAY -> intervals.low();
            default -> intervals.active();
        };
    }

    private static String reason(int code, boolean armed) {
        return switch (code) {
            case CLOSE -> "close_proximity";
            case APPROACH -> armed ? "armed_approach" : "approach";
            case RESUMING -> "resuming";
            case IDLE -> "idle_player";
            case LOW -> "low_activity";
            case LOOK_AWAY -> "look_away";
            case ARMED -> "armed_in_range";
            default -> "active_player";
        };
    }
}