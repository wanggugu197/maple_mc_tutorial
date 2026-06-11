package com.solar_grimoire.common.item.enums;

import lombok.Getter;

/**
 * 太阳治愈等级枚举
 * ----------------------------------------------------------------------------
 * 管理太阳治愈法杖的参数：单次治愈消耗能量、恢复生命值。
 * <p>
 * 参数设计说明：
 * - 游戏中 1 心 = 2 点生命值
 * - I 级：消耗 100 能量，恢复 2 心（4 生命值）
 * - II 级：消耗 250 能量，恢复 5 心（10 生命值）
 * - III 级：消耗 500 能量，恢复 10 心（20 生命值）
 * ----------------------------------------------------------------------------
 */
public enum SolarHealLevel {

    /** 等级 I - 基础款：消耗 100 能量，恢复 2 心 */
    I(100, 4.0),

    /** 等级 II - 进阶款：消耗 250 能量，恢复 5 心 */
    II(250, 10.0),

    /** 等级 III - 至尊款：消耗 500 能量，恢复 10 心 */
    III(500, 20.0);

    /** 单次治愈消耗的能量 */
    @Getter
    private final int healCost;

    /** 单次治愈恢复的生命值（单位：半心，2.0 = 1 心） */
    @Getter
    private final double healAmount;

    /**
     * @param healCost   治愈消耗能量
     * @param healAmount 恢复生命值
     */
    private SolarHealLevel(int healCost, double healAmount) {
        this.healCost = healCost;
        this.healAmount = healAmount;
    }
}
