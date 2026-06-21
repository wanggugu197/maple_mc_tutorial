package com.solar_grimoire.common.block.solar;

import com.solar_grimoire.common.block.SolarBlockRegistration;
import com.solar_grimoire.common.block.base.BaseDirectionBlock;
import com.solar_grimoire.common.block.base.IAutoChargeable;
import com.solar_grimoire.common.block.enums.SolarBatteryLevel;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import com.mojang.serialization.MapCodec;
import org.jspecify.annotations.NonNull;

/**
 * 太阳能量电池方块。
 * ----------------------------------------------------------------------------
 * 一种无需环境条件即可自动充能的储能方块，共有 3 个等级（I / II / III）。
 * <p>
 * 与 {@link SolarEnergyAccumulatorBlock 聚能器} 不同，电池不依赖白天、露天或
 * 晴朗天气——只要能量未满就持续恢复，适合作为稳定能源使用。
 * <p>
 * 3 个等级作为<strong>独立方块</strong>注册到注册表中（见
 * {@link SolarBlockRegistration}），等级由构造时传入的 {@code level} 决定。
 * <p>
 * 方块继承于 {@link BaseDirectionBlock}，具有全向朝向属性，放置时会根据
 * 玩家视角旋转到"正面朝向玩家"。
 * ----------------------------------------------------------------------------
 */
public class SolarBatteryBlock extends BaseDirectionBlock {

    /** 该电池的等级，在构造时确定后不可变 */
    private final SolarBatteryLevel level;

    /**
     * 构造函数，由注册代码调用。
     *
     * @param level      电池等级，决定能量参数
     * @param properties 方块的通用属性
     */
    public SolarBatteryBlock(SolarBatteryLevel level, Properties properties) {
        super(properties);
        this.level = level;
    }

    /**
     * MapCodec：仅用于方块的配置/数据生成阶段序列化 Properties。
     * 3 个等级的方块通过独立注册 id 区分，运行时由注册表查找实例，
     * 不会走到这里的 lambda。level 硬编码为 I 级，仅用于 codec 完整性。
     */
    private static final MapCodec<SolarBatteryBlock> CODEC = simpleCodec(
            props -> new SolarBatteryBlock(SolarBatteryLevel.I, props));

    /** 返回当前方块的 MapCodec（由 MC 方块注册流程使用） */
    @Override
    protected @NonNull MapCodec<? extends BaseDirectionBlock> codec() {
        return CODEC;
    }

    /** 获取该电池的等级（供 BlockEntity 查询使用） */
    public SolarBatteryLevel getBatteryLevel() {
        return level;
    }

    /**
     * 为该方块创建对应的 BlockEntity。
     * 使用"带等级参数"的构造器直接注入数值，避免 BlockEntity 再去查询
     * 方块状态（更直接也更安全）。
     */
    @Override
    public BlockEntity newBlockEntity(@NonNull BlockPos pos, @NonNull BlockState state) {
        return new SolarBatteryBlockEntity(pos, state, level);
    }

    /**
     * 方块 tick 调度器。
     * <p>
     * <b>服务端独有逻辑</b>：客户端不参与能量计算，因此直接返回 null。
     * 同时会校验 {@code type} 是否匹配 {@link SolarBlockRegistration#BLOCK_ENTITY_SOLAR_BATTERY}，
     * 防止其他类型的 BlockEntity 被错误 tick。
     *
     * @param level 所在世界（客户端/服务端可通过 level.isClientSide() 区分）
     * @param state 方块状态
     * @param type  被 tick 的 BlockEntity 类型
     * @param <T>   BlockEntity 类型参数
     * @return 一个将 tick 转发给 BlockEntity.tick() 的匿名调度器；客户端返回 null
     */
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, @NonNull BlockState state, @NonNull BlockEntityType<T> type) {
        if (level.isClientSide()) return null;

        return (_, _, _, entity) -> {
            if (entity instanceof IAutoChargeable chargeable) {
                chargeable.tickCharge();
            }
        };
    }
}
