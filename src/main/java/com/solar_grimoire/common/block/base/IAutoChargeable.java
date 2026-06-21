package com.solar_grimoire.common.block.base;

/**
 * 自动充能接口。
 * <p>
 * 实现此接口的方块实体具备"每 tick 自动尝试充能"的能力。
 * 由对应方块的 {@code getTicker()} 调度 {@link #tickCharge()}，
 * 内部会先调用 {@link #canCharge()} 判断环境条件是否满足。
 */
public interface IAutoChargeable {

    /** 执行一次充能 tick（包含环境检查、能量累积、粒子效果等） */
    void tickCharge();

    /** 当前是否满足充能的环境条件（光照、天气、遮挡等） */
    boolean canCharge();
}
