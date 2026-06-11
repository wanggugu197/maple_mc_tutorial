package com.solar_grimoire.common.item.enums;

import lombok.Getter;

/**
 * 太阳法杖等级枚举
 * ----------------------------------------------------------------------------
 * 管理太阳法杖相关的参数：单次发射消耗、火球火焰持续时间、火球数量。
 * <p>
 * 这四个等级主要影响：
 * - 发射一次火球消耗多少能量（wandCost）
 * - 火球击中生物后赋予的燃烧持续 tick 数（wandFireDuration）
 * - 一次右键点击发射的火球数量（fireballCount），多个火球呈扇形散开
 * <p>
 * 参数设计说明（20 tick = 1 秒）：
 * - I 级：消耗 50 能量，单发射，3 秒燃烧
 * - II 级：消耗 100 能量，发射 5 个火球，5 秒燃烧
 * - III 级：消耗 200 能量，发射 13 个火球，8 秒燃烧
 * ----------------------------------------------------------------------------
 */
public enum SolarWandLevel {

    /** 等级 I - 基础款：消耗 50 能量，发射 1 个火球，3 秒燃烧 */
    I(50, 60, 1),

    /** 等级 II - 进阶款：消耗 100 能量，发射 5 个火球，5 秒燃烧 */
    II(100, 100, 5),

    /** 等级 III - 至尊款：消耗 200 能量，发射 13 个火球，8 秒燃烧 */
    III(200, 160, 13);

    /** 太阳法杖单次发射火球消耗的能量 */
    @Getter
    private final int wandCost;

    /** 火球击中后给生物添加的火焰燃烧时长（单位：tick，20 tick = 1 秒） */
    @Getter
    private final int wandFireDuration;

    /** 一次右键点击发射的火球数量（多个火球呈扇形散开，带随机轻微偏移） */
    @Getter
    private final int fireballCount;

    /**
     * @param wandCost         法杖单次消耗
     * @param wandFireDuration 火球火焰持续时间（tick）
     * @param fireballCount    一次发射的火球数量
     */
    private SolarWandLevel(int wandCost, int wandFireDuration, int fireballCount) {
        this.wandCost = wandCost;
        this.wandFireDuration = wandFireDuration;
        this.fireballCount = fireballCount;
    }
}
