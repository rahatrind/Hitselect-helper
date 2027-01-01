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
    DURABILITY_CUE("Durability cue", true),
    KIT_DETECTOR("Kit detector", false),
    SWORD_ASSIST("Sword reach / cooldown cue", false),
    MACE_ASSIST("Mace fall timing helper", false),
    CRIT_SELECTOR("Crit / sprint timing cue", false),
    WEB_ASSIST("Cobweb quick-swap", false),
    FINISHER_ASSIST("Finisher timing cue", false),
    CLUTCH_ASSIST("Clutch quick-swap", false),
    WIND_CHARGE_SWAP("Wind charge quick-swap", false),
    RETREAT_ASSIST("Low-health retreat swap", false);

    final String label;
    final boolean uhc;

    Feature(String label, boolean uhc) {
        this.label = label;
        this.uhc = uhc;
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
}
