package com.solar_grimoire.common.item.attachment;

import com.solar_grimoire.common.item.enums.SolarCoreLevel;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import com.gto.registrylib.composite.ComponentItem;
import com.gto.registrylib.composite.ItemAttachment;
import com.gto.registrylib.tooltip.SubNode;
import com.gto.registrylib.tooltip.TooltipNodeCollector;
import lombok.Getter;

/**
 * 太阳能量核心附件
 * ----------------------------------------------------------------------------
 * 所有太阳能量物品的基础附件，负责管理能量的存储、恢复与显示。
 * <p>
 * 工作机制：
 * 1. 能量存储：通过 ItemStack 的 CustomData 组件持久化到物品 NBT 中
 * 2. 能量恢复：在 inventoryTick 中检测两个条件（白天 + 露天），满足时自动增加能量
 * 3. 能量显示：通过 isBarVisible/getBarWidth/getBarColor 控制物品栏下方的能量条
 * 4. Tooltip 显示：通过 collectTooltipNodes 在物品悬浮提示中显示当前能量值与最大能量上限
 * <p>
 * 与其他附件的协作：
 * - 其他行为附件（如矿石扩散器、法杖）通过调用本类的静态方法
 * consumeEnergy() 来消耗能量，无需了解能量的底层存储细节
 * ----------------------------------------------------------------------------
 */
public class SolarEnergyCoreAttachment extends ItemAttachment<ComponentItem> {

    /** NBT 中存储当前能量值的键名，所有能量物品共享同一键以保证逻辑一致 */
    private static final String ENERGY_KEY = "SolarEnergy";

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
     * 服务器端每 tick 执行的逻辑：检测条件并恢复能量
     * <p>
     * 恢复条件：
     * 1. 游戏时间在白天（dayTime < 13000，约从日出到傍晚）
     * 2. 持有该物品的实体处于露天位置（天空可见）
     * <p>
     * 注意：能量达到上限后自动停止累加，避免性能浪费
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
        // 条件 1：时间在白天（0~13000 tick 约等于日出到傍晚）
        long dayTime = serverLevel.getOverworldClockTime() % 24000L;
        if (dayTime >= DAYTIME_END) return;

        // 条件 2：实体位置在露天（天空可见）
        if (!serverLevel.canSeeSky(entity.blockPosition())) return;

        // 如果能量已满则跳过，避免不必要的 set 操作（NBT 写操作比读更昂贵）
        int currentEnergy = getEnergy(stack);
        if (currentEnergy >= level.getMaxEnergy()) return;

        // 累加能量，取累加值与上限的较小者（避免溢出）
        int newEnergy = Math.min(currentEnergy + level.getRechargeRate(), level.getMaxEnergy());
        setEnergy(stack, newEnergy);
    }

    /**
     * 控制能量条是否显示
     * 只要物品中存有能量（> 0）就显示能量条，方便玩家直观判断物品可用状态
     *
     * @param item  宿主物品
     * @param stack 物品栈
     * @return true = 显示能量条，false = 不显示
     */
    @Override
    public Boolean isBarVisible(ComponentItem item, ItemStack stack) {
        return getEnergy(stack) > 0;
    }

    /**
     * 计算能量条的显示宽度（0 ~ 13 像素）
     * 按当前能量/最大能量的比例线性映射到 0~13 像素区间
     *
     * @param item  宿主物品
     * @param stack 物品栈
     * @return 能量条像素宽度（0~13）
     */
    @Override
    public Integer getBarWidth(ComponentItem item, ItemStack stack) {
        return (int) (BAR_MAX_WIDTH * (float) getEnergy(stack) / level.getMaxEnergy());
    }

    /**
     * 能量条颜色（RGB 整数）
     * 统一使用橙黄色系，契合"太阳能量"主题
     * 若要根据等级区分颜色，可在此处根据 level 枚举返回不同值
     *
     * @param item  宿主物品
     * @param stack 物品栈
     * @return RGB 颜色整数，格式 0xRRGGBB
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
     *
     * @param item      宿主物品（ComponentItem 实例）
     * @param stack     物品栈（携带能量数据的实际实例）
     * @param collector 提示节点收集器，用于向 tooltip 添加自定义行
     */
    @Override
    public void collectTooltipNodes(ComponentItem item, ItemStack stack, TooltipNodeCollector collector) {
        int currentEnergy = getEnergy(stack);
        int maxEnergy = level.getMaxEnergy();

        collector.node(new SubNode.Basic(Component.translatable(
                "solar_grimoire.module.energy_core")));
        collector.node(new SubNode.Basic(Component.translatable(
                "solar_grimoire.tooltip.energy_core.energy", currentEnergy, maxEnergy)));

        collector.node(new SubNode.Basic(Component.translatable(
                "solar_grimoire.tooltip.energy_core.recharge", level.getRechargeRate())));
    }

    // ========================================================================
    // 静态工具方法：供本附件或其他附件读取/修改能量数据
    // 采用 static 设计以便跨附件直接调用，无需持有 SolarEnergyCoreAttachment 实例
    // ========================================================================

    /**
     * 读取物品中当前存储的能量值
     * 使用 getOrDefault + getIntOr 的组合，兼容新物品（还没有自定义数据）的情况
     *
     * @param stack 物品栈
     * @return 当前能量整数；若从未存储则返回 0
     */
    public static int getEnergy(ItemStack stack) {
        // 获取 CustomData 组件（MC 1.21+ 的标准数据存储方式），若不存在则返回空对象
        CustomData data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        // 从 NBT 中读取能量值，key 不存在时默认返回 0
        return data.copyTag().getIntOr(ENERGY_KEY, 0);
    }

    /**
     * 设置物品中存储的能量值
     * 流程：读取现有 CustomData → 写入/覆盖 ENERGY_KEY → 将修改后的数据写回物品
     *
     * @param stack  物品栈（需要修改 NBT 的物品实例）
     * @param energy 要设置的新能量值
     */
    public static void setEnergy(ItemStack stack, int energy) {
        // 读取当前 CustomData 的 NBT 副本（copyTag 返回可变副本）
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        // 将能量值写入 NBT
        tag.putInt(ENERGY_KEY, energy);
        // 用修改后的 NBT 构造新的 CustomData 组件并写回物品栈
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    /**
     * 尝试消耗能量：其他附件在执行行为前调用以消耗能量
     *
     * @param stack  物品栈
     * @param amount 需要消耗的能量值
     * @return true = 能量充足，已扣除；false = 能量不足，无任何副作用
     */
    public static boolean consumeEnergy(ItemStack stack, int amount) {
        int energy = getEnergy(stack);
        if (energy < amount) return false;
        setEnergy(stack, energy - amount);
        return true;
    }
}
