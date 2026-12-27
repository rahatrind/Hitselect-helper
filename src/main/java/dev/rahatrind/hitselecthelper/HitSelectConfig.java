package dev.rahatrind.hitselecthelper;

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
    int minDelayMs = 20;
    int maxDelayMs = 60;
    int sprintResetMs = 70;
    int targetCps = 8;
    int strafeSmoothingMs = 35;
    int queueWindowMs = 1_000;
    int fpsThreshold = 30;

    void normalize() {
        minDelayMs = clamp(minDelayMs, 0, 500);
        maxDelayMs = clamp(maxDelayMs, 0, 500);
        sprintResetMs = clamp(sprintResetMs, 0, 250);
        targetCps = clamp(targetCps, 1, 20);
        strafeSmoothingMs = clamp(strafeSmoothingMs, 0, 150);
        queueWindowMs = clamp(queueWindowMs, 50, 1_500);
        fpsThreshold = clamp(fpsThreshold, 15, 120);
        if (mode == null) {
            mode = HitSelectMode.MANUAL_HELPER;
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
        copy.minDelayMs = minDelayMs;
        copy.maxDelayMs = maxDelayMs;
        copy.sprintResetMs = sprintResetMs;
        copy.targetCps = targetCps;
        copy.strafeSmoothingMs = strafeSmoothingMs;
        copy.queueWindowMs = queueWindowMs;
        copy.fpsThreshold = fpsThreshold;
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
