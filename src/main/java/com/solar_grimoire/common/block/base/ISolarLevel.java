package com.solar_grimoire.common.block.base;

/**
 * 太阳能方块等级的统一接口。
 * <p>
 * 所有太阳能方块（聚能器、电池等）的等级枚举都应实现此接口，
 * 使得 {@link AbstractSolarBlockEntity} 可以通过统一的方式获取
 * 能量上限和每 tick 增量，无需关心具体是哪种方块。
 */
public interface ISolarLevel {

    /** 该等级对应的最大能量值 */
    long getMaxEnergy();

    /** 该等级对应的每 tick 能量产出/恢复量 */
    long getEnergyPerTick();
}
