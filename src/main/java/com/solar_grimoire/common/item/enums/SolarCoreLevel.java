package com.solar_grimoire.common.item.enums;

import lombok.Getter;

/**
 * 太阳能量核心等级枚举
 * ----------------------------------------------------------------------------
 * 管理能量核心相关的参数：最大能量存储量、每 tick 恢复速率。
 * <p>
 * 这三个等级主要影响：
 * - 物品能量条的长度（maxEnergy）
 * - 白天露天时能量恢复的快慢（rechargeRate）
 * <p>
 * 参数设计说明：
 * - 游戏中 1 秒 = 20 tick
 * - I 级：1000 能量上限，每秒恢复 40，约 25 秒充满
 * - II 级：2500 能量上限，每秒恢复 80，约 31 秒充满
 * - III 级：5000 能量上限，每秒恢复 160，约 31 秒充满
 * ----------------------------------------------------------------------------
 */
public enum SolarCoreLevel {

    /** 等级 I - 基础款：1000 能量上限，每 tick 恢复 2 */
    I(1000, 2),

    /** 等级 II - 进阶款：2500 能量上限，每 tick 恢复 4 */
    II(2500, 4),

    /** 等级 III - 至尊款：5000 能量上限，每 tick 恢复 8 */
    III(5000, 8);

    /** 能量存储上限（该等级物品能积累的最大能量点数） */
    @Getter
    private final int maxEnergy;

    /** 每游戏 tick 的能量恢复量（在露天 + 白天条件下生效） */
    @Getter
    private final int rechargeRate;

    /**
     * @param maxEnergy    能量存储上限
     * @param rechargeRate 每 tick 恢复量
     */
    private SolarCoreLevel(int maxEnergy, int rechargeRate) {
        this.maxEnergy = maxEnergy;
        this.rechargeRate = rechargeRate;
    }
}
