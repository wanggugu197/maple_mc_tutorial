package com.solar_grimoire.common.item.attachment;

import com.solar_grimoire.common.item.enums.SolarHealLevel;

import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import com.gto.registrylib.composite.ComponentItem;
import com.gto.registrylib.tooltip.SubNode;
import com.gto.registrylib.tooltip.TooltipNodeCollector;
import com.mapleutillib.api.composite.ExtItemAttachment;

/**
 * 太阳治愈附件
 * 核心行为：玩家手持物品右键点击生物时消耗能量，恢复目标生命值。
 * 注意：对亡灵生物（僵尸、骷髅等）使用会因 instant_health 机制造成伤害。
 * 配合 SolarEnergyCoreAttachment 工作：消耗能量 → 恢复生命 → 播放音效
 */
public class SolarHealAttachment extends ExtItemAttachment<ComponentItem> {

    private final SolarHealLevel level;

    private static final float HEAL_SOUND_VOLUME = 0.5F;
    private static final float HEAL_SOUND_PITCH = 1.0F;

    public SolarHealAttachment(SolarHealLevel level) {
        this.level = level;
    }

    /**
     * 处理玩家右键点击生物的交互
     * 1. 检查并消耗能量
     * 2. 客户端直接返回 SUCCESS
     * 3. 服务端对目标执行治愈并播放音效
     */
    @Override
    public InteractionResult interactLivingEntity(ComponentItem item, Player player,
                                                  LivingEntity target, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        // 若挂载了模式切换器且当前模式非 HEAL，不接管
        if (SolarModeSwitchAttachment.hasModeSwitcher(stack) && SolarModeSwitchAttachment.getMode(stack) != SolarModeSwitchAttachment.MODE_HEAL) {
            return InteractionResult.PASS;
        }

        if (!SolarEnergyCoreAttachment.consumeEnergy(stack, level.getHealCost())) {
            return InteractionResult.FAIL;
        }

        if (player.level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        target.heal((float) level.getHealAmount());

        player.level().playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS,
                HEAL_SOUND_VOLUME, HEAL_SOUND_PITCH);

        return InteractionResult.SUCCESS;
    }

    /**
     * Tooltip 显示：消耗能量 + 恢复心数
     */
    @Override
    public void collectTooltipNodes(ComponentItem item, ItemStack stack, TooltipNodeCollector collector) {
        collector.node(new SubNode.Basic(Component.translatable(
                "solar_grimoire.module.heal")));
        collector.node(new SubNode.Basic(Component.translatable(
                "solar_grimoire.tooltip.heal.cost", level.getHealCost())));
        collector.node(new SubNode.Basic(Component.translatable(
                "solar_grimoire.tooltip.heal.restore", level.getHealAmount() / 2.0)));
    }
}
