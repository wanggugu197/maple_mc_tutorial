package com.solar_grimoire.common.block.base;

/**
 * 能量存储接口。
 * <p>
 * 任何具备能量存储能力的方块实体都可以实现此接口，
 * 为外部系统（导线、UI、其他机器）提供统一的能量查询入口。
 */
public interface IEnergyStorage {

    /** 当前存储的能量值 */
    long getEnergy();

    /** 最大能量容量 */
    long getMaxEnergy();

    /** 每 tick 的能量变化量（产出为正，消耗为负） */
    long getEnergyPerTick();

    /** 能量是否已满 */
    boolean isFull();
}
