package com.solar_grimoire.common.item.attachment;

import com.solar_grimoire.common.item.enums.SolarWandLevel;

import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.hurtingprojectile.SmallFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import com.gto.registrylib.composite.ComponentItem;
import com.gto.registrylib.composite.ItemAttachment;
import com.gto.registrylib.tooltip.SubNode;
import com.gto.registrylib.tooltip.TooltipNodeCollector;

/**
 * 太阳法杖附件
 * ----------------------------------------------------------------------------
 * 核心行为：玩家手持物品右键点击空气时消耗能量，向视线方向发射火球实体。
 * 火球对碰撞的生物造成伤害并点燃火焰效果（由 MC 原版 SmallFireball 自动实现）。
 * <p>
 * 等级差异化设计：
 * - I 级：发射 1 个火球，燃烧 3 秒
 * - II 级：发射 5 个火球（扇形散开），燃烧 5 秒
 * - III 级：发射 13 个火球（扇形散开），燃烧 8 秒
 * <p>
 * 本附件配合 SolarEnergyCoreAttachment 工作：
 * - 消耗能量 -> 发射火球 -> 添加冷却（避免连射）
 * - 冷却由 ItemCooldowns 管理，不影响能量恢复
 * ----------------------------------------------------------------------------
 */
public class SolarWandAttachment extends ItemAttachment<ComponentItem> {

    /** 该附件绑定的太阳法杖等级，决定能量消耗、发射数量、伤害与燃烧时长 */
    private final SolarWandLevel level;

    /** 火球生成位置向前偏移量（避免从玩家体内发射） */
    private static final double FIREBALL_SPAWN_OFFSET = 0.5;

    /** 火球扇形散开的角度步长（单位：度，转弧度计算） */
    private static final double ANGLE_STEP_DEGREES = 5.0;

    /** 火球垂直扰动的最大角度范围（±约 2.3°） */
    private static final double PITCH_OFFSET_MAX = 0.08;

    /** 基础冷却时间（tick），高等级会额外增加 */
    private static final int BASE_COOLDOWN_TICKS = 10;

    /** 每个额外火球增加的冷却时间（tick） */
    private static final int COOLDOWN_PER_FIREBALL = 3;

    /** 发射音效音量 */
    private static final float SOUND_VOLUME = 0.5F;

    /** 发射音效音调基准值 */
    private static final float SOUND_PITCH_BASE = 0.4F;

    /** 发射音效音调随机范围最小值 */
    private static final float SOUND_PITCH_MIN = 0.8F;

    /**
     * 构造函数
     *
     * @param level 太阳法杖等级枚举
     */
    public SolarWandAttachment(SolarWandLevel level) {
        this.level = level;
    }

    /**
     * 处理玩家右键点击空气的交互逻辑
     * <p>
     * 【短路类回调】：按附件挂载顺序调用，首个返回非 PASS 的方法将终止后续调用
     * <p>
     * 执行流程：
     * 1. 尝试消耗能量（能量不足则失败）
     * 2. 客户端直接返回 SUCCESS（由服务端执行真实逻辑）
     * 3. 服务端：
     * - 根据等级确定发射的火球数量与扇形散开角度
     * - 为每个火球计算带水平/垂直偏移的飞行方向
     * - 创建 SmallFireball 实体并设置伤害
     * - 播放发射音效
     * - 给宿主物品添加冷却
     *
     * @param item   宿主物品（ComponentItem 实例）
     * @param world  世界实例（用于判断客户端/服务端、播放音效、生成实体）
     * @param player 执行交互的玩家（提供视线方向、眼睛位置、冷却管理）
     * @param hand   使用的手（主手/副手，决定从哪只手持物品读取物品实例）
     * @return InteractionResult：
     *         - SUCCESS：火球发射成功（能量已消耗）
     *         - FAIL：能量不足，火球未发射
     *         - PASS：本附件未参与本次点击（由其他逻辑接管）
     */
    @Override
    public InteractionResult use(ComponentItem item, Level world, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        // 若挂载了模式切换器且当前模式非 FIREBALL，不接管
        if (SolarModeSwitchAttachment.hasModeSwitcher(stack) && SolarModeSwitchAttachment.getMode(stack) != SolarModeSwitchAttachment.MODE_FIREBALL) {
            return InteractionResult.PASS;
        }

        // 先检查并扣除能量：能量不足则返回 FAIL，玩家无任何效果
        if (!SolarEnergyCoreAttachment.consumeEnergy(stack, level.getWandCost())) {
            return InteractionResult.FAIL;
        }

        // 客户端只需要返回 SUCCESS 以确保玩家动作正常（真正的火球生成仅在服务端执行）
        if (world.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        // ====================================================================
        // 阶段 1：获取基本发射参数
        // ====================================================================

        // 玩家视线方向向量（已归一化）
        Vec3 look = player.getLookAngle();
        // 从玩家眼睛位置向前偏移，避免火球从玩家体内发射
        Vec3 spawnPos = player.getEyePosition().add(look.scale(FIREBALL_SPAWN_OFFSET));

        int fireballCount = level.getFireballCount();
        RandomSource random = world.getRandom();

        // ====================================================================
        // 阶段 2：计算每个火球的飞行方向并发射
        // ====================================================================

        // 根据火球数量计算扇形散开的角度间隔（单位：弧度）
        // 1 个火球：无偏移；5 个火球：±7.5°；13 个火球：-10° / 0° / +10°
        double angleStep = Math.toRadians(ANGLE_STEP_DEGREES);
        // 起始角度：让火球对称分布在中心视线两侧
        double startAngle = -angleStep * (fireballCount - 1) / 2.0;

        for (int i = 0; i < fireballCount; i++) {
            // 当前火球的水平偏转角（绕 Y 轴旋转）
            double yawOffset = startAngle + angleStep * i;

            // 加上一点随机的上下偏移（俯仰角扰动），让多火球发射更有动感
            double pitchOffset = random.nextDouble() * PITCH_OFFSET_MAX - PITCH_OFFSET_MAX / 2;

            // 计算带偏移的飞行方向：
            // 先将视线方向绕 Y 轴旋转 yawOffset 弧度
            // 这是一个简化的 2D 旋转（仅水平方向），足以实现扇形效果
            double cosYaw = Math.cos(yawOffset);
            double sinYaw = Math.sin(yawOffset);

            // 简化处理：对 look 的 x/z 分量做水平旋转，y 分量加扰动
            double dirX = look.x * cosYaw - look.z * sinYaw;
            double dirZ = look.x * sinYaw + look.z * cosYaw;
            double dirY = look.y + pitchOffset;

            // 构造火球飞行方向向量
            Vec3 direction = new Vec3(dirX, dirY, dirZ);

            // ====================================================================
            // 阶段 2a：创建火球实体并配置参数
            // ====================================================================

            SmallFireball fireball = new SmallFireball(world, player, direction);
            fireball.setPos(spawnPos.x, spawnPos.y, spawnPos.z);

            // 将火球实体加入世界
            world.addFreshEntity(fireball);
        }

        // ====================================================================
        // 阶段 3：播放发射音效
        // ====================================================================

        // playSound 参数说明：
        // 参数 1：null（不指定特定生物）
        // 参数 2~4：玩家坐标
        // 参数 5：播放的声音事件（原版打火石点燃音效）
        // 参数 6：音量
        // 参数 7：音调随机化（以产生轻微变化）
        world.playSound(
                null,
                player.getX(), player.getY(), player.getZ(),
                SoundEvents.FIRECHARGE_USE,
                SoundSource.PLAYERS,
                SOUND_VOLUME,
                SOUND_PITCH_BASE / (random.nextFloat() * SOUND_PITCH_BASE + SOUND_PITCH_MIN));

        // ====================================================================
        // 阶段 4：添加物品冷却
        // 防止玩家连射（每个玩家独立冷却：10 tick = 0.5 秒）
        // 注：冷却时间与等级关联，高等级消耗大，冷却也稍长
        // ====================================================================
        int cooldownTicks = BASE_COOLDOWN_TICKS + fireballCount * COOLDOWN_PER_FIREBALL;
        player.getCooldowns().addCooldown(item.getDefaultInstance(), cooldownTicks);

        return InteractionResult.SUCCESS;
    }

    /**
     * 收集物品悬浮提示的信息节点。
     * 通过 TooltipNodeCollector 添加法杖性能参数。
     * <p>
     * 显示格式：
     * 消耗: X 能量/次
     * 发射: N 个火球（扇形）
     * 伤害: 每个 +X.0 点
     * 燃烧: N 秒
     *
     * @param item      宿主物品
     * @param stack     物品栈
     * @param collector 提示节点收集器
     */
    @Override
    public void collectTooltipNodes(ComponentItem item, ItemStack stack, TooltipNodeCollector collector) {
        int fireballCount = level.getFireballCount();
        int fireDurationSec = level.getWandFireDuration() / 20; // tick 转秒

        // 模块名称头
        collector.node(new SubNode.Basic(Component.translatable(
                "solar_grimoire.module.wand")));

        // 消耗信息行
        collector.node(new SubNode.Basic(Component.translatable(
                "solar_grimoire.tooltip.wand.cost", level.getWandCost())));

        // 火球数量行
        String fireballKey = fireballCount > 1 ? "solar_grimoire.tooltip.wand.fireballs_fan" : "solar_grimoire.tooltip.wand.fireballs";
        collector.node(new SubNode.Basic(Component.translatable(fireballKey, fireballCount)));

        // 燃烧时长行
        collector.node(new SubNode.Basic(Component.translatable(
                "solar_grimoire.tooltip.wand.burn", fireDurationSec)));
    }
}
