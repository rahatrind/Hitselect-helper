package dev.rahatrind.hitselecthelper;

enum ExecutionMode {
    MANUAL,
    AUTO,
    SMART;

    ExecutionMode next() {
        return values()[(ordinal() + 1) % values().length];
    }
}

enum Feature {
    TIMING_HELPER("Timing", false),
    COOLDOWN_SYNC("Cooldown", false),
    HIT_STOP("Hit-stop", false),
    AUTO_WTAP("Sprint reset", false),
    STRAFE_SMOOTHING("Strafe", false),
    HOTBAR_RETURN("Hotbar return", false),
    INPUT_QUEUING("Input queue", false),
    AUTO_OPTIMIZATION("Optimize", false),
    CPS_RHYTHM("CPS rhythm", false),
    PLAYERS_ONLY("Players only", false),
    JUMP_RESET("Jump cue", false),
    SHIELD_CUE("Cooldown cue", false),
    SHIELD_HELPER("Shield cue", false),
    COMBO_LIMITER("Click limit", false),
    PING_COMPENSATION("Ping timing", false),
    CRIT_TIMING("Crit cue", false),
    AUTO_DRAIN("Drain", true),
    MLG("MLG bucket", true),
    AUTO_LAVA("Lava helper", true),
    TRAP_ESCAPE("Web escape", true),
    SMART_HEALING("Heal swap", true),
    AUTO_EXTINGUISH("Extinguish", true),
    PROJECTILE_SWAP("Projectile", true),
    DURABILITY_CUE("Durability", true),
    KIT_DETECTOR("Kit detect", false),
    SWORD_ASSIST("Sword cue", false),
    MACE_ASSIST("Mace assist", false),
    CRIT_SELECTOR("Crit cue", false),
    WEB_ASSIST("Web swap", false),
    FINISHER_ASSIST("Finisher cue", false),
    CLUTCH_ASSIST("Clutch swap", false),
    WIND_CHARGE_SWAP("Wind swap", false),
    RETREAT_ASSIST("Retreat", false),
    TACTICAL_ADVISOR("AI advisor", false),
    AIM_CUE("Aim cue", false);

    final String label;
    final boolean uhc;

    Feature(String label, boolean uhc) {
        this.label = label;
        this.uhc = uhc;
    }

}

enum KitProfile {
    SWORD,
    MACE,
    UHC,
    POT,
    SMP,
    CUSTOM;

    KitProfile next() {
        return values()[(ordinal() + 1) % values().length];
    }
}
