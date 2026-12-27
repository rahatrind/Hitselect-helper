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
    TIMING_HELPER("HitSelect timing", false),
    COOLDOWN_SYNC("Cooldown sync", false),
    HIT_STOP("Hit-stop guard", false),
    AUTO_WTAP("Sprint reset helper", false),
    STRAFE_SMOOTHING("Strafe smoothing", false),
    HOTBAR_RETURN("Hotbar return", false),
    INPUT_QUEUING("Input queue", false),
    AUTO_OPTIMIZATION("Auto-optimization", false),
    CPS_RHYTHM("CPS rhythm", false),
    PLAYERS_ONLY("Players only", false),
    JUMP_RESET("Jump reset cue", false),
    SHIELD_CUE("Cooldown sound cue", false),
    SHIELD_HELPER("Shield timing helper", false),
    COMBO_LIMITER("Combo / click limiter", false),
    PING_COMPENSATION("Ping timing helper", false),
    CRIT_TIMING("Critical timing cue", false),
    AUTO_DRAIN("Auto drain", true),
    MLG("Water bucket / MLG", true),
    AUTO_LAVA("Auto lava helper", true),
    TRAP_ESCAPE("Cobweb escape", true),
    SMART_HEALING("Smart healing swap", true),
    AUTO_EXTINGUISH("Auto-extinguish", true),
    PROJECTILE_SWAP("Rod / projectile swap", true),
    DURABILITY_CUE("Durability cue", true);

    final String label;
    final boolean uhc;

    Feature(String label, boolean uhc) {
        this.label = label;
        this.uhc = uhc;
    }
}
