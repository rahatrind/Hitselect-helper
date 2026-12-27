package dev.rahatrind.hitselecthelper;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;

import java.util.concurrent.ThreadLocalRandom;

final class HitSelectEngine {
    private static final long TICK_STALL_NANOS = 80_000_000L;

    private static Entity queuedTarget;
    private static long queuedAtMs;
    private static long queuedUntilMs;
    private static Entity burstTarget;
    private static int burstRemaining;
    private static long burstNextAtMs;
    private static long burstUntilMs;
    private static long nextCpsAtMs;
    private static long previousTickNanos;
    private static long throttleUntilMs;
    private static long sprintResetUntilMs;
    private static boolean sprintResetRequested;
    private static boolean restoreSprint;
    private static boolean dispatchingQueuedAttack;
    private static boolean counterCuePending;
    private static int previousHurtTime;
    private static int tickCount;
    private static int lastSelectedSlot = -1;
    private static int previousSelectedSlot = -1;
    private static int returnSlot = -1;
    private static int usedSlot = -1;
    private static boolean wasUsingConsumable;
    private static int lastStrafeDirection;
    private static long strafeBlockedUntilMs;
    private static boolean leftWasSuppressed;
    private static boolean rightWasSuppressed;

    private HitSelectEngine() {
    }

    static void onStartTick(Minecraft client) {
        KeyMapping left = client.options.keyLeft;
        KeyMapping right = client.options.keyRight;
        boolean leftDown = isPhysicalKeyboardKeyDown(client, left);
        boolean rightDown = isPhysicalKeyboardKeyDown(client, right);

        if (leftWasSuppressed || rightWasSuppressed) {
            left.setDown(leftDown);
            right.setDown(rightDown);
            leftWasSuppressed = false;
            rightWasSuppressed = false;
        }

        HitSelectConfig config = HitSelectHelperClient.CONFIG;
        if (!config.masterEnabled || !config.strafeSmoothing || client.screen != null || client.player == null
                || KeyBindingHelper.getBoundKeyOf(left).getType() != InputConstants.Type.KEYSYM
                || KeyBindingHelper.getBoundKeyOf(right).getType() != InputConstants.Type.KEYSYM) {
            lastStrafeDirection = 0;
            strafeBlockedUntilMs = 0L;
            return;
        }

        long nowMs = System.nanoTime() / 1_000_000L;
        int direction = leftDown == rightDown ? 0 : (leftDown ? -1 : 1);
        if (direction == 0) {
            lastStrafeDirection = 0;
            strafeBlockedUntilMs = 0L;
            return;
        }

        if (lastStrafeDirection != 0 && direction != lastStrafeDirection && nowMs >= strafeBlockedUntilMs) {
            strafeBlockedUntilMs = nowMs + config.strafeSmoothingMs;
        }
        lastStrafeDirection = direction;

        if (nowMs < strafeBlockedUntilMs) {
            if (direction < 0) {
                left.setDown(false);
                leftWasSuppressed = true;
            } else {
                right.setDown(false);
                rightWasSuppressed = true;
            }
        }
    }

    static InteractionResult onAttack(Player player, Level world, InteractionHand hand, Entity target, EntityHitResult hitResult) {
        Minecraft client = Minecraft.getInstance();
        HitSelectConfig config = HitSelectHelperClient.CONFIG;
        if (dispatchingQueuedAttack || client.player != player || client.level != world || client.screen != null
                || !config.masterEnabled || player.isSpectator() || !hasCombatFeature(config)) {
            return InteractionResult.PASS;
        }
        if (!config.timingHelper && !config.cooldownSync && !config.hitStop && !config.autoWTap
                && !config.inputQueuing && !config.cpsRhythm && config.mode != HitSelectMode.BURST) {
            return InteractionResult.PASS;
        }
        if (config.playersOnly && !(target instanceof Player)) {
            return InteractionResult.PASS;
        }

        long nowMs = System.nanoTime() / 1_000_000L;
        if (mustWait(player, config, nowMs)) {
            if (config.inputQueuing || config.mode == HitSelectMode.PAUSE) {
                queueAttack(target, nowMs, config);
            }
            return InteractionResult.FAIL;
        }

        attackWasIssued(target, nowMs, config);
        return InteractionResult.PASS;
    }

    static void onEndTick(Minecraft client) {
        long nowNanos = System.nanoTime();
        long nowMs = nowNanos / 1_000_000L;
        HitSelectConfig config = HitSelectHelperClient.CONFIG;
        long tickDuration = previousTickNanos == 0L ? 0L : nowNanos - previousTickNanos;
        previousTickNanos = nowNanos;
        tickCount++;

        if (client.screen != null || client.player == null || client.level == null || !config.masterEnabled) {
            cancelCombatWork(client);
            previousHurtTime = 0;
            return;
        }

        if (!hasCombatFeature(config)) {
            cancelCombatWork(client);
            return;
        }

        if (config.autoOptimization
                && (client.getFps() < config.fpsThreshold || tickDuration > TICK_STALL_NANOS)) {
            throttleUntilMs = nowMs + 1_000L;
        }

        processTimingCue(client, config);
        processQueuedAttack(client, config, nowMs);
        processBurst(client, config, nowMs);
        processSprintReset(client, config, nowMs);

        if (!config.autoOptimization || nowMs >= throttleUntilMs || (tickCount & 3) == 0) {
            processHotbarReturn(client, config);
        }
    }

    static void onPanicDisabled(Minecraft client) {
        cancelCombatWork(client);
        if (restoreSprint && client.player != null && client.options.keyUp.isDown()) {
            client.player.setSprinting(true);
        }
        restoreSprint = false;
        sprintResetRequested = false;
    }

    private static boolean hasCombatFeature(HitSelectConfig config) {
        return config.timingHelper || config.cooldownSync || config.hitStop || config.autoWTap
                || config.strafeSmoothing || config.smartHotbarReturn || config.inputQueuing
                || config.autoOptimization || config.cpsRhythm || config.mode == HitSelectMode.BURST;
    }

    private static boolean mustWait(Player player, HitSelectConfig config, long nowMs) {
        if (config.timingHelper && config.mode == HitSelectMode.PAUSE) {
            if (player.hurtTime > 0 || (!config.cpsRhythm && player.getAttackStrengthScale(0.0F) < 1.0F)) {
                return true;
            }
        }
        if (config.hitStop && player.hurtTime > 0) {
            return true;
        }
        if (config.cooldownSync && player.getAttackStrengthScale(0.0F) < 1.0F) {
            return true;
        }
        if (config.mode == HitSelectMode.BURST && !config.cpsRhythm
                && player.getAttackStrengthScale(0.0F) < 1.0F) {
            return true;
        }
        return config.cpsRhythm && nowMs < nextCpsAtMs;
    }

    private static void queueAttack(Entity target, long nowMs, HitSelectConfig config) {
        if (queuedTarget != null) {
            return;
        }
        int delay = randomDelay(config);
        queuedTarget = target;
        queuedAtMs = nowMs + delay;
        queuedUntilMs = nowMs + Math.max(config.queueWindowMs, delay + 100L);
    }

    private static void processQueuedAttack(Minecraft client, HitSelectConfig config, long nowMs) {
        if (queuedTarget == null) {
            return;
        }
        if (nowMs > queuedUntilMs || !isStillTargeted(client, queuedTarget)) {
            queuedTarget = null;
            return;
        }
        if (nowMs < queuedAtMs || mustWait(client.player, config, nowMs) || client.gameMode == null) {
            return;
        }

        Entity target = queuedTarget;
        queuedTarget = null;
        dispatchingQueuedAttack = true;
        try {
            client.gameMode.attack(client.player, target);
        } finally {
            dispatchingQueuedAttack = false;
        }
        attackWasIssued(target, nowMs, config);
    }

    private static void processBurst(Minecraft client, HitSelectConfig config, long nowMs) {
        if (burstTarget == null) {
            return;
        }
        if (config.mode != HitSelectMode.BURST || !config.masterEnabled || nowMs > burstUntilMs
                || !isStillTargeted(client, burstTarget)) {
            clearBurst();
            return;
        }
        if (burstRemaining == 0 || nowMs < burstNextAtMs || mustWait(client.player, config, nowMs)
                || client.gameMode == null) {
            return;
        }

        Entity target = burstTarget;
        dispatchingQueuedAttack = true;
        try {
            client.gameMode.attack(client.player, target);
        } finally {
            dispatchingQueuedAttack = false;
        }
        burstRemaining--;
        attackWasIssued(target, nowMs, config);
        burstNextAtMs = nowMs + randomDelay(config);
        if (burstRemaining == 0) {
            clearBurst();
        }
    }

    private static void attackWasIssued(Entity target, long nowMs, HitSelectConfig config) {
        if (config.cpsRhythm) {
            nextCpsAtMs = nowMs + Math.max(1, 1_000 / config.targetCps);
        }
        if (config.autoWTap) {
            sprintResetRequested = true;
        }
        if (config.mode == HitSelectMode.BURST && burstTarget == null) {
            burstTarget = target;
            burstRemaining = 2;
            burstNextAtMs = nowMs + randomDelay(config);
            burstUntilMs = nowMs + 5_000L;
        }
    }

    private static void processSprintReset(Minecraft client, HitSelectConfig config, long nowMs) {
        if (!config.autoWTap) {
            sprintResetRequested = false;
            if (restoreSprint && client.options.keyUp.isDown()) {
                client.player.setSprinting(true);
            }
            restoreSprint = false;
            return;
        }

        if (sprintResetRequested) {
            sprintResetRequested = false;
            if (client.player.isSprinting() && config.sprintResetMs > 0) {
                restoreSprint = true;
                sprintResetUntilMs = nowMs + config.sprintResetMs;
                client.player.setSprinting(false);
            }
        }
        if (restoreSprint && nowMs >= sprintResetUntilMs) {
            if (client.options.keyUp.isDown()) {
                client.player.setSprinting(true);
            }
            restoreSprint = false;
        }
    }

    private static void processTimingCue(Minecraft client, HitSelectConfig config) {
        if (!config.timingHelper) {
            counterCuePending = false;
            previousHurtTime = client.player.hurtTime;
            return;
        }

        int hurtTime = client.player.hurtTime;
        if (hurtTime > previousHurtTime) {
            counterCuePending = true;
        }
        if (counterCuePending && hurtTime == 0 && client.player.getAttackStrengthScale(0.0F) >= 1.0F) {
            client.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING, 1.35F));
            counterCuePending = false;
        }
        previousHurtTime = hurtTime;
    }

    private static void processHotbarReturn(Minecraft client, HitSelectConfig config) {
        if (!config.smartHotbarReturn) {
            lastSelectedSlot = -1;
            previousSelectedSlot = -1;
            returnSlot = -1;
            usedSlot = -1;
            wasUsingConsumable = false;
            return;
        }

        int selectedSlot = client.player.getInventory().getSelectedSlot();
        if (lastSelectedSlot < 0) {
            lastSelectedSlot = selectedSlot;
        } else if (lastSelectedSlot != selectedSlot) {
            previousSelectedSlot = lastSelectedSlot;
            lastSelectedSlot = selectedSlot;
        }

        boolean usingConsumable = client.player.isUsingItem()
                && client.player.getUsedItemHand() == InteractionHand.MAIN_HAND
                && isConsumable(client.player.getUseItem());
        if (usingConsumable && !wasUsingConsumable && previousSelectedSlot >= 0) {
            returnSlot = previousSelectedSlot;
            usedSlot = selectedSlot;
        } else if (!usingConsumable && wasUsingConsumable) {
            if (returnSlot >= 0 && selectedSlot == usedSlot) {
                client.player.getInventory().setSelectedSlot(returnSlot);
                lastSelectedSlot = returnSlot;
            }
            returnSlot = -1;
            previousSelectedSlot = -1;
        }
        wasUsingConsumable = usingConsumable;
    }

    private static boolean isConsumable(ItemStack stack) {
        ItemUseAnimation animation = stack.getUseAnimation();
        return animation == ItemUseAnimation.EAT || animation == ItemUseAnimation.DRINK;
    }

    private static boolean isStillTargeted(Minecraft client, Entity target) {
        return target.isAlive() && client.hitResult instanceof EntityHitResult hit && hit.getEntity() == target;
    }

    private static int randomDelay(HitSelectConfig config) {
        int min = Math.min(config.minDelayMs, config.maxDelayMs);
        int max = Math.max(config.minDelayMs, config.maxDelayMs);
        return ThreadLocalRandom.current().nextInt(min, max + 1);
    }

    private static boolean isPhysicalKeyboardKeyDown(Minecraft client, KeyMapping mapping) {
        InputConstants.Key boundKey = KeyBindingHelper.getBoundKeyOf(mapping);
        if (boundKey.getType() != InputConstants.Type.KEYSYM) {
            return mapping.isDown();
        }
        return InputConstants.isKeyDown(client.getWindow().handle(), boundKey.getValue());
    }

    private static void cancelCombatWork(Minecraft client) {
        queuedTarget = null;
        clearBurst();
        counterCuePending = false;
        sprintResetRequested = false;
        if (restoreSprint && client.player != null && client.options.keyUp.isDown()) {
            client.player.setSprinting(true);
        }
        restoreSprint = false;
        resetHotbarState();
    }

    private static void resetHotbarState() {
        lastSelectedSlot = -1;
        previousSelectedSlot = -1;
        returnSlot = -1;
        usedSlot = -1;
        wasUsingConsumable = false;
    }

    private static void clearBurst() {
        burstTarget = null;
        burstRemaining = 0;
        burstNextAtMs = 0L;
        burstUntilMs = 0L;
    }
}
