package com.solar_grimoire.common.item.attachment;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

import com.gto.registrylib.composite.ComponentItem;
import com.gto.registrylib.tooltip.SubNode;
import com.gto.registrylib.tooltip.TooltipNodeCollector;
import com.mapleutillib.api.composite.ExtItemAttachment;

/**
 * 太阳模式切换附件 — 纯模式选择器。
 * 不包含任何具体行为逻辑，只负责：
 * 1. 潜行+右键空气 → 循环切换模式
 * 2. 通过 NBT 持久化当前模式
 * 3. Tooltip 显示当前模式及说明
 * <p>
 * 具体行为由三个独立附件负责：
 * {@link SolarOreDiffuserAttachment} / {@link SolarWandAttachment} / {@link SolarHealAttachment}
 * 它们各自检查当前模式来决定是否执行。
 */
public class SolarModeSwitchAttachment extends ExtItemAttachment<ComponentItem> {

    private static final String MODE_KEY = "SolarToolMode";

    public static final int MODE_DIFFUSE = 0;
    public static final int MODE_FIREBALL = 1;
    public static final int MODE_HEAL = 2;
    public static final int MODE_COUNT = 3;

    public SolarModeSwitchAttachment() {}

    // ==================== NBT 模式读写（公开静态，供独立附件查询） ====================

    /**
     * 读取当前模式。若 NBT 中没有该键则返回 {@link #MODE_DIFFUSE}。
     */
    public static int getMode(ItemStack stack) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return tag.getIntOr(MODE_KEY, MODE_DIFFUSE);
    }

    /**
     * 判断物品上是否挂载了模式切换器。
     * 若 NBT 中存在模式键，说明该物品使用多模式机制。
     */
    public static boolean hasModeSwitcher(ItemStack stack) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return tag.contains(MODE_KEY);
    }

    /**
     * 获取模式显示名称对应的翻译键。
     */
    public static String getModeNameKey(int mode) {
        return switch (mode) {
            case MODE_DIFFUSE -> "solar_grimoire.mode.diffuse";
            case MODE_FIREBALL -> "solar_grimoire.mode.fireball";
            case MODE_HEAL -> "solar_grimoire.mode.heal";
            default -> "solar_grimoire.mode.unknown";
        };
    }

    /**
     * 获取模式显示名称组件。
     */
    public static Component getModeName(int mode) {
        return Component.translatable(getModeNameKey(mode));
    }

    private static void setMode(ItemStack stack, int mode) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.putInt(MODE_KEY, mode);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    private static int cycleMode(ItemStack stack) {
        int newMode = (getMode(stack) + 1) % MODE_COUNT;
        setMode(stack, newMode);
        return newMode;
    }

    // ==================== use: 潜行+右键切换模式 ====================

    @Override
    public InteractionResult use(ComponentItem item, Level world, Player player, InteractionHand hand) {
        if (!player.isShiftKeyDown()) return InteractionResult.PASS;

        ItemStack stack = player.getItemInHand(hand);
        if (world.isClientSide()) return InteractionResult.SUCCESS;

        int newMode = cycleMode(stack);
        player.sendOverlayMessage(Component.translatable(
                "solar_grimoire.message.mode_switch", getModeName(newMode)));
        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.3F, 1.5F);
        return InteractionResult.SUCCESS;
    }

    // ==================== Tooltip ====================

    @Override
    public void collectTooltipNodes(ComponentItem item, ItemStack stack, TooltipNodeCollector collector) {
        int currentMode = getMode(stack);

        collector.node(new SubNode.Basic(Component.translatable(
                "solar_grimoire.module.mode_switch")));
        collector.node(new SubNode.Basic(Component.translatable(
                "solar_grimoire.tooltip.mode_switch", getModeName(currentMode))));
        collector.node(new SubNode.Basic(Component.literal("")));
    }
}
