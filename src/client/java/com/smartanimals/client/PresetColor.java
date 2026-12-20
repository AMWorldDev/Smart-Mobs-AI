package com.smartanimals.client;

import java.util.Locale;

public final class PresetColor {

    private final String name;
    private final int rgb;
    private final String group;
    private final int rgb2;
    private final String translationKey;

    public PresetColor(String name, int rgb, String group) {
        this(name, rgb, group, -1);
    }

    public PresetColor(String name, int rgb, String group, int rgb2) {
        this.name = name;
        this.rgb = rgb & 0x00FFFFFF;
        this.group = group;

        this.rgb2 = rgb2 < 0 ? -1 : rgb2 & 0x00FFFFFF;
        this.translationKey = "color.smartanimals."
                + name.toLowerCase(Locale.ROOT).replace(' ', '_');
    }

    public String getName() {
        return name;
    }

    public int getRgb() {
        return rgb;
    }

    public boolean isDouble() {
        return rgb2 >= 0;
    }

    public int getRgb2() {
        return rgb2;
    }

    public String getGroup() {
        return group;
    }

    public String getTranslationKey() {
        return translationKey;
    }

    public static final String[] GROUP_NAMES = {
            "Reds",
            "Oranges",
            "Yellows",
            "Greens",
            "Cyans",
            "Blues",
            "Purples",
            "Pinks",
            "Dark",
            "Doubles"
    };

    public static final PresetColor[] PRESET_COLORS = {
            new PresetColor("Crimson",    0xDC143C, "Reds"),
            new PresetColor("Scarlet",    0xFF2400, "Reds"),
            new PresetColor("Ruby",       0xE0115F, "Reds"),
            new PresetColor("Blood Red",  0x8B0000, "Reds"),

            new PresetColor("Orange",     0xFFA500, "Oranges"),
            new PresetColor("Amber",      0xFFBF00, "Oranges"),
            new PresetColor("Pumpkin",    0xFF7518, "Oranges"),
            new PresetColor("Peach",      0xFFDAB9, "Oranges"),
            new PresetColor("Bronze",     0xCD7F32, "Oranges"),

            new PresetColor("Golden",     0xFFD700, "Yellows"),
            new PresetColor("Lemon",      0xFFF44F, "Yellows"),
            new PresetColor("Goldenrod",  0xDAA520, "Yellows"),
            new PresetColor("Sunflower",  0xFFC125, "Yellows"),

            new PresetColor("Lime",       0x00FF00, "Greens"),
            new PresetColor("Emerald",    0x50C878, "Greens"),
            new PresetColor("Forest",     0x228B22, "Greens"),
            new PresetColor("Mint",       0x98FB98, "Greens"),
            new PresetColor("Jade",       0x00A86B, "Greens"),

            new PresetColor("Teal",       0x008080, "Cyans"),
            new PresetColor("Cyan",       0x00FFFF, "Cyans"),
            new PresetColor("Aqua",       0x7FFFD4, "Cyans"),
            new PresetColor("Ice",        0x90FFFF, "Cyans"),
            new PresetColor("Frost",      0xE0FFFF, "Cyans"),

            new PresetColor("Blue",       0x0000FF, "Blues"),
            new PresetColor("Sky",        0x87CEEB, "Blues"),
            new PresetColor("Ocean",      0x1C71A8, "Blues"),
            new PresetColor("Royal Blue", 0x4169E1, "Blues"),
            new PresetColor("Navy",       0x000080, "Blues"),

            new PresetColor("Indigo",     0x4B0082, "Purples"),
            new PresetColor("Violet",     0xEE82EE, "Purples"),
            new PresetColor("Purple",     0x800080, "Purples"),
            new PresetColor("Amethyst",   0x9966CC, "Purples"),
            new PresetColor("Lilac",      0xE6E6FA, "Purples"),

            new PresetColor("Magenta",    0xFF00FF, "Pinks"),
            new PresetColor("Fuchsia",    0xFF00FF, "Pinks"),
            new PresetColor("Pink",       0xFFC0CB, "Pinks"),
            new PresetColor("Rose",       0xFF007F, "Pinks"),
            new PresetColor("Strawberry", 0xFC5A5A, "Pinks"),

            new PresetColor("Charcoal",   0x36454F, "Dark"),
            new PresetColor("Black",      0x000000, "Dark"),
            new PresetColor("Obsidian",   0x0A0A0A, "Dark"),
            new PresetColor("Dark Gray",  0x808080, "Dark"),
            new PresetColor("Gunmetal",   0x2B3244, "Dark"),

            new PresetColor("White",      0xFFFFFF, "Doubles"),
            new PresetColor("Silver",     0xC0C0C0, "Doubles"),
            new PresetColor("Light Gray", 0xD3D3D3, "Doubles"),
            new PresetColor("Copper",     0xB87333, "Doubles"),
            new PresetColor("Platinum",   0xE5E4E2, "Doubles"),
            new PresetColor("Neon",       0x39FF14, "Doubles"),
            new PresetColor("Void",       0x020202, "Doubles"),
            new PresetColor("Mystic",     0x9966CC, "Doubles"),
            new PresetColor("Aurora",     0x7FFFD4, "Doubles"),
            new PresetColor("Sunset",     0xFF8C00, "Doubles"),

            new PresetColor("Blue Wave",   0x0F52BA, "Blues"),
            new PresetColor("Amber Tide", 0xFF6B35, "Oranges"),
            new PresetColor("Terracotta", 0xE2725B, "Reds"),
            new PresetColor("Periwinkle", 0x8E9CC0, "Blues"),
            new PresetColor("Sage",       0x9CAF88, "Greens"),
            new PresetColor("Blush",      0xF4C2C2, "Pinks"),
            new PresetColor("Slate",      0x708090, "Dark"),
            new PresetColor("Coral",      0xFF7F50, "Oranges"),
            new PresetColor("Lavender",   0xE6E6FA, "Purples"),
            new PresetColor("Chartreuse", 0x7FFF00, "Greens"),
            new PresetColor("Maroon",     0x800000, "Reds"),
            new PresetColor("Turquoise",  0x40E0D0, "Cyans"),

            new PresetColor("Sunset Blaze", 0xFF8C00, "Doubles", 0xDC143C),
            new PresetColor("Frostbite",    0x90FFFF, "Doubles", 0x0000FF),
            new PresetColor("Toxic",        0x39FF14, "Doubles", 0x00A86B),
            new PresetColor("Royal",        0x4B0082, "Doubles", 0xFFD700),
            new PresetColor("Candy",        0xFF007F, "Doubles", 0xFFC0CB),
            new PresetColor("Seafoam",      0x00FFFF, "Doubles", 0x00FF00),
            new PresetColor("Magma",        0xFF2400, "Doubles", 0xFFBF00),
            new PresetColor("Nightfall",    0x000080, "Doubles", 0x4B0082),
            new PresetColor("Emerald Gold", 0x50C878, "Doubles", 0xFFD700),
            new PresetColor("Violet Rose",  0x800080, "Doubles", 0xFF007F),
            new PresetColor("Fire Storm",   0xFF4500, "Doubles", 0xFFD700),
            new PresetColor("Ice Fire",     0x00FFFF, "Doubles", 0xFF2400),
            new PresetColor("Ultraviolet",  0x7F00FF, "Doubles", 0xFF00FF),
            new PresetColor("Lagoon",       0x00A86B, "Doubles", 0x1C71A8),
            new PresetColor("Bumblebee",    0xFFD700, "Doubles", 0x000000),
            new PresetColor("Cotton Candy", 0xFFC0CB, "Doubles", 0x87CEEB),
            new PresetColor("Venom",        0x39FF14, "Doubles", 0x4B0082),
            new PresetColor("Lava",         0xFF7518, "Doubles", 0x8B0000),
            new PresetColor("Glacier",      0xE0FFFF, "Doubles", 0x4169E1),
            new PresetColor("Sunbeam",      0xFFF44F, "Doubles", 0xFFA500),
            new PresetColor("Candy Cane",   0xD90429, "Doubles", 0xFFFFFF)
    };

    public static final int[] COLORS = new int[PRESET_COLORS.length];
    public static final String[] COLOR_NAMES = new String[PRESET_COLORS.length];
    public static final String[] COLOR_KEYS = new String[PRESET_COLORS.length];

    static {
        for (int i = 0; i < PRESET_COLORS.length; i++) {
            COLORS[i] = PRESET_COLORS[i].getRgb();
            COLOR_NAMES[i] = PRESET_COLORS[i].getName();
            COLOR_KEYS[i] = PRESET_COLORS[i].getTranslationKey();
        }
    }

}