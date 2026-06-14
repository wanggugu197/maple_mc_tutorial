package com.solar_grimoire.common.block.accumulator;

import com.solar_grimoire.common.block.SolarBlockRegistration;
import com.solar_grimoire.common.block.base.BaseRotatedBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import com.mojang.serialization.MapCodec;
import lombok.NonNull;

/**
 * 太阳能量聚能器方块。
 * ----------------------------------------------------------------------------
 * 一个需要露天 + 白天 + 非雨雪天气才能产能的功能性方块，共有 3 个等级。
 * <p>
 * 3 个等级作为<strong>独立方块</strong>注册到注册表中（见
 * {@link SolarBlockRegistration}），每格方块在世界中各自独立存在，
 * 等级由构造时传入的 {@code level} 决定。
 * <p>
 * 方块继承于 {@link BaseRotatedBlock}，具有水平朝向属性，放置时会根据
 * 玩家视角旋转到"正面朝向玩家"。
 * ----------------------------------------------------------------------------
 */
public class SolarEnergyAccumulatorBlock extends BaseRotatedBlock {

    /** 该聚能器的等级，在构造时确定后不可变 */
    private final SolarEnergyAccumulatorLevel level;

    /**
     * 构造函数，由注册代码调用。
     *
     * @param level      聚能器等级，决定能量参数
     * @param properties 方块的通用属性
     */
    public SolarEnergyAccumulatorBlock(SolarEnergyAccumulatorLevel level, Properties properties) {
        super(properties);
        this.level = level;
    }

    /**
     * MapCodec：仅用于方块的配置/数据生成阶段序列化 Properties。
     * 3 个等级的方块通过独立注册 id 区分，运行时由注册表查找实例，
     * 不会走到这里的 lambda。level 硬编码为 I 级，仅用于 codec 完整性。
     */
    private static final MapCodec<SolarEnergyAccumulatorBlock> CODEC = simpleCodec(
            props -> new SolarEnergyAccumulatorBlock(SolarEnergyAccumulatorLevel.I, props));

    /** 返回当前方块的 MapCodec（由 MC 方块注册流程使用） */
    @Override
    protected @NonNull MapCodec<? extends BaseRotatedBlock> codec() {
        return CODEC;
    }

    /** 获取该聚能器的等级（供 BlockEntity 查询使用） */
    public SolarEnergyAccumulatorLevel getAccumulatorLevel() {
        return level;
    }

    /**
     * 为该方块创建对应的 BlockEntity。
     * 使用"带等级参数"的构造器直接注入数值，避免 BlockEntity 再去查询
     * 方块状态（更直接也更安全）。
     */
    @Override
    public BlockEntity newBlockEntity(@org.jspecify.annotations.NonNull BlockPos pos, @org.jspecify.annotations.NonNull BlockState state) {
        return new SolarEnergyAccumulatorBlockEntity(pos, state, level);
    }

    /**
     * 方块 tick 调度器。
     * <p>
     * <b>服务端独有逻辑</b>：客户端不参与能量积累，因此直接返回 null。
     * 同时会校验 {@code type} 是否匹配 {@link SolarBlockRegistration#BLOCK_ENTITY_SOLAR_ACCUMULATOR}，
     * 防止其他类型的 BlockEntity 被错误 tick。
     *
     * @param level 所在世界（客户端/服务端可通过 level.isClientSide() 区分）
     * @param state 方块状态
     * @param type  被 tick 的 BlockEntity 类型
     * @param <T>   BlockEntity 类型参数
     * @return 一个将 tick 转发给 BlockEntity.tick() 的匿名调度器
     */
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, @NonNull BlockState state, @NonNull BlockEntityType<T> type) {
        // 客户端不需要 tick——能量计算完全发生在服务端
        if (level.isClientSide()) return null;
        // 类型校验：只有我们自己注册的 BlockEntity 才走 tick 逻辑
        if (type != SolarBlockRegistration.BLOCK_ENTITY_SOLAR_ACCUMULATOR.get()) return null;

        return (_, _, _, entity) -> {
            if (entity instanceof SolarEnergyAccumulatorBlockEntity coreEntity) {
                coreEntity.tick();
            }
        };
    }
}
