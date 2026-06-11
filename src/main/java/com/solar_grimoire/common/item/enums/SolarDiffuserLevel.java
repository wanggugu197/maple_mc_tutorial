package com.solar_grimoire.common.item.enums;

import lombok.Getter;

/**
 * 太阳矿石扩散器等级枚举
 * ----------------------------------------------------------------------------
 * 管理矿石扩散器相关的参数：单次使用消耗、转换方块数量区间、扫描范围半径。
 * <p>
 * 这三个等级主要影响：
 * - 消耗多少能量才能触发一次扩散（diffuseCost）
 * - 以点击位置为中心扫描多大范围的方块（diffuseRange）
 * - 在范围内随机转换几个方块为矿石（diffuseMinCount ~ diffuseMaxCount）
 * <p>
 * 参数设计说明：
 * - 扫描范围为立方体：(2n+1) x (2n+1) x (2n+1)，中心方块跳过
 * - 转换数量从范围中随机等概率抽取一个整数
 * ----------------------------------------------------------------------------
 */
public enum SolarDiffuserLevel {

    /** 等级 I - 基础款：消耗 200 能量，3x3x3 范围，随机转换 2~4 个方块 */
    I(200, 2, 4, 3),

    /** 等级 II - 进阶款：消耗 300 能量，5x5x5 范围，随机转换 4~8 个方块 */
    II(300, 4, 8, 5),

    /** 等级 III - 至尊款：消耗 400 能量，7x7x7 范围，随机转换 8~16 个方块 */
    III(400, 8, 16, 7);

    /** 太阳矿石扩散器单次使用消耗的能量 */
    @Getter
    private final int diffuseCost;

    /** 矿石扩散器最小转换方块数量（随机区间下限） */
    @Getter
    private final int diffuseMinCount;

    /** 矿石扩散器最大转换方块数量（随机区间上限） */
    @Getter
    private final int diffuseMaxCount;

    /** 矿石扩散器扫描范围（以点击位置为中心，range x range x range 的立方体） */
    @Getter
    private final int diffuseRange;

    /**
     * @param diffuseCost     扩散器单次消耗
     * @param diffuseMinCount 扩散器最小转换数
     * @param diffuseMaxCount 扩散器最大转换数
     * @param diffuseRange    扩散器扫描半径（方块数）
     */
    private SolarDiffuserLevel(int diffuseCost, int diffuseMinCount, int diffuseMaxCount, int diffuseRange) {
        this.diffuseCost = diffuseCost;
        this.diffuseMinCount = diffuseMinCount;
        this.diffuseMaxCount = diffuseMaxCount;
        this.diffuseRange = diffuseRange;
    }
}
