package com.solar_grimoire.common.item.attachment;

import com.solar_grimoire.common.item.component.SolarEnergy;
import com.solar_grimoire.common.item.component.SolarEnergyDataComponent;
import com.solar_grimoire.common.item.enums.SolarCoreLevel;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import com.gto.registrylib.composite.ComponentItem;
import com.gto.registrylib.composite.ItemAttachment;
import com.gto.registrylib.tooltip.SubNode;
import com.gto.registrylib.tooltip.TooltipNodeCollector;
import lombok.Getter;

import static com.solar_grimoire.common.item.component.SolarEnergyDataComponent.SOLAR_ENERGY;

/**
 * 太阳能量核心附件
 * ----------------------------------------------------------------------------
 * 负责管理"太阳能量"的恢复与显示。能量数据通过 {@link SolarEnergyDataComponent#SOLAR_ENERGY}
 * DataComponent 持久化存储（含 current + max 两个 long 字段）。
 * <p>
 * <b>关键设计：DataComponent 层负责"默认值 + 持久化"，本附件仅负责"行为 + 显示"</b>
 * <ol>
 * <li>能量存储：SOLAR_ENERGY DataComponent 在物品注册时通过 {@code .properties()}
 * 写入默认值（current=0, max=SolarCoreLevel.maxEnergy），Codec 自动持久化，
 * StreamCodec 自动网络同步</li>
 * <li>能量恢复：inventoryTick 检测"白天 + 露天"条件，满足时累加 current</li>
 * <li>能量显示：isBarVisible/getBarWidth/getBarColor 控制物品栏能量条</li>
 * <li>Tooltip：collectTooltipNodes 显示当前能量 / 最大能量 / 恢复速率</li>
 * </ol>
 * 与其他附件的协作：
 * - 其他行为附件（矿石扩散器、法杖、治愈）统一通过 {@link SolarEnergyCoreAttachment#consumeEnergy}
 * 消耗能量，无需关心底层存储细节
 * ----------------------------------------------------------------------------
 */
public class SolarEnergyCoreAttachment extends ItemAttachment<ComponentItem> {

    /** 游戏内白天结束的时间阈值（Minecraft 一天 24000 tick，白天约 0~13000） */
    private static final long DAYTIME_END = 13000L;

    /** 物品栏中能量条的最大像素宽度（MC 原版标准） */
    private static final int BAR_MAX_WIDTH = 13;

    /** 能量条颜色：橙黄色系，契合"太阳能量"主题（RGB: 255, 170, 0） */
    private static final int BAR_COLOR = 0xFFAA00;

    /** 该附件所属的能量等级（决定存储上限与恢复速率） */
    @Getter
    private final SolarCoreLevel level;

    /**
     * 构造函数
     *
     * @param level 能量核心等级枚举，提供该物品的存储上限、恢复速率等数值
     */
    public SolarEnergyCoreAttachment(SolarCoreLevel level) {
        this.level = level;
    }

    /**
     * 根据当前附件的等级生成默认 Properties（含 SOLAR_ENERGY DataComponent）
     * 供 {@code .properties()} 调用使用，确保所有注册物品的 DataComponent 与 Attachment
     * 对应同一等级，避免"附件是 II 级但默认 max 却是 0"之类的错误。
     */
    public java.util.function.UnaryOperator<net.minecraft.world.item.Item.Properties> defaultProperties() {
        return p -> p
                .stacksTo(1)
                .component(SolarEnergyDataComponent.SOLAR_ENERGY,
                        SolarEnergy.ofMax(level.getMaxEnergy()));
    }

    /**
     * 服务器端每 tick 执行的逻辑：检测条件并恢复能量
     * <p>
     * 恢复条件：
     * 1. 游戏时间在白天（dayTime < 13000，约从日出到傍晚）
     * 2. 持有该物品的实体处于露天位置（天空可见）
     * <p>
     * 由于能量上限已通过 DataComponent 默认值注册，此处不再需要惰性初始化。
     *
     * @param item        宿主物品（ComponentItem 实例）
     * @param stack       物品栈（携带该物品的实际实例，能量数据存储在此）
     * @param serverLevel 服务器端世界实例
     * @param entity      持有该物品的实体（通常是玩家）
     * @param slot        物品所在的装备槽位
     */
    @Override
    public void inventoryTick(ComponentItem item, ItemStack stack, ServerLevel serverLevel,
                              Entity entity, EquipmentSlot slot) {
        long dayTime = serverLevel.getOverworldClockTime() % 24000L;
        if (dayTime >= DAYTIME_END) return;

        if (!serverLevel.canSeeSky(entity.blockPosition())) return;

        SolarEnergy energy = SolarEnergyDataComponent.SOLAR_ENERGY.getOrDefault(stack, SolarEnergy.EMPTY);

        // 能量上限若已通过 DataComponent 默认值注册，则此处直接按上限工作
        // 若未注册（兼容旧存档），则按需写入一次
        if (!energy.isInitialized()) {
            energy = SolarEnergy.ofMax(level.getMaxEnergy());
            SolarEnergyDataComponent.SOLAR_ENERGY.set(stack, energy);
        }

        if (energy.isFull()) return;

        long newCurrent = Math.min(energy.current() + level.getRechargeRate(), energy.max());
        if (newCurrent != energy.current()) {
            SolarEnergyDataComponent.SOLAR_ENERGY.set(stack, energy.withCurrent(newCurrent));
        }
    }

    /**
     * 控制能量条是否显示
     * 只要物品中存有能量（> 0）就显示能量条，方便玩家直观判断物品可用状态
     */
    @Override
    public Boolean isBarVisible(ComponentItem item, ItemStack stack) {
        return getEnergy(stack) > 0;
    }

    /**
     * 计算能量条的显示宽度（0 ~ 13 像素）
     * 按当前能量/最大能量的比例线性映射到 0~13 像素区间
     */
    @Override
    public Integer getBarWidth(ComponentItem item, ItemStack stack) {
        long max = getMaxEnergy(stack);
        if (max == 0) return 0;
        return (int) (BAR_MAX_WIDTH * (float) getEnergy(stack) / max);
    }

    /**
     * 能量条颜色（RGB 整数）
     * 统一使用橙黄色系，契合"太阳能量"主题
     */
    @Override
    public Integer getBarColor(ComponentItem item, ItemStack stack) {
        return BAR_COLOR;
    }

    /**
     * 收集物品悬浮提示（tooltip）的信息节点。
     * 通过 TooltipNodeCollector 添加能量信息行。
     * <p>
     * 显示格式：
     * 能量: 当前值 / 最大值
     * 恢复: 每 tick X 点能量（白天 + 露天条件）
     */
    @Override
    public void collectTooltipNodes(ComponentItem item, ItemStack stack, TooltipNodeCollector collector) {
        long currentEnergy = getEnergy(stack);
        long maxEnergy = getMaxEnergy(stack);

        collector.node(new SubNode.Basic(Component.translatable(
                "solar_grimoire.module.energy_core")));
        collector.node(new SubNode.Basic(Component.translatable(
                "solar_grimoire.tooltip.energy_core.energy", currentEnergy, maxEnergy)));

        collector.node(new SubNode.Basic(Component.translatable(
                "solar_grimoire.tooltip.energy_core.recharge", level.getRechargeRate())));
    }

    // ========================================================================
    // 静态工具方法：供其他附件读取/修改能量数据（转发到 SolarEnergyDataComponent）
    // 采用 static 设计以便跨附件直接调用，无需持有 SolarEnergyCoreAttachment 实例
    // ========================================================================

    /** 读取当前能量值；若组件未初始化则返回 0 */
    public static long getEnergy(ItemStack stack) {
        return SOLAR_ENERGY.getOrDefault(stack, SolarEnergy.EMPTY).current();
    }

    /** 读取能量上限值；若组件未初始化则返回 0 */
    public static long getMaxEnergy(ItemStack stack) {
        return SOLAR_ENERGY.getOrDefault(stack, SolarEnergy.EMPTY).max();
    }

    /** 设置能量值（保留 max 不变）；若组件未初始化则为 no-op */
    public static void setEnergy(ItemStack stack, long energy) {
        SolarEnergy current = SOLAR_ENERGY.getOrDefault(stack, SolarEnergy.EMPTY);
        if (!current.isInitialized()) return;
        SOLAR_ENERGY.set(stack, current.withCurrent(energy));
    }

    /**
     * 尝试消耗能量
     *
     * @return true = 能量充足，已扣除；false = 能量不足，无任何副作用
     */
    public static boolean consumeEnergy(ItemStack stack, long amount) {
        SolarEnergy current = SOLAR_ENERGY.getOrDefault(stack, SolarEnergy.EMPTY);
        if (!current.isInitialized() || current.current() < amount) return false;
        SOLAR_ENERGY.set(stack, current.withCurrent(current.current() - amount));
        return true;
    }
}
