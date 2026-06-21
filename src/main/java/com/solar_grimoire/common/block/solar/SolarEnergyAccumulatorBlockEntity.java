package com.solar_grimoire.common.block.solar;

import com.solar_grimoire.common.block.SolarBlockRegistration;
import com.solar_grimoire.common.block.base.AbstractSolarBlockEntity;
import com.solar_grimoire.common.block.base.ISolarLevel;
import com.solar_grimoire.common.block.enums.SolarEnergyAccumulatorLevel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 太阳能量聚能器方块实体。
 * <p>
 * 继承自 {@link AbstractSolarBlockEntity}，只需实现少量抽象方法
 * 即可获得完整的能量存储、自动充能、融冰和序列化能力。
 * <p>
 * <b>产能生效条件（全部满足才会积累能量）：</b>
 * <ol>
 * <li>运行在服务端</li>
 * <li>方块位置天空光照足够强</li>
 * <li>方块上方没有遮挡</li>
 * <li>当前没有下雨或打雷</li>
 * <li>能量未达到上限</li>
 * </ol>
 */
public class SolarEnergyAccumulatorBlockEntity extends AbstractSolarBlockEntity {

    /** 融冰最大半径（能量充满时） */
    private static final int MAX_MELT_RADIUS = 4;
    /** NBT 数据键名 */
    private static final String NBT_DATA_KEY = "SolarEnergyAccumulatorData";

    public SolarEnergyAccumulatorBlockEntity(BlockPos pos, BlockState state) {
        super(SolarBlockRegistration.BLOCK_ENTITY_SOLAR_ACCUMULATOR.get(), pos, state);
    }

    public SolarEnergyAccumulatorBlockEntity(BlockPos pos, BlockState state,
                                             SolarEnergyAccumulatorLevel level) {
        super(SolarBlockRegistration.BLOCK_ENTITY_SOLAR_ACCUMULATOR.get(), pos, state, level);
    }

    // ── 抽象方法实现 ────────────────────────────────────────────

    @Override
    protected ISolarLevel extractLevelFromBlock(BlockState state) {
        if (state.getBlock() instanceof SolarEnergyAccumulatorBlock block) {
            return block.getAccumulatorLevel();
        }
        return null;
    }

    @Override
    protected ISolarLevel getFallbackLevel() {
        return SolarEnergyAccumulatorLevel.I;
    }

    @Override
    protected int getMaxMeltRadius() {
        return MAX_MELT_RADIUS;
    }

    @Override
    protected String getNbtDataKey() {
        return NBT_DATA_KEY;
    }

    @Override
    protected void spawnChargeParticles() {
        if (!(level instanceof ServerLevel serverLevel)) return;
        double x = worldPosition.getX() + 0.5;
        double y = worldPosition.getY() + 1.1;
        double z = worldPosition.getZ() + 0.5;
        serverLevel.sendParticles(ParticleTypes.END_ROD, x, y, z,
                4,
                0.3, 0.1, 0.3,
                0.03);
        serverLevel.sendParticles(ParticleTypes.LAVA, x, y, z,
                2,
                0.15, 0.05, 0.15,
                0.01);
    }
}
