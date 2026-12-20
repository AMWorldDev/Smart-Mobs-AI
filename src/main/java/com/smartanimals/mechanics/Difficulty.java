package com.smartanimals.mechanics;

public final class Difficulty {

    public enum Preset {
        BASIC("basic", 1.0D, false, false),
        NORMAL("normal", 1.0D, true, false);

        private final String id;
        private final double defaultEase;
        private final boolean mechanicsLocked;
        private final boolean easeAdjustable;

        Preset(String id, double defaultEase, boolean mechanicsLocked, boolean easeAdjustable) {
            this.id = id;
            this.defaultEase = defaultEase;
            this.mechanicsLocked = mechanicsLocked;
            this.easeAdjustable = easeAdjustable;
        }

        public String id() {
            return id;
        }

        public double defaultEase() {
            return defaultEase;
        }

        public boolean mechanicsLocked() {
            return mechanicsLocked;
        }

        public boolean easeAdjustable() {
            return easeAdjustable;
        }

        public static Preset byId(String id) {

            if ("easy".equals(id)) {
                return BASIC;
            }
            if (id != null) {
                for (Preset preset : values()) {
                    if (preset.id.equals(id)) {
                        return preset;
                    }
                }
            }
            return null;
        }
    }

    public static final double MIN_EASE = 1.0D;
    public static final double MAX_EASE = 3.0D;

    public static final double MIN_ANIMAL_SPEED = 0.10D;

    public static final double MAX_BARTER_BOOST = 1.3D;

    private static volatile Preset preset = Preset.NORMAL;
    private static volatile double ease = 1.0D;

    private Difficulty() {
    }

    public static void reload() {
        Preset stored = Preset.byId(MechanicStore.difficultyPreset());
        if (stored == null) {
            stored = Preset.NORMAL;
        }
        preset = stored;
        ease = stored.easeAdjustable ? clamp(MechanicStore.difficultyEase()) : stored.defaultEase;
    }

    public static Preset preset() {
        return preset;
    }

    public static double ease() {
        return ease;
    }

    public static boolean mechanicsLocked() {
        return preset.mechanicsLocked;
    }

    public static boolean easeAdjustable() {
        return preset.easeAdjustable;
    }

    public static double animalSpeedMultiplier() {
        double speed = ease <= 2.0D
                ? 1.0D - 0.50D * (ease - 1.0D)
                : 0.50D - 0.40D * (ease - 2.0D);
        return Math.max(MIN_ANIMAL_SPEED, Math.min(1.0D, speed));
    }

    public static double discountChanceMultiplier() {
        return Math.min(1.0D + 0.15D * (ease - 1.0D), MAX_BARTER_BOOST);
    }

    public static double rareChanceMultiplier() {
        return Math.min(1.0D + 0.15D * (ease - 1.0D), MAX_BARTER_BOOST);
    }

    public static void set(Preset next, double requestedEase) {
        if (next == null) {
            return;
        }
        double value = next.easeAdjustable ? clamp(requestedEase) : next.defaultEase;
        MechanicStore.setDifficulty(next.id, value);
        preset = next;
        ease = value;
    }

    public static void selectPreset(Preset next) {
        if (next != null) {
            set(next, next.defaultEase);
        }
    }

    public static void setEase(double value) {
        set(preset, value);
    }

    public static double clamp(double value) {
        if (Double.isNaN(value)) {
            return MIN_EASE;
        }
        return Math.max(MIN_EASE, Math.min(MAX_EASE, value));
    }
}