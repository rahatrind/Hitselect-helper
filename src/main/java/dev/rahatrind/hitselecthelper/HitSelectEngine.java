package dev.rahatrind.hitselecthelper;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.concurrent.ThreadLocalRandom;

final class HitSelectEngine {
    private static final long TICK_STALL_NANOS = 80_000_000L;
    private static final BlockPos.MutableBlockPos GROUND_PROBE = new BlockPos.MutableBlockPos();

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
    private static boolean previousReadyCue;
    private static boolean previousCritWindow;
    private static int previousCueHurtTime;
    private static long nextDrainAtMs;
    private static long nextLavaSelectAtMs;
    private static boolean previousDurabilityWarning;
    private static boolean pendingBucketReturn;
    private static int bucketReturnSlot = -1;
    private static int bucketUseSlot = -1;
    private static long bucketReturnAtMs;
    private static boolean mlgWaterPlaced;
    private static int mlgReturnSlot = -1;
    private static long mlgReturnDeadlineMs;
    private static KitProfile activeKitProfile = KitProfile.CUSTOM;
    private static boolean previousFinisherCue;
    private static boolean previousSwordReady;
    private static boolean previousAutoCritWindow;
    private static boolean previousAimCue;
    private static long nextAdvisorCueAtMs;
    private static long nextExtinguishAtMs;
    private static long lastKitSignature = Long.MIN_VALUE;
    private static Player lastKitPlayer;

    private HitSelectEngine() {
    }

    static void onStartTick(Minecraft client) {
        KeyMapping left = client.options.keyLeft;
        KeyMapping right = client.options.keyRight;
        HitSelectConfig config = HitSelectHelperClient.CONFIG;
        boolean active = config.masterEnabled && config.strafeSmoothing && client.screen == null && client.player != null
                && KeyBindingHelper.getBoundKeyOf(left).getType() == InputConstants.Type.KEYSYM
                && KeyBindingHelper.getBoundKeyOf(right).getType() == InputConstants.Type.KEYSYM;
        if (!active) {
            if (leftWasSuppressed) {
                left.setDown(isPhysicalKeyboardKeyDown(client, left));
                leftWasSuppressed = false;
            }
            if (rightWasSuppressed) {
                right.setDown(isPhysicalKeyboardKeyDown(client, right));
                rightWasSuppressed = false;
            }
            lastStrafeDirection = 0;
            strafeBlockedUntilMs = 0L;
            return;
        }

        boolean leftDown = isPhysicalKeyboardKeyDown(client, left);
        boolean rightDown = isPhysicalKeyboardKeyDown(client, right);
        if (leftWasSuppressed || rightWasSuppressed) {
            left.setDown(leftDown);
            right.setDown(rightDown);
            leftWasSuppressed = false;
            rightWasSuppressed = false;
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
                && !config.inputQueuing && !config.cpsRhythm && !config.comboLimiter) {
            return InteractionResult.PASS;
        }
        if (config.playersOnly && !(target instanceof Player)) {
            return InteractionResult.PASS;
        }

        long nowMs = System.nanoTime() / 1_000_000L;
        if (mustWait(player, config, nowMs, target)) {
            boolean pauseQueue = config.timingHelper && config.mode == HitSelectMode.PAUSE
                    && isAutomatic(config, Feature.TIMING_HELPER, target);
            if (config.inputQueuing || pauseQueue) {
                queueAttack(target, nowMs, config);
            }
            return InteractionResult.FAIL;
        }

        attackWasIssued(target, nowMs, config);
        return InteractionResult.PASS;
    }

    static void onEndTick(Minecraft client, boolean manualUhcAction, boolean manualAutoFightAction) {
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

        if (config.autoOptimization && isAutomatic(config, Feature.AUTO_OPTIMIZATION)
                && (client.getFps() < config.fpsThreshold || tickDuration > TICK_STALL_NANOS)) {
            throttleUntilMs = nowMs + 1_000L;
        }

        processTimingCue(client, config);
        processQueuedAttack(client, config, nowMs);
        processBurst(client, config, nowMs);
        processSprintReset(client, config, nowMs);
        processPassiveCombatCues(client, config);

        if (!config.autoOptimization || nowMs >= throttleUntilMs || (tickCount & 3) == 0) {
            processHotbarReturn(client, config, nowMs);
        }
        processUhcHelpers(client, config, nowMs, manualUhcAction);
        processAutoFight(client, config, manualAutoFightAction, nowMs);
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
                || config.cpsRhythm || config.timingHelper && config.mode == HitSelectMode.BURST
                || config.jumpReset || config.shieldCue || config.shieldHelper || config.comboLimiter
                || config.pingCompensation || config.critTiming || config.uhcMasterEnabled && config.masterEnabled
                && (config.autoDrain || config.mlg || config.autoLava || config.trapEscape
                || config.smartHealing || config.autoExtinguish || config.projectileSwap || config.durabilityCue)
                || config.autoFightMasterEnabled && (config.kitDetector || config.swordAssist || config.maceAssist
                || config.critSelector || config.webAssist || config.finisherAssist || config.clutchAssist
                || config.windChargeSwap || config.retreatAssist || config.tacticalAdvisor || config.aimCue);
    }

    private static boolean mustWait(Player player, HitSelectConfig config, long nowMs, Entity target) {
        if (config.timingHelper && config.mode == HitSelectMode.PAUSE
                && isAutomatic(config, Feature.TIMING_HELPER, target)) {
            if (player.hurtTime > 0 || (!config.cpsRhythm && !config.comboLimiter
                    && player.getAttackStrengthScale(0.0F) < 1.0F)) {
                return true;
            }
        }
        if (config.hitStop && player.hurtTime > 0 && isAutomatic(config, Feature.HIT_STOP, target)) {
            return true;
        }
        if (config.cooldownSync && player.getAttackStrengthScale(0.0F) < 1.0F
                && isAutomatic(config, Feature.COOLDOWN_SYNC, target)) {
            return true;
        }
        if (config.timingHelper && config.mode == HitSelectMode.BURST
                && isAutomatic(config, Feature.TIMING_HELPER) && !config.cpsRhythm
                && player.getAttackStrengthScale(0.0F) < 1.0F) {
            return true;
        }
        boolean cpsLimitActive = config.cpsRhythm && isAutomatic(config, Feature.CPS_RHYTHM, target)
                || config.comboLimiter && isAutomatic(config, Feature.COMBO_LIMITER, target);
        return cpsLimitActive && nowMs < nextCpsAtMs;
    }

    private static boolean isAutomatic(HitSelectConfig config, Feature feature) {
        ExecutionMode mode = config.executionMode(feature);
        if (mode == ExecutionMode.MANUAL) {
            return false;
        }
        if (mode == ExecutionMode.SMART && config.autoOptimization) {
            return Minecraft.getInstance().getFps() >= config.fpsThreshold;
        }
        return true;
    }

    private static boolean isAutomatic(HitSelectConfig config, Feature feature, Entity target) {
        if (!isAutomatic(config, feature)) {
            return false;
        }
        if (config.executionMode(feature) == ExecutionMode.SMART) {
            Minecraft client = Minecraft.getInstance();
            return target != null && target.isAlive() && client.player != null
                    && client.player.getHealth() > 4.0F && client.player.distanceTo(target) <= 4.5F;
        }
        return true;
    }

    private static void processPassiveCombatCues(Minecraft client, HitSelectConfig config) {
        Player player = client.player;
        if (config.shieldCue && isPassiveCueActive(config, Feature.SHIELD_CUE)) {
            boolean ready = player.getAttackStrengthScale(0.0F) >= 1.0F;
            if (ready && !previousReadyCue) {
                client.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_HAT, 0.6F));
            }
            previousReadyCue = ready;
        } else {
            previousReadyCue = false;
        }

        if (config.critTiming && isPassiveCueActive(config, Feature.CRIT_TIMING)) {
            boolean critWindow = !player.onGround() && player.getDeltaMovement().y < 0.0
                    && player.getAttackStrengthScale(0.0F) >= 1.0F;
            if (critWindow && !previousCritWindow) {
                client.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING, 0.65F));
            }
            previousCritWindow = critWindow;
        } else {
            previousCritWindow = false;
        }

        if (player.hurtTime > previousCueHurtTime) {
            if (config.jumpReset && isPassiveCueActive(config, Feature.JUMP_RESET) && player.onGround()) {
                client.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_HAT, 0.5F));
            }
            if (config.shieldHelper && isPassiveCueActive(config, Feature.SHIELD_HELPER)
                    && player.getOffhandItem().is(Items.SHIELD)) {
                client.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_HAT, 0.7F));
            }
        }
        previousCueHurtTime = player.hurtTime;

        boolean durabilityLow = config.uhcMasterEnabled && config.durabilityCue
                && isPassiveCueActive(config, Feature.DURABILITY_CUE)
                && (isDurabilityLow(player.getMainHandItem(), config.durabilityPercent)
                || isDurabilityLow(player.getOffhandItem(), config.durabilityPercent)
                || isDurabilityLow(player.getItemBySlot(EquipmentSlot.HEAD), config.durabilityPercent)
                || isDurabilityLow(player.getItemBySlot(EquipmentSlot.CHEST), config.durabilityPercent)
                || isDurabilityLow(player.getItemBySlot(EquipmentSlot.LEGS), config.durabilityPercent)
                || isDurabilityLow(player.getItemBySlot(EquipmentSlot.FEET), config.durabilityPercent));
        if (durabilityLow && !previousDurabilityWarning) {
            client.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS, 0.7F));
        }
        previousDurabilityWarning = durabilityLow;
    }

    private static boolean isDurabilityLow(ItemStack stack, int thresholdPercent) {
        if (stack.isEmpty() || !stack.isDamageableItem()) {
            return false;
        }
        return (stack.getMaxDamage() - stack.getDamageValue()) * 100 / stack.getMaxDamage() <= thresholdPercent;
    }

    private static boolean isPassiveCueActive(HitSelectConfig config, Feature feature) {
        return config.executionMode(feature) == ExecutionMode.MANUAL || isAutomatic(config, feature);
    }

    private static void processUhcHelpers(Minecraft client, HitSelectConfig config, long nowMs, boolean manualAction) {
        if (!config.uhcMasterEnabled) {
            return;
        }
        if (!config.autoDrain && !config.mlg && !config.autoLava && !config.trapEscape
                && !config.smartHealing && !config.autoExtinguish && !config.projectileSwap) {
            return;
        }
        Player player = client.player;
        boolean stable = !config.autoOptimization || client.getFps() >= config.fpsThreshold;
        Entity target = client.hitResult instanceof EntityHitResult hit ? hit.getEntity() : null;
        boolean enemyClose = target instanceof Player && target.isAlive() && player.distanceTo(target) <= 5.0F;

        boolean swapped = false;
        if (config.autoDrain && nowMs >= nextDrainAtMs && client.hitResult instanceof BlockHitResult blockHit
                && isFluidSource(client, blockHit) && canRunUhc(config, Feature.AUTO_DRAIN, stable)
                && client.gameMode != null) {
            int oldSlot = player.getInventory().getSelectedSlot();
            if (selectFirstHotbarItem(player, Items.BUCKET, null, null, null)) {
                rememberBucketReturn(player, oldSlot, nowMs);
                nextDrainAtMs = nowMs + 1_000L;
                client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, blockHit);
                swapped = true;
            }
        }
        if (!swapped && config.mlg && canRunUhc(config, Feature.MLG, stable)
                && (mlgWaterPlaced || player.fallDistance >= mlgThreshold(config, player))) {
            if (mlgWaterPlaced) {
                swapped = true;
                if (nowMs >= mlgReturnDeadlineMs) {
                    mlgWaterPlaced = false;
                    mlgReturnSlot = -1;
                } else if (player.onGround() && client.hitResult instanceof BlockHitResult waterHit
                        && isWaterSource(client, waterHit) && client.gameMode != null) {
                    if (selectFirstHotbarItem(player, Items.BUCKET, null, null, null)) {
                        InteractionResult result = client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, waterHit);
                        if (result.consumesAction()) {
                            rememberBucketReturn(player, mlgReturnSlot, nowMs);
                            mlgWaterPlaced = false;
                            mlgReturnSlot = -1;
                        }
                    }
                }
            } else if (!player.isInWater()) {
                BlockHitResult groundHit = blockBelowPlayer(client);
                int oldSlot = player.getInventory().getSelectedSlot();
                if (groundHit != null && isBlockDirectlyBelowPlayer(client, groundHit)
                        && selectFirstHotbarItem(player, Items.WATER_BUCKET, null, null, null)) {
                    swapped = true;
                    if (client.gameMode != null) {
                        InteractionResult result = client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, groundHit);
                        if (result.consumesAction()) {
                            mlgWaterPlaced = true;
                            mlgReturnSlot = oldSlot;
                            mlgReturnDeadlineMs = nowMs + 8_000L;
                        }
                    }
                }
            }
        } else if (!swapped && config.autoExtinguish && player.isOnFire() && !player.isInLava()
                && nowMs >= nextExtinguishAtMs
                && canRunUhc(config, Feature.AUTO_EXTINGUISH, stable)) {
            if (hasHotbarItem(player, Items.WATER_BUCKET)) {
                BlockHitResult groundHit = blockBelowPlayer(client);
                int oldSlot = player.getInventory().getSelectedSlot();
                swapped = groundHit != null
                        && selectFirstHotbarItem(player, Items.WATER_BUCKET, null, null, null);
                if (swapped && client.gameMode != null) {
                    rememberBucketReturn(player, oldSlot, nowMs);
                    client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, groundHit);
                    nextExtinguishAtMs = nowMs + 500L;
                }
            }
        } else if (!swapped && config.smartHealing && player.getHealth() <= config.healingHealth
                && canRunUhc(config, Feature.SMART_HEALING, stable)
                && (config.executionMode(Feature.SMART_HEALING) != ExecutionMode.SMART
                || player.getAbsorptionAmount() <= 0.0F && !enemyClose)) {
            swapped = selectFirstHotbarItem(player, Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE, null, null);
            if (swapped && !player.isUsingItem() && client.gameMode != null
                    && (player.getMainHandItem().is(Items.GOLDEN_APPLE)
                    || player.getMainHandItem().is(Items.ENCHANTED_GOLDEN_APPLE))) {
                client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND);
            }
        } else if (!swapped && config.trapEscape && player.getBlockStateOn().is(Blocks.COBWEB)
                && canRunUhc(config, Feature.TRAP_ESCAPE, stable)) {
            swapped = selectFirstHotbarItem(player, Items.SHEARS, Items.IRON_SWORD, Items.DIAMOND_SWORD, Items.NETHERITE_SWORD);
        } else if (!swapped && config.autoLava && nowMs >= nextLavaSelectAtMs && enemyClose
                && canRunUhc(config, Feature.AUTO_LAVA, stable)) {
            swapped = selectFirstHotbarItem(player, Items.LAVA_BUCKET, null, null, null);
            if (swapped) {
                nextLavaSelectAtMs = nowMs + config.lavaDelayMs;
            }
        }
        if (manualAction) {
            if (config.autoDrain
                    && client.hitResult instanceof BlockHitResult blockHit
                    && isFluidSource(client, blockHit) && client.gameMode != null) {
                int oldSlot = player.getInventory().getSelectedSlot();
                if (selectFirstHotbarItem(player, Items.BUCKET, null, null, null)) {
                    rememberBucketReturn(player, oldSlot, nowMs);
                    client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, blockHit);
                }
            } else if (config.mlg) {
                selectFirstHotbarItem(player, Items.WATER_BUCKET, null, null, null);
            } else if (config.autoExtinguish) {
                selectFirstHotbarItem(player, Items.WATER_BUCKET, null, null, null);
            } else if (config.smartHealing) {
                selectFirstHotbarItem(player, Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE, null, null);
            } else if (config.autoLava) {
                selectFirstHotbarItem(player, Items.LAVA_BUCKET, null, null, null);
            } else if (config.trapEscape) {
                selectFirstHotbarItem(player, Items.SHEARS, Items.IRON_SWORD, Items.DIAMOND_SWORD, Items.NETHERITE_SWORD);
            } else if (config.projectileSwap) {
                selectFirstHotbarItem(player, Items.FISHING_ROD, Items.SNOWBALL, Items.EGG, null);
            }
        }
    }

    private static boolean canRunUhc(HitSelectConfig config, Feature feature, boolean stable) {
        ExecutionMode mode = config.executionMode(feature);
        return mode != ExecutionMode.MANUAL && (mode != ExecutionMode.SMART || stable);
    }

    private static void processAutoFight(Minecraft client, HitSelectConfig config, boolean manualAction, long nowMs) {
        if (!config.autoFightMasterEnabled) {
            previousAimCue = false;
            return;
        }
        boolean hasAutoFightFeature = config.kitDetector || config.swordAssist || config.maceAssist
                || config.critSelector || config.webAssist || config.finisherAssist || config.clutchAssist
                || config.windChargeSwap || config.retreatAssist || config.tacticalAdvisor || config.aimCue;
        if (!hasAutoFightFeature) {
            previousAimCue = false;
            return;
        }

        Player player = client.player;
        Entity target = client.hitResult instanceof EntityHitResult entityHit ? entityHit.getEntity() : null;
        boolean targetPlayer = target instanceof Player && target.isAlive();
        boolean stable = !config.autoOptimization || client.getFps() >= config.fpsThreshold;

        if (config.kitDetector) {
            ExecutionMode mode = config.executionMode(Feature.KIT_DETECTOR);
            if (mode == ExecutionMode.MANUAL) {
                activeKitProfile = config.kitProfile;
            } else if (mode == ExecutionMode.AUTO || mode == ExecutionMode.SMART && stable) {
                long signature = kitSignature(player);
                if (lastKitPlayer != player || lastKitSignature != signature) {
                    lastKitPlayer = player;
                    lastKitSignature = signature;
                    activeKitProfile = detectKit(signature);
                }
            }
        } else {
            activeKitProfile = config.kitProfile;
        }

        boolean smartTarget = targetPlayer && player.distanceTo(target) <= 3.6F && stable;
        boolean swapped = false;

        if (config.aimCue && canRunPassiveAuto(config, Feature.AIM_CUE, stable)) {
            boolean aligned = targetPlayer && player.distanceTo(target) <= 4.0F;
            if (aligned && !previousAimCue) {
                client.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING, 0.45F));
            }
            previousAimCue = aligned;
        } else {
            previousAimCue = false;
        }

        if (config.swordAssist && (activeKitProfile == KitProfile.SWORD || activeKitProfile == KitProfile.CUSTOM)) {
            boolean enabled = canRunAuto(config, Feature.SWORD_ASSIST, stable);
            boolean ready = targetPlayer && player.distanceTo(target) <= 3.6F
                    && player.getAttackStrengthScale(0.0F) >= 1.0F
                    && isSword(player.getMainHandItem());
            if (enabled && ready && !previousSwordReady) {
                client.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_HAT, 0.6F));
            }
            previousSwordReady = enabled && ready;
        } else {
            previousSwordReady = false;
        }

        if (!swapped && config.maceAssist && (activeKitProfile == KitProfile.MACE
                || activeKitProfile == KitProfile.CUSTOM)
                && player.fallDistance >= config.mlgFallDistance
                && canRunAuto(config, Feature.MACE_ASSIST, stable)
                && (config.executionMode(Feature.MACE_ASSIST) != ExecutionMode.SMART || targetPlayer)) {
            if (targetPlayer && target instanceof LivingEntity living && living.isBlocking()) {
                swapped = selectFirstHotbarItem(player, Items.IRON_AXE, Items.DIAMOND_AXE,
                        Items.NETHERITE_AXE, Items.STONE_AXE);
            } else {
                swapped = selectFirstHotbarItem(player, Items.MACE, null, null, null);
            }
            if (targetPlayer && player.distanceTo(target) <= 3.6F && readyForMace(client, player)) {
                client.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_HAT, 0.6F));
            }
        }

        if (!swapped && config.webAssist && targetPlayer && player.distanceTo(target) <= 4.0F
                && canRunAuto(config, Feature.WEB_ASSIST, stable)) {
            swapped = selectFirstHotbarItem(player, Items.COBWEB, null, null, null);
        }

        boolean falling = !player.onGround() && player.getDeltaMovement().y < 0.0;
        if (!swapped && config.clutchAssist && player.fallDistance >= config.mlgFallDistance
                && canRunAuto(config, Feature.CLUTCH_ASSIST, stable)) {
            swapped = selectFirstHotbarItem(player, Items.WATER_BUCKET, Items.POWDER_SNOW_BUCKET,
                    Items.HAY_BLOCK, Items.COBWEB);
        }

        if (!swapped && config.windChargeSwap && falling && player.getDeltaMovement().y < -0.5
                && canRunAuto(config, Feature.WIND_CHARGE_SWAP, stable)) {
            swapped = selectFirstHotbarItem(player, Items.WIND_CHARGE, null, null, null);
        }

        if (!swapped && config.retreatAssist && player.getHealth() <= config.retreatHealth
                && canRunAuto(config, Feature.RETREAT_ASSIST, stable)
                && (config.executionMode(Feature.RETREAT_ASSIST) != ExecutionMode.SMART || smartTarget)) {
            swapped = selectFirstHotbarItem(player, Items.GOLDEN_APPLE, Items.ENDER_PEARL, Items.COBWEB, null);
        }

        if (config.critSelector && canRunPassiveAuto(config, Feature.CRIT_SELECTOR, stable)) {
            boolean critWindow = falling && player.getAttackStrengthScale(0.0F) >= 1.0F;
            if (critWindow && !previousAutoCritWindow) {
                client.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING, 0.65F));
            }
            previousAutoCritWindow = critWindow;
        } else {
            previousAutoCritWindow = false;
        }

        if (config.finisherAssist && targetPlayer && target instanceof LivingEntity living
                && player.distanceTo(target) <= 4.0F
                && canRunPassiveAuto(config, Feature.FINISHER_ASSIST, stable)) {
            boolean lowHealth = living.getHealth() <= config.finisherHealth;
            if (lowHealth && !previousFinisherCue) {
                client.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS, 0.7F));
            }
            previousFinisherCue = lowHealth;
        } else {
            previousFinisherCue = false;
        }

        if (config.tacticalAdvisor && canRunPassiveAuto(config, Feature.TACTICAL_ADVISOR, stable)
                && targetPlayer && player.distanceTo(target) <= 4.0F
                && (player.getHealth() <= config.retreatHealth
                || player.getAttackStrengthScale(0.0F) >= 1.0F && player.hurtTime == 0)
                && nowMs >= nextAdvisorCueAtMs) {
            client.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_HAT, 0.45F));
            nextAdvisorCueAtMs = nowMs + 1_500L;
        }

        if (manualAction) {
            if (config.maceAssist) {
                selectFirstHotbarItem(player, Items.MACE, null, null, null);
            } else if (config.webAssist) {
                selectFirstHotbarItem(player, Items.COBWEB, null, null, null);
            } else if (config.clutchAssist) {
                selectFirstHotbarItem(player, Items.WATER_BUCKET, Items.POWDER_SNOW_BUCKET,
                        Items.HAY_BLOCK, Items.COBWEB);
            } else if (config.windChargeSwap) {
                selectFirstHotbarItem(player, Items.WIND_CHARGE, null, null, null);
            } else if (config.retreatAssist) {
                selectFirstHotbarItem(player, Items.GOLDEN_APPLE, Items.ENDER_PEARL, Items.COBWEB, null);
            }
        }
    }

    private static boolean canRunAuto(HitSelectConfig config, Feature feature, boolean stable) {
        ExecutionMode mode = config.executionMode(feature);
        if (!config.isEnabled(feature) || mode == ExecutionMode.MANUAL) {
            return false;
        }
        return mode != ExecutionMode.SMART || stable;
    }

    private static boolean readyForMace(Minecraft client, Player player) {
        return player.fallDistance >= 3.0F
                && player.getAttackStrengthScale(0.0F) >= 1.0F
                && player.getMainHandItem().is(Items.MACE);
    }

    private static boolean canRunPassiveAuto(HitSelectConfig config, Feature feature, boolean stable) {
        ExecutionMode mode = config.executionMode(feature);
        return config.isEnabled(feature) && (mode == ExecutionMode.MANUAL || mode == ExecutionMode.AUTO
                || mode == ExecutionMode.SMART && stable);
    }

    private static boolean isSword(ItemStack stack) {
        return stack.is(Items.WOODEN_SWORD) || stack.is(Items.STONE_SWORD) || stack.is(Items.IRON_SWORD)
                || stack.is(Items.GOLDEN_SWORD) || stack.is(Items.DIAMOND_SWORD)
                || stack.is(Items.NETHERITE_SWORD);
    }

    private static long kitSignature(Player player) {
        long flags = 0L;
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(Items.MACE)) flags |= 1L;
            if (isSword(stack)) flags |= 1L << 1;
            if (stack.is(Items.POTION) || stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION)) {
                flags |= 1L << 2;
            }
            if (stack.is(Items.GOLDEN_APPLE) || stack.is(Items.WATER_BUCKET)
                    || stack.is(Items.COBWEB) || stack.is(Items.FISHING_ROD)) flags |= 1L << 3;
            if (stack.is(Items.CROSSBOW) || stack.is(Items.TRIDENT) || stack.is(Items.ELYTRA)) flags |= 1L << 4;
        }
        return flags;
    }

    private static KitProfile detectKit(long flags) {
        if ((flags & 1L) != 0L) {
            return KitProfile.MACE;
        }
        if ((flags & (1L << 2)) != 0L) {
            return KitProfile.POT;
        }
        if ((flags & (1L << 3)) != 0L) {
            return KitProfile.UHC;
        }
        if ((flags & (1L << 4)) != 0L) {
            return KitProfile.SMP;
        }
        return (flags & (1L << 1)) != 0L ? KitProfile.SWORD : KitProfile.CUSTOM;
    }

    private static float mlgThreshold(HitSelectConfig config, Player player) {
        if (config.executionMode(Feature.MLG) == ExecutionMode.SMART) {
            return Math.max(config.mlgFallDistance, player.getHealth() + 3.0F);
        }
        return config.mlgFallDistance;
    }

    private static boolean isFluidSource(Minecraft client, BlockHitResult hit) {
        var fluid = client.level.getFluidState(hit.getBlockPos());
        return fluid.isSource() && (fluid.is(Fluids.WATER) || fluid.is(Fluids.LAVA));
    }

    private static boolean isWaterSource(Minecraft client, BlockHitResult hit) {
        var fluid = client.level.getFluidState(hit.getBlockPos());
        return fluid.isSource() && fluid.is(Fluids.WATER);
    }

    private static boolean isBlockDirectlyBelowPlayer(Minecraft client, BlockHitResult hit) {
        var pos = hit.getBlockPos();
        Player player = client.player;
        return pos.getX() == player.getBlockX() && pos.getZ() == player.getBlockZ()
                && pos.getY() <= player.getBlockY() && player.getY() - pos.getY() <= 4.5
                && client.level.getBlockState(pos).blocksMotion();
    }

    private static BlockHitResult blockBelowPlayer(Minecraft client) {
        Player player = client.player;
        int x = player.getBlockX();
        int z = player.getBlockZ();
        int feetY = player.getBlockY();
        for (int y = feetY - 1; y >= feetY - 5; y--) {
            GROUND_PROBE.set(x, y, z);
            if (!client.level.hasChunkAt(GROUND_PROBE)) {
                return null;
            }
            if (client.level.getBlockState(GROUND_PROBE).blocksMotion()) {
                if (player.getY() - y > 4.5) {
                    return null;
                }
                BlockPos blockPos = GROUND_PROBE.immutable();
                Vec3 surface = new Vec3(player.getX(), y + 1.0, player.getZ());
                return new BlockHitResult(surface, Direction.UP, blockPos, false);
            }
        }
        return null;
    }

    private static boolean hasHotbarItem(Player player, Item item) {
        for (int slot = 0; slot < 9; slot++) {
            if (player.getInventory().getItem(slot).is(item)) {
                return true;
            }
        }
        return false;
    }

    private static boolean selectFirstHotbarItem(Player player, Item first, Item second, Item third, Item fourth) {
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (matches(stack, first) || matches(stack, second) || matches(stack, third) || matches(stack, fourth)) {
                player.getInventory().setSelectedSlot(slot);
                return true;
            }
        }
        return false;
    }

    private static boolean matches(ItemStack stack, Item item) {
        return item != null && stack.is(item);
    }

    private static void rememberBucketReturn(Player player, int oldSlot, long nowMs) {
        int bucketSlot = player.getInventory().getSelectedSlot();
        if (oldSlot >= 0 && oldSlot != bucketSlot) {
            pendingBucketReturn = true;
            bucketReturnSlot = oldSlot;
            bucketUseSlot = bucketSlot;
            bucketReturnAtMs = nowMs + 50L;
        }
    }

    private static void queueAttack(Entity target, long nowMs, HitSelectConfig config) {
        if (queuedTarget != null) {
            return;
        }
        int delay = randomDelay(config);
        if (config.pingCompensation && isAutomatic(config, Feature.PING_COMPENSATION, target)) {
            var connection = Minecraft.getInstance().getConnection();
            var info = connection == null ? null : connection.getPlayerInfo(Minecraft.getInstance().player.getUUID());
            if (info != null) {
                delay += Math.min(200, Math.max(0, info.getLatency() / 2));
            }
        }
        queuedTarget = target;
        queuedAtMs = nowMs + delay;
        queuedUntilMs = nowMs + Math.max(config.queueWindowMs, delay + 100L);
    }

    private static void processQueuedAttack(Minecraft client, HitSelectConfig config, long nowMs) {
        if (queuedTarget == null) {
            return;
        }
        boolean timingQueueEnabled = config.timingHelper && config.mode == HitSelectMode.PAUSE
                && isAutomatic(config, Feature.TIMING_HELPER, queuedTarget);
        if (!config.inputQueuing && !timingQueueEnabled) {
            queuedTarget = null;
            return;
        }
        if (nowMs > queuedUntilMs || !isStillTargeted(client, queuedTarget)) {
            queuedTarget = null;
            return;
        }
        if (nowMs < queuedAtMs || mustWait(client.player, config, nowMs, queuedTarget) || client.gameMode == null) {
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
        if (!config.timingHelper || config.mode != HitSelectMode.BURST || !config.masterEnabled
                || !isAutomatic(config, Feature.TIMING_HELPER, burstTarget) || nowMs > burstUntilMs
                || !isStillTargeted(client, burstTarget)) {
            clearBurst();
            return;
        }
        if (burstRemaining == 0 || nowMs < burstNextAtMs
                || mustWait(client.player, config, nowMs, burstTarget)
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
        if (config.cpsRhythm && isAutomatic(config, Feature.CPS_RHYTHM, target)
                || config.comboLimiter && isAutomatic(config, Feature.COMBO_LIMITER, target)) {
            nextCpsAtMs = nowMs + Math.max(1, 1_000 / config.targetCps);
        }
        if (config.autoWTap) {
            sprintResetRequested = true;
        }
        if (config.timingHelper && config.mode == HitSelectMode.BURST
                && isAutomatic(config, Feature.TIMING_HELPER, target)
                && burstTarget == null) {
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

    private static void processHotbarReturn(Minecraft client, HitSelectConfig config, long nowMs) {
        if (!config.smartHotbarReturn && !(config.uhcMasterEnabled
                && (config.smartHealing || config.autoDrain || config.mlg || config.autoExtinguish))) {
            lastSelectedSlot = -1;
            previousSelectedSlot = -1;
            returnSlot = -1;
            usedSlot = -1;
            wasUsingConsumable = false;
            pendingBucketReturn = false;
            return;
        }

        int selectedSlot = client.player.getInventory().getSelectedSlot();
        if (pendingBucketReturn && nowMs >= bucketReturnAtMs) {
            if (selectedSlot == bucketUseSlot && bucketReturnSlot >= 0) {
                client.player.getInventory().setSelectedSlot(bucketReturnSlot);
                selectedSlot = bucketReturnSlot;
            }
            pendingBucketReturn = false;
            bucketReturnSlot = -1;
            bucketUseSlot = -1;
            mlgWaterPlaced = false;
            mlgReturnSlot = -1;
            mlgReturnDeadlineMs = 0L;
        }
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
        return InputConstants.isKeyDown(client.getWindow(), boundKey.getValue());
    }

    private static void cancelCombatWork(Minecraft client) {
        queuedTarget = null;
        clearBurst();
        counterCuePending = false;
        previousAimCue = false;
        sprintResetRequested = false;
        pendingBucketReturn = false;
        bucketReturnSlot = -1;
        bucketUseSlot = -1;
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
