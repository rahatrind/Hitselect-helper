package dev.rahatrind.hitselecthelper;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

final class PvpHelperMonitor {
    private static final long COMBAT_IDLE_MS = 8_000L;
    private static final long LOW_FPS_WARNING_MS = 12_000L;
    private static int ticks;
    private static int attackAttempts;
    private static int lowFpsSeconds;
    private static int seconds;
    private static long lastCombatActivityMs;
    private static long lastLowFpsTipMs;
    private static long lastSurvivalTipMs;
    private static boolean combatWasActive;
    private static boolean previousCooldownReady;

    private PvpHelperMonitor() {
    }

    static void onManualAttack() {
        attackAttempts++;
        lastCombatActivityMs = System.currentTimeMillis();
        combatWasActive = true;
        previousCooldownReady = false;
    }

    static void onEndTick(MinecraftClient client) {
        if (++ticks < 5) {
            return;
        }
        ticks = 0;
        if (client.player == null || client.world == null || client.currentScreen != null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (client.player.hurtTime > 0) {
            lastCombatActivityMs = now;
            combatWasActive = true;
        }
        processCooldownCue(client);
        if (++seconds >= 4) {
            seconds = 0;
            monitorFrameRate(client, now);
        }
        if (combatWasActive && now - lastCombatActivityMs >= COMBAT_IDLE_MS) {
            finishCombat(client, now);
        }
        if (PvpHelper.CONFIG.enabled(HelperFeature.AUTO_TUNE)
                && (!combatWasActive || now - lastCombatActivityMs >= COMBAT_IDLE_MS)) {
            KitPreset detected = detectKit(client);
            if (detected != PvpHelper.CONFIG.preset) {
                PvpHelper.CONFIG.preset = detected;
                PvpHelper.saveConfig();
            }
        }
    }

    private static void monitorFrameRate(MinecraftClient client, long now) {
        if (!PvpHelper.CONFIG.enabled(HelperFeature.AI_RECOMMENDATIONS)) {
            lowFpsSeconds = 0;
            return;
        }
        if (client.getCurrentFps() < 30) {
            lowFpsSeconds++;
            if (lowFpsSeconds >= LOW_FPS_WARNING_MS / 1_000L
                    && now - lastLowFpsTipMs >= 60_000L) {
                client.player.sendMessage(Text.literal(
                        "[PvP Helper] Sustained low FPS. Consider lowering particle and render distance settings."), false);
                lastLowFpsTipMs = now;
                lowFpsSeconds = 0;
            }
        } else {
            lowFpsSeconds = 0;
        }
    }

    private static void finishCombat(MinecraftClient client, long now) {
        PvpHelperConfig config = PvpHelper.CONFIG;
        if (config.enabled(HelperFeature.DUEL_SUMMARY) && attackAttempts > 0) {
            client.player.sendMessage(Text.literal("[PvP Helper] Fight ended. Manual attack attempts observed: "
                    + attackAttempts + "."), false);
        }
        if (config.enabled(HelperFeature.SURVIVAL_TIPS) && now - lastSurvivalTipMs >= 30_000L) {
            String tip = survivalTip(client);
            if (tip != null) {
                client.player.sendMessage(Text.literal("[PvP Helper] " + tip), false);
                lastSurvivalTipMs = now;
            }
        }
        attackAttempts = 0;
        combatWasActive = false;
    }

    private static String survivalTip(MinecraftClient client) {
        var player = client.player;
        for (int slot = 0; slot < player.getInventory().size(); slot++) {
            ItemStack stack = player.getInventory().getStack(slot);
            if (stack.isDamageable() && stack.getMaxDamage() > 0) {
                int remaining = stack.getMaxDamage() - stack.getDamage();
                if (remaining * 100 / stack.getMaxDamage() <= PvpHelper.CONFIG.lowDurabilityPercent) {
                    return "One of your carried items has low durability.";
                }
            }
        }
        if (player.getHealth() <= 8.0F) {
            return "Health is low; consider healing before re-engaging.";
        }
        if (!player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)
                && !player.getOffHandStack().isOf(Items.SHIELD)) {
            return "Your offhand has no totem or shield.";
        }
        if (countItems(client, Items.ENDER_PEARL, Items.GOLDEN_APPLE) < PvpHelper.CONFIG.lowStockThreshold) {
            return "Low stock of pearls and golden apples.";
        }
        return null;
    }

    private static void processCooldownCue(MinecraftClient client) {
        boolean enabled = combatWasActive && PvpHelper.CONFIG.enabled(HelperFeature.COMBAT_CUES);
        boolean ready = client.player.getAttackCooldownProgress(0.0F) >= 1.0F;
        if (enabled && ready && !previousCooldownReady) {
            client.getSoundManager().play(
                    PositionedSoundInstance.ui(SoundEvents.BLOCK_NOTE_BLOCK_HAT.value(), 1.0F, 0.45F));
        }
        previousCooldownReady = ready;
    }

    private static int countItems(MinecraftClient client, net.minecraft.item.Item first,
                                  net.minecraft.item.Item second) {
        int count = 0;
        for (int slot = 0; slot < client.player.getInventory().size(); slot++) {
            ItemStack stack = client.player.getInventory().getStack(slot);
            if (stack.isOf(first) || stack.isOf(second)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private static KitPreset detectKit(MinecraftClient client) {
        boolean hasMace = false;
        boolean hasSword = false;
        boolean hasUhc = false;
        boolean hasCrystal = false;
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = client.player.getInventory().getStack(slot);
            hasMace |= stack.isOf(Items.MACE);
            hasSword |= stack.isOf(Items.DIAMOND_SWORD) || stack.isOf(Items.NETHERITE_SWORD)
                    || stack.isOf(Items.IRON_SWORD) || stack.isOf(Items.STONE_SWORD)
                    || stack.isOf(Items.WOODEN_SWORD) || stack.isOf(Items.GOLDEN_SWORD);
            hasUhc |= stack.isOf(Items.GOLDEN_APPLE) || stack.isOf(Items.WATER_BUCKET)
                    || stack.isOf(Items.COBWEB);
            hasCrystal |= stack.isOf(Items.END_CRYSTAL) || stack.isOf(Items.OBSIDIAN);
        }
        if (hasMace) {
            return KitPreset.MACE;
        }
        if (hasCrystal) {
            return KitPreset.CRYSTAL;
        }
        if (hasUhc) {
            return KitPreset.UHC;
        }
        return hasSword ? KitPreset.SWORD : KitPreset.CUSTOM;
    }

    static void applyPreset(KitPreset preset) {
        PvpHelper.CONFIG.preset = preset;
    }
}
