package com.solar_grimoire.common.block.accumulator;

import lombok.Getter;

/**
 * 太阳能量聚能器等级枚举。
 * ----------------------------------------------------------------------------
 * 定义 3 个等级的聚能器参数，供 {@link SolarEnergyAccumulatorBlock} 与
 * {@link SolarEnergyAccumulatorBlockEntity} 在构造时查询使用。
 * <p>
 * <b>注意：</b>
 * 这些参数<strong>不应</strong>写入磁盘（NBT）—— BlockEntity 在加载时
 * 通过方块状态重新查询等级，这样你在开发期调整等级数值后，
 * 已经放置在世界中的方块也能享受到新的参数。
 * ----------------------------------------------------------------------------
 */
public enum SolarEnergyAccumulatorLevel {

    /** 等级 I - 基础款 */
    I(5000, 1),

    /** 等级 II - 进阶款 */
    II(15000, 2),

    /** 等级 III - 至尊款 */
    III(50000, 7);

    /** 能量存储上限 */
    @Getter
    private final int maxEnergy;

    /** 每游戏 tick 的能量获取量 */
    @Getter
    private final int energyPerTick;

    /**
     * @param maxEnergy     能量存储上限
     * @param energyPerTick 每 tick 能量获取量
     */
    private SolarEnergyAccumulatorLevel(int maxEnergy, int energyPerTick) {
        this.maxEnergy = maxEnergy;
        this.energyPerTick = energyPerTick;
    }
}
