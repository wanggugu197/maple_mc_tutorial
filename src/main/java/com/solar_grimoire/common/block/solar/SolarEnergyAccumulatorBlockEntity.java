package com.solar_grimoire.common.block.solar;

import com.solar_grimoire.common.block.SolarBlockRegistration;
import com.solar_grimoire.common.block.base.DirectionBlockEntity;

import com.solar_grimoire.common.block.enums.SolarEnergyAccumulatorLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import lombok.Getter;
import org.jspecify.annotations.NonNull;

/**
 * 太阳能量聚能器方块实体。
 * ----------------------------------------------------------------------------
 * 保存聚能器的当前能量值，并在服务端每 tick 检测环境条件后累积能量。
 * 能量上限与每 tick 增量由 {@link SolarEnergyAccumulatorLevel} 派生，
 * 不单独存盘，以便你在开发期调整等级参数后已放置的方块仍能享受到新数值。
 * <p>
 * <b>产能生效条件（全部满足才会积累能量）：</b>
 * <ol>
 * <li>运行在服务端（由 getTicker 保证，客户端不调度 tick）</li>
 * <li>方块位置天空光照足够强（{@link #SKY_BRIGHTNESS_THRESHOLD}）</li>
 * <li>方块上方没有遮挡</li>
 * <li>当前没有下雨或打雷</li>
 * <li>能量未达到上限</li>
 * </ol>
 * ----------------------------------------------------------------------------
 */
public class SolarEnergyAccumulatorBlockEntity extends DirectionBlockEntity {

    /** NBT 键名：当前能量值（唯一需要持久化到磁盘的字段） */
    private static final String TAG_ENERGY = "Energy";
    /** 天空光照阈值（0-15，达到该值才能产能） */
    private static final int SKY_BRIGHTNESS_THRESHOLD = 10;
    /** 粒子生成频率（每 N 个 tick 生成一次，避免每 tick 都生成导致卡顿） */
    private static final long PARTICLE_INTERVAL = 20L;
    /** 融冰半径上限（能量充满时，以方块为中心的检查半径） */
    private static final int MAX_MELT_RADIUS = 4;
    /** 融冰检查频率（每 N 个游戏 tick 检查一次，降低性能开销） */
    private static final long MELT_CHECK_INTERVAL = 80L;

    /** 当前能量值：在 tick 中累积，使用 long 确保大数值不溢出 */
    @Getter
    private long energy;
    /** 能量上限：由等级派生，不存盘，类型与 energy 统一为 long。 */
    @Getter
    private long maxEnergy = -1L;
    /** 每 tick 能量获取量：由等级派生，不存盘，类型与 energy 统一为 long */
    @Getter
    private long energyPerTick;

    public SolarEnergyAccumulatorBlockEntity(BlockPos pos, BlockState state) {
        super(SolarBlockRegistration.BLOCK_ENTITY_SOLAR_ACCUMULATOR.get(), pos, state);
    }

    public SolarEnergyAccumulatorBlockEntity(BlockPos pos, BlockState state,
                                             SolarEnergyAccumulatorLevel level) {
        super(SolarBlockRegistration.BLOCK_ENTITY_SOLAR_ACCUMULATOR.get(), pos, state);
        this.maxEnergy = level.getMaxEnergy();
        this.energyPerTick = level.getEnergyPerTick();
    }

    private void ensureInitialized() {
        if (level != null) {
            BlockState currentState = level.getBlockState(worldPosition);
            if (currentState.getBlock() instanceof SolarEnergyAccumulatorBlock block) {
                SolarEnergyAccumulatorLevel lvl = block.getAccumulatorLevel();
                this.maxEnergy = lvl.getMaxEnergy();
                this.energyPerTick = lvl.getEnergyPerTick();
                return;
            }
        }
        this.maxEnergy = SolarEnergyAccumulatorLevel.I.getMaxEnergy();
        this.energyPerTick = SolarEnergyAccumulatorLevel.I.getEnergyPerTick();
    }

    /**
     * 服务端 tick 逻辑
     */
    public void tick() {
        if (!(level instanceof ServerLevel)) return;
        if (maxEnergy <= 0) ensureInitialized();
        // 融冰检查：每 MELT_CHECK_INTERVAL tick 检查一次，与产能独立
        if (level.getGameTime() % MELT_CHECK_INTERVAL == 0L && energy > 0 && maxEnergy > 0) meltNearbyIce();
        // 能量已满或未正确初始化：跳过产能
        if (maxEnergy <= 0 || energy >= maxEnergy) return;
        // 环境条件：天空光照 + 无遮挡 + 非雨雪
        if (15 - level.getSkyDarken() < SKY_BRIGHTNESS_THRESHOLD) return;
        if (!level.canSeeSky(worldPosition.above())) return;
        if (level.isRaining() || level.isThundering()) return;
        // 累积能量 + 粒子效果
        long gained = Math.min(energyPerTick, maxEnergy - energy);
        if (gained > 0) {
            energy += gained;
            if (level.getGameTime() % PARTICLE_INTERVAL == 0L) spawnAccumulatorParticles();
            setChanged();
        }
    }

    /**
     * 生成聚能器吸收阳光时的粒子效果：在方块上方从中心向四周散开的末地烛粒子。
     */
    private void spawnAccumulatorParticles() {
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

    /**
     * 扫描附近区域并融化冰块。
     */
    private void meltNearbyIce() {
        if (level == null) return;
        int radius = 1 + (int) ((energy / (double) maxEnergy) * MAX_MELT_RADIUS);
        if (radius < 1) radius = 1;

        BlockPos min = worldPosition.offset(-radius, -radius, -radius);
        BlockPos max = worldPosition.offset(radius, radius, radius);

        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            BlockState state = level.getBlockState(pos);
            if (state.is(Blocks.ICE)) {
                level.setBlock(pos, Blocks.WATER.defaultBlockState(), 3);
            } else if (state.is(Blocks.FROSTED_ICE)) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            }
        }
    }

    /** 判断聚能器是否已充满能量（给外部机器/UI 查询用） */
    public boolean isFull() {
        return energy >= maxEnergy;
    }

    /**
     * 将聚能器的自定义数据写入磁盘（NBT / ValueOutput 形式）。
     */
    @Override
    protected void saveAdditional(@NonNull ValueOutput output) {
        super.saveAdditional(output);
        CompoundTag tag = new CompoundTag();
        tag.putLong(TAG_ENERGY, energy);
        output.store("SolarEnergyAccumulatorData", CompoundTag.CODEC, tag);
    }

    /**
     * 从磁盘读取聚能器的自定义数据。
     */
    @Override
    protected void loadAdditional(@NonNull ValueInput input) {
        super.loadAdditional(input);
        CompoundTag tag = input.read("SolarEnergyAccumulatorData", CompoundTag.CODEC).orElse(new CompoundTag());
        if (tag.contains(TAG_ENERGY)) {
            this.energy = tag.getLongOr(TAG_ENERGY, 0L);
        }
        if (maxEnergy <= 0 && level != null) {
            ensureInitialized();
        }
    }
}
