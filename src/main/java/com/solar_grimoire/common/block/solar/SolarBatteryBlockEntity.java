package com.solar_grimoire.common.block.solar;

import com.solar_grimoire.common.block.SolarBlockRegistration;
import com.solar_grimoire.common.block.base.AbstractSolarBlockEntity;
import com.solar_grimoire.common.block.base.ISolarLevel;
import com.solar_grimoire.common.block.enums.SolarBatteryLevel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 太阳能量电池方块实体。
 * <p>
 * 继承自 {@link AbstractSolarBlockEntity}，只需实现少量抽象方法
 * 即可获得完整的能量存储、自动充能、融冰和序列化能力。
 */
public class SolarBatteryBlockEntity extends AbstractSolarBlockEntity {

    /** 融冰最大半径（能量充满时） */
    private static final int MAX_MELT_RADIUS = 6;
    /** NBT 数据键名 */
    private static final String NBT_DATA_KEY = "SolarBatteryData";

    public SolarBatteryBlockEntity(BlockPos pos, BlockState state) {
        super(SolarBlockRegistration.BLOCK_ENTITY_SOLAR_BATTERY.get(), pos, state);
    }

    public SolarBatteryBlockEntity(BlockPos pos, BlockState state, SolarBatteryLevel level) {
        super(SolarBlockRegistration.BLOCK_ENTITY_SOLAR_BATTERY.get(), pos, state, level);
    }

    // ── 抽象方法实现 ────────────────────────────────────────────

    @Override
    protected ISolarLevel extractLevelFromBlock(BlockState state) {
        if (state.getBlock() instanceof SolarBatteryBlock block) {
            return block.getBatteryLevel();
        }
        return null;
    }

    @Override
    protected ISolarLevel getFallbackLevel() {
        return SolarBatteryLevel.I;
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
        serverLevel.sendParticles(ParticleTypes.SMALL_FLAME, x, y, z,
                4,
                0.5, 0.1, 0.5,
                0.1);
        serverLevel.sendParticles(ParticleTypes.END_ROD, x, y, z,
                2,
                0.5, 0.1, 0.5,
                0.1);
    }
}
