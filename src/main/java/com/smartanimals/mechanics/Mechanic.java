package com.smartanimals.mechanics;

import java.util.HashMap;
import java.util.Map;

public enum Mechanic {

    ANIMAL_PANIC("animal_panic", 0xE0A05A, Kind.NORMAL,
            "tip.smartmobs.panic", "tip.smartmobs.panic_generic"),
    STEALTH_APPROACH("stealth_approach", 0xC8B08A, Kind.NORMAL),
    MOB_ALERT("mob_alert", 0x7FB0E8, Kind.NORMAL, "tip.smartmobs.indicator"),
    CAT_WEAPON_FLEE("cat_weapon_flee", 0xD9A87C, Kind.NORMAL),
    CHICKEN_FOX_PANIC("chicken_fox_panic", 0xE8B070, Kind.NORMAL),

    SHEEP_NIGHT_GROUP("sheep_night_group", 0x8AA8D8, Kind.NORMAL),
    SHEEP_STORM_SHELTER("sheep_storm_shelter", 0x7FC8D8, Kind.NORMAL),
    SHEEP_SCARE("sheep_scare", 0xE8D8A8, Kind.NORMAL),

    HORSE_HERD("horse_herd", 0xC0A080, Kind.NORMAL),
    HORSE_EXPLORE("horse_explore", 0xD0B890, Kind.NORMAL),
    HORSE_REACTION("horse_reaction", 0xB89878, Kind.NORMAL),

    CAT_CHEST_PERCH("cat_chest_perch", 0xE0A878, Kind.NORMAL),
    CAT_FURNACE_SLEEP("cat_furnace_sleep", 0xE89870, Kind.NORMAL),
    CAT_HIGH_PLACE("cat_high_place", 0xD8B890, Kind.NORMAL),
    CAT_THUNDER_FLEE("cat_thunder_flee", 0x90A8E0, Kind.NORMAL),
    CAT_WATER_AVOID("cat_water_avoid", 0x80C0D8, Kind.NORMAL),

    CHICKEN_HIGH_GROUND("chicken_high_ground", 0xE8C890, Kind.NORMAL),
    CHICKEN_FENCE_PERCH("chicken_fence_perch", 0xD8C0A0, Kind.NORMAL),

    DOG_PROTECT_OWNER("dog_protect_owner", 0xD09870, Kind.NORMAL),
    DOG_THUNDER_CARPET("dog_thunder_carpet", 0xA0A8D8, Kind.NORMAL),

    COW_MILK_LIMIT("cow_milk_limit", 0xE8E0D0, Kind.NORMAL),

    ZOMBIE_WEAPONS("zombie_weapons", 0xA8B0A0, Kind.NORMAL),
    ZOMBIE_MACE("zombie_mace", 0xC0C6D4, Kind.LETHAL, "tip.smartmobs.zombie_mace"),
    ZOMBIE_AXE("zombie_axe", 0xB8A898, Kind.LETHAL, "tip.smartmobs.zombie_axe"),
    ZOMBIE_SWORD("zombie_sword", 0xC8D0D8, Kind.LETHAL, "tip.smartmobs.zombie_sword"),
    ZOMBIE_SHIELD("zombie_shield", 0x8ED6A5, Kind.NORMAL, "tip.smartmobs.zombie_shield"),
    ZOMBIE_FOLLOW_JUMP("zombie_follow_jump", 0x98A8B8, Kind.NORMAL),
    ZOMBIE_GROUP_ATTACK("zombie_group_attack", 0xA89898, Kind.LETHAL, "tip.smartmobs.zombie_group_attack"),
    UNDEAD_DOORS("undead_doors", 0xB8C0C8, Kind.NORMAL),

    SKELETON_HYBRID("skeleton_hybrid", 0xC0C8D0, Kind.NORMAL),

    UNDEAD_SUN_SHELTER("undead_sun_shelter", 0xE8D080, Kind.NORMAL),

    CREEPER_BLIND_SPOT("creeper_blind_spot", 0x88C070, Kind.LETHAL, "tip.smartmobs.creeper_blind_spot"),

    GOLEM_JUMP_ATTACK("golem_jump_attack", 0xD0D8C8, Kind.NORMAL),

    WITCH_MOVEMENT("witch_movement", 0xB088C8, Kind.NORMAL),
    WITCH_POTION_SPEED("witch_potion_speed", 0xC098D8, Kind.NORMAL),

    BLAZE_COMBAT("blaze_combat", 0xE8A050, Kind.LETHAL, "tip.smartmobs.blaze_combat"),

    PIGLIN_BARTER("piglin_barter", 0xE8C86A, Kind.LOCKED, "tip.smartmobs.piglin_gold"),
    PIGLIN_TRUST("piglin_trust", 0xE0A6C8, Kind.LOCKED, "tip.smartmobs.piglin_trust"),
    PIGLIN_CURSE("piglin_curse", 0xFF2400, Kind.LOCKED, "tip.smartmobs.piglin_curse"),
    GOLD_SAVE("gold_save", 0xF2D06B, Kind.LOCKED, "tip.smartmobs.gold_save"),

    PILLAGER_RETREAT("pillager_retreat", 0x9890B8, Kind.NORMAL),
    PILLAGER_RETARGET("pillager_retarget", 0xA898C8, Kind.NORMAL),

    SPIDER_POISON("spider_poison", 0x90B870, Kind.LETHAL, "tip.smartmobs.spider_poison"),

    WARDEN_RAGE("warden_rage", 0x60A8B8, Kind.LETHAL, "tip.smartmobs.warden_rage"),

    BREEZE_CLONE("breeze_clone", 0x9FD8E8, Kind.NORMAL, "tip.smartmobs.breeze_clone"),
    BREEZE_DEFLECT("breeze_deflect", 0x7FE8D0, Kind.NORMAL, "tip.smartmobs.breeze_deflect"),
    BREEZE_CLING("breeze_cling", 0x88C8D8, Kind.NORMAL),
    WIND_CHARGE_GRAVITY("wind_charge_gravity", 0xA0D8E0, Kind.NORMAL),
    WIND_CHARGE_RICOCHET("wind_charge_ricochet", 0x90E0D8, Kind.NORMAL),

    AXOLOTL_BUCKET("axolotl_bucket", 0xF0A8C8, Kind.NORMAL, "tip.smartmobs.axolotl_bucket"),
    ENDERMAN_DISARM("enderman_disarm", 0x9FD8E8, Kind.NORMAL),
    ENDERMAN_TNT("enderman_tnt", 0xE8C878, Kind.NORMAL),
    SNOW_DRIFT("snow_drift", 0xD8E8F0, Kind.NORMAL),
    SNOWBALL_FALLING_SPIKES("snowball_falling_spikes", 0xB8E8F8, Kind.NORMAL),
    SLIME_STICKY("slime_sticky", 0x9BE36B, Kind.NORMAL);

    public enum Kind {
        NORMAL,
        LETHAL,
        LOCKED
    }

    private static final Mechanic[] VALUES = values();

    private static final Map<String, Mechanic> BY_ID = new HashMap<>();

    private static final Map<String, Mechanic> BY_TIP = new HashMap<>();

    static {
        for (Mechanic mechanic : VALUES) {
            BY_ID.put(mechanic.id, mechanic);
            for (String tip : mechanic.tips) {
                BY_TIP.put(tip, mechanic);
            }
        }
    }

    private final String id;

    private final int accent;

    private final Kind kind;

    private final String[] tips;

    Mechanic(String id, int accent, Kind kind, String... tips) {
        this.id = id;
        this.accent = accent;
        this.kind = kind;
        this.tips = tips;
    }

    public String id() {
        return this.id;
    }

    public int accent() {
        return this.accent;
    }

    public Kind kind() {
        return this.kind;
    }

    public boolean switchable() {
        return this.kind != Kind.LOCKED;
    }

    public String titleKey() {
        return "mechanic.smartanimals." + this.id;
    }

    public String hintKey() {
        return "mechanic.smartanimals." + this.id + ".hint";
    }

    public static Mechanic[] all() {
        return VALUES.clone();
    }

    public static int count() {
        return VALUES.length;
    }

    public static Mechanic byId(String id) {
        return id == null ? null : BY_ID.get(id);
    }

    public static Mechanic fromTip(String tipKey) {
        return tipKey == null ? null : BY_TIP.get(tipKey);
    }
}