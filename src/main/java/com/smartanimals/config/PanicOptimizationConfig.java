package com.smartanimals.config;

public final class PanicOptimizationConfig {

    private PanicOptimizationConfig() {
    }

    public static boolean ENABLED = true;

    public static double CROWD_RECT_RADIUS = 4.0D;

    public static double CROWD_Y_TOLERANCE = 3.0D;

    public static double CROWD_CELL_SIZE = 8.0D;

    public static double CROWD_LINK_DISTANCE = 6.0D;

    public static double CROWD_MAX_EXTENT = 14.0D;

    public static double CROWD_MAX_CENTER_DISTANCE = 8.0D;

    public static int CROWD_ACTIVATE_MEMBERS = 4;

    public static int CROWD_DEACTIVATE_MEMBERS = 2;

    public static int FORMATION_INTERVAL_TICKS = 10;

    public static double CENTER_RECOMPUTE_DISTANCE = 1.0D;

    public static double CROWD_STRUCTURE_MOVE = 1.0D;

    public static double CROWD_TELEPORT_DISTANCE = 8.0D;

    public static int SCHEDULER_GROUPS_PER_TICK = 4;

    public static int THREAT_SIGNAL_MAX_AGE_TICKS = 20;

    public static int ACTIVE_SCAN_INTERVAL_TICKS = 1;

    public static int LOW_ACTIVITY_SCAN_INTERVAL_TICKS = 4;

    public static int IDLE_SCAN_INTERVAL_TICKS = 10;

    public static int AFK_THRESHOLD_TICKS = 1200;

    public static int LOW_ACTIVITY_AFTER_TICKS = 100;

    public static int RESUMING_DURATION_TICKS = 20;

    public static double MOVE_EPSILON = 0.03D;

    public static int INTENT_HISTORY_SAMPLES = 10;

    public static double INTENT_RUN_SPEED = 0.25D;

    public static double INTENT_STATIONARY_SPEED = 0.02D;

    public static double INTENT_TOWARD_DOT = 0.5D;

    public static double LOOK_DOT_THRESHOLD = 0.7071D;

    public static double CLOSE_PROXIMITY_RADIUS = 2.0D;

    public static int OBSTACLE_RETRY_INTERVAL_TICKS = 10;

    public static double OBSTACLE_SHARE_RADIUS = 6.0D;
}