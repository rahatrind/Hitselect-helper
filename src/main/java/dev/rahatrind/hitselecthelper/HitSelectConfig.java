package dev.rahatrind.hitselecthelper;

import java.util.HashMap;
import java.util.Map;

final class HitSelectConfig {
    boolean masterEnabled = true;
    boolean timingHelper = true;
    boolean cooldownSync;
    boolean hitStop;
    boolean autoWTap;
    boolean strafeSmoothing;
    boolean smartHotbarReturn;
    boolean inputQueuing;
    boolean autoOptimization = true;
    boolean playersOnly = true;
    boolean cpsRhythm;
    HitSelectMode mode = HitSelectMode.MANUAL_HELPER;
    boolean jumpReset;
    boolean shieldCue;
    boolean shieldHelper;
    boolean comboLimiter;
    boolean pingCompensation;
    boolean critTiming;
    boolean uhcMasterEnabled = true;
    boolean autoDrain;
    boolean mlg;
    boolean autoLava;
    boolean trapEscape;
    boolean smartHealing;
    boolean autoExtinguish;
    boolean projectileSwap;
    boolean durabilityCue;
    boolean autoFightMasterEnabled = true;
    boolean kitDetector;
    boolean swordAssist;
    boolean maceAssist;
    boolean critSelector;
    boolean webAssist;
    boolean finisherAssist;
    boolean clutchAssist;
    boolean windChargeSwap;
    boolean retreatAssist;
    boolean tacticalAdvisor;
    boolean aimCue;
    int finisherHealth = 6;
    int retreatHealth = 6;
    ExecutionMode globalExecutionMode = ExecutionMode.MANUAL;
    Map<String, ExecutionMode> executionModes = new HashMap<>();
    KitProfile kitProfile = KitProfile.CUSTOM;
    int minDelayMs = 20;
    int maxDelayMs = 60;
    int sprintResetMs = 70;
    int targetCps = 8;
    int strafeSmoothingMs = 35;
    int queueWindowMs = 1_000;
    int fpsThreshold = 30;
    int mlgFallDistance = 8;
    int healingHealth = 10;
    int lavaDelayMs = 150;
    int durabilityPercent = 20;

    void normalize() {
        minDelayMs = clamp(minDelayMs, 0, 500);
        maxDelayMs = clamp(maxDelayMs, 0, 500);
        sprintResetMs = clamp(sprintResetMs, 0, 250);
        targetCps = clamp(targetCps, 1, 20);
        strafeSmoothingMs = clamp(strafeSmoothingMs, 0, 150);
        queueWindowMs = clamp(queueWindowMs, 50, 1_500);
        fpsThreshold = clamp(fpsThreshold, 15, 120);
        mlgFallDistance = clamp(mlgFallDistance, 3, 40);
        healingHealth = clamp(healingHealth, 1, 20);
        lavaDelayMs = clamp(lavaDelayMs, 0, 1_000);
        durabilityPercent = clamp(durabilityPercent, 5, 50);
        finisherHealth = clamp(finisherHealth, 1, 20);
        retreatHealth = clamp(retreatHealth, 1, 20);
        if (mode == null) {
            mode = HitSelectMode.MANUAL_HELPER;
        }
        if (globalExecutionMode == null) {
            globalExecutionMode = ExecutionMode.MANUAL;
        }
        if (kitProfile == null) {
            kitProfile = KitProfile.CUSTOM;
        }
        if (executionModes == null) {
            executionModes = new HashMap<>();
        }
        for (Feature feature : Feature.values()) {
            if (executionModes.get(feature.name()) == null) {
                executionModes.put(feature.name(), globalExecutionMode);
            }
        }
    }

    ExecutionMode executionMode(Feature feature) {
        ExecutionMode value = executionModes.get(feature.name());
        return value == null ? ExecutionMode.MANUAL : value;
    }

    void setExecutionMode(Feature feature, ExecutionMode mode) {
        executionModes.put(feature.name(), mode);
    }

    boolean isEnabled(Feature feature) {
        return switch (feature) {
            case TIMING_HELPER -> timingHelper;
            case COOLDOWN_SYNC -> cooldownSync;
            case HIT_STOP -> hitStop;
            case AUTO_WTAP -> autoWTap;
            case STRAFE_SMOOTHING -> strafeSmoothing;
            case HOTBAR_RETURN -> smartHotbarReturn;
            case INPUT_QUEUING -> inputQueuing;
            case AUTO_OPTIMIZATION -> autoOptimization;
            case CPS_RHYTHM -> cpsRhythm;
            case PLAYERS_ONLY -> playersOnly;
            case JUMP_RESET -> jumpReset;
            case SHIELD_CUE -> shieldCue;
            case SHIELD_HELPER -> shieldHelper;
            case COMBO_LIMITER -> comboLimiter;
            case PING_COMPENSATION -> pingCompensation;
            case CRIT_TIMING -> critTiming;
            case AUTO_DRAIN -> autoDrain;
            case MLG -> mlg;
            case AUTO_LAVA -> autoLava;
            case TRAP_ESCAPE -> trapEscape;
            case SMART_HEALING -> smartHealing;
            case AUTO_EXTINGUISH -> autoExtinguish;
            case PROJECTILE_SWAP -> projectileSwap;
            case DURABILITY_CUE -> durabilityCue;
            case KIT_DETECTOR -> kitDetector;
            case SWORD_ASSIST -> swordAssist;
            case MACE_ASSIST -> maceAssist;
            case CRIT_SELECTOR -> critSelector;
            case WEB_ASSIST -> webAssist;
            case FINISHER_ASSIST -> finisherAssist;
            case CLUTCH_ASSIST -> clutchAssist;
            case WIND_CHARGE_SWAP -> windChargeSwap;
            case RETREAT_ASSIST -> retreatAssist;
            case TACTICAL_ADVISOR -> tacticalAdvisor;
            case AIM_CUE -> aimCue;
        };
    }

    void setEnabled(Feature feature, boolean enabled) {
        switch (feature) {
            case TIMING_HELPER -> timingHelper = enabled;
            case COOLDOWN_SYNC -> cooldownSync = enabled;
            case HIT_STOP -> hitStop = enabled;
            case AUTO_WTAP -> autoWTap = enabled;
            case STRAFE_SMOOTHING -> strafeSmoothing = enabled;
            case HOTBAR_RETURN -> smartHotbarReturn = enabled;
            case INPUT_QUEUING -> inputQueuing = enabled;
            case AUTO_OPTIMIZATION -> autoOptimization = enabled;
            case CPS_RHYTHM -> cpsRhythm = enabled;
            case PLAYERS_ONLY -> playersOnly = enabled;
            case JUMP_RESET -> jumpReset = enabled;
            case SHIELD_CUE -> shieldCue = enabled;
            case SHIELD_HELPER -> shieldHelper = enabled;
            case COMBO_LIMITER -> comboLimiter = enabled;
            case PING_COMPENSATION -> pingCompensation = enabled;
            case CRIT_TIMING -> critTiming = enabled;
            case AUTO_DRAIN -> autoDrain = enabled;
            case MLG -> mlg = enabled;
            case AUTO_LAVA -> autoLava = enabled;
            case TRAP_ESCAPE -> trapEscape = enabled;
            case SMART_HEALING -> smartHealing = enabled;
            case AUTO_EXTINGUISH -> autoExtinguish = enabled;
            case PROJECTILE_SWAP -> projectileSwap = enabled;
            case DURABILITY_CUE -> durabilityCue = enabled;
            case KIT_DETECTOR -> kitDetector = enabled;
            case SWORD_ASSIST -> swordAssist = enabled;
            case MACE_ASSIST -> maceAssist = enabled;
            case CRIT_SELECTOR -> critSelector = enabled;
            case WEB_ASSIST -> webAssist = enabled;
            case FINISHER_ASSIST -> finisherAssist = enabled;
            case CLUTCH_ASSIST -> clutchAssist = enabled;
            case WIND_CHARGE_SWAP -> windChargeSwap = enabled;
            case RETREAT_ASSIST -> retreatAssist = enabled;
            case TACTICAL_ADVISOR -> tacticalAdvisor = enabled;
            case AIM_CUE -> aimCue = enabled;
        }
    }

    HitSelectConfig copy() {
        HitSelectConfig copy = new HitSelectConfig();
        copy.masterEnabled = masterEnabled;
        copy.timingHelper = timingHelper;
        copy.cooldownSync = cooldownSync;
        copy.hitStop = hitStop;
        copy.autoWTap = autoWTap;
        copy.strafeSmoothing = strafeSmoothing;
        copy.smartHotbarReturn = smartHotbarReturn;
        copy.inputQueuing = inputQueuing;
        copy.autoOptimization = autoOptimization;
        copy.playersOnly = playersOnly;
        copy.cpsRhythm = cpsRhythm;
        copy.mode = mode;
        copy.jumpReset = jumpReset;
        copy.shieldCue = shieldCue;
        copy.shieldHelper = shieldHelper;
        copy.comboLimiter = comboLimiter;
        copy.pingCompensation = pingCompensation;
        copy.critTiming = critTiming;
        copy.uhcMasterEnabled = uhcMasterEnabled;
        copy.autoDrain = autoDrain;
        copy.mlg = mlg;
        copy.autoLava = autoLava;
        copy.trapEscape = trapEscape;
        copy.smartHealing = smartHealing;
        copy.autoExtinguish = autoExtinguish;
        copy.projectileSwap = projectileSwap;
        copy.durabilityCue = durabilityCue;
        copy.autoFightMasterEnabled = autoFightMasterEnabled;
        copy.kitDetector = kitDetector;
        copy.swordAssist = swordAssist;
        copy.maceAssist = maceAssist;
        copy.critSelector = critSelector;
        copy.webAssist = webAssist;
        copy.finisherAssist = finisherAssist;
        copy.clutchAssist = clutchAssist;
        copy.windChargeSwap = windChargeSwap;
        copy.retreatAssist = retreatAssist;
        copy.tacticalAdvisor = tacticalAdvisor;
        copy.aimCue = aimCue;
        copy.finisherHealth = finisherHealth;
        copy.retreatHealth = retreatHealth;
        copy.globalExecutionMode = globalExecutionMode;
        copy.executionModes = new HashMap<>(executionModes);
        copy.kitProfile = kitProfile;
        copy.minDelayMs = minDelayMs;
        copy.maxDelayMs = maxDelayMs;
        copy.sprintResetMs = sprintResetMs;
        copy.targetCps = targetCps;
        copy.strafeSmoothingMs = strafeSmoothingMs;
        copy.queueWindowMs = queueWindowMs;
        copy.fpsThreshold = fpsThreshold;
        copy.mlgFallDistance = mlgFallDistance;
        copy.healingHealth = healingHealth;
        copy.lavaDelayMs = lavaDelayMs;
        copy.durabilityPercent = durabilityPercent;
        return copy;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}

enum HitSelectMode {
    PAUSE,
    BURST,
    MANUAL_HELPER
}
