package com.solar_grimoire.common.block.solar;

import com.solar_grimoire.common.block.SolarBlockRegistration;
import com.solar_grimoire.common.block.base.DirectionBlockEntity;

import com.solar_grimoire.common.block.enums.SolarBatteryLevel;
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
 * 太阳能量电池方块实体
 */
public class SolarBatteryBlockEntity extends DirectionBlockEntity {

    /** NBT 键名：当前能量值（唯一需要持久化到磁盘的字段） */
    private static final String TAG_ENERGY = "Energy";
    /** 天空光照阈值（0-15，达到该值才显示充能粒子效果） */
    private static final int SKY_BRIGHTNESS_THRESHOLD = 10;
    /** 粒子生成间隔（每 N 个 tick 生成一次，避免每 tick 生成导致卡顿） */
    private static final long PARTICLE_INTERVAL = 20L;
    /** 融冰检查间隔（每 N 个游戏 tick 检查一次，降低性能开销） */
    private static final long MELT_CHECK_INTERVAL = 80L;
    /** 融冰半径上限（能量充满时，以方块为中心的检查半径，单位方块） */
    private static final int MAX_MELT_RADIUS = 6;

    /** 当前能量值：在 tick 中累积，使用 long 确保大数值不溢出 */
    @Getter
    private long energy;
    /** 能量上限：由等级派生，不存盘，类型与 energy 统一为 long */
    @Getter
    private long maxEnergy = -1L;
    /** 每 tick 能量获取量：由等级派生，不存盘 */
    @Getter
    private long energyPerTick;

    public SolarBatteryBlockEntity(BlockPos pos, BlockState state) {
        super(SolarBlockRegistration.BLOCK_ENTITY_SOLAR_BATTERY.get(), pos, state);
    }

    public SolarBatteryBlockEntity(BlockPos pos, BlockState state, SolarBatteryLevel level) {
        super(SolarBlockRegistration.BLOCK_ENTITY_SOLAR_BATTERY.get(), pos, state);
        this.maxEnergy = level.getMaxEnergy();
        this.energyPerTick = level.getEnergyPerTick();
    }

    /**
     * 统一初始化方法：从当前位置的真实方块状态派生等级参数。
     */
    private void ensureInitialized() {
        if (level != null) {
            BlockState currentState = level.getBlockState(worldPosition);
            if (currentState.getBlock() instanceof SolarBatteryBlock block) {
                SolarBatteryLevel lvl = block.getBatteryLevel();
                this.maxEnergy = lvl.getMaxEnergy();
                this.energyPerTick = lvl.getEnergyPerTick();
                return;
            }
        }
        // 兜底：最低等级参数
        this.maxEnergy = SolarBatteryLevel.I.getMaxEnergy();
        this.energyPerTick = SolarBatteryLevel.I.getEnergyPerTick();
    }

    /**
     * 服务端 tick 逻辑
     */
    public void tick() {
        if (!(level instanceof ServerLevel)) return;
        if (maxEnergy <= 0) ensureInitialized();
        if (level.getGameTime() % MELT_CHECK_INTERVAL == 0L && energy > 0 && maxEnergy > 0) meltNearbyIce();
        // 能量已满或未正确初始化：跳过累积
        if (maxEnergy <= 0 || energy >= maxEnergy) return;
        // 环境条件：天空光照 + 无遮挡 + 非雨雪
        if (15 - level.getSkyDarken() < SKY_BRIGHTNESS_THRESHOLD) return;
        if (!level.canSeeSky(worldPosition.above())) return;
        if (level.isRaining() || level.isThundering()) return;
        // 累积能量 + 粒子效果（电池不依赖环境条件，无条件恢复）
        long gained = Math.min(energyPerTick, maxEnergy - energy);
        if (gained > 0) {
            energy += gained;
            if (level.getGameTime() % PARTICLE_INTERVAL == 0L) spawnBatteryParticles();
            setChanged();
        }
    }

    /**
     * 生成电池充能时的粒子效果：在方块上方升起的火焰状粒子
     */
    private void spawnBatteryParticles() {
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

    /**
     * 扫描附近区域并融化冰块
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

    public boolean isFull() {
        return energy >= maxEnergy;
    }

    /**
     * 将电池的自定义数据写入磁盘（NBT / ValueOutput 形式）
     */
    @Override
    protected void saveAdditional(@NonNull ValueOutput output) {
        super.saveAdditional(output);
        CompoundTag tag = new CompoundTag();
        tag.putLong(TAG_ENERGY, energy);
        output.store("SolarBatteryData", CompoundTag.CODEC, tag);
    }

    /**
     * 从磁盘读取电池的自定义数据，并在必要时重新初始化等级参数
     */
    @Override
    protected void loadAdditional(@NonNull ValueInput input) {
        super.loadAdditional(input);
        CompoundTag tag = input.read("SolarBatteryData", CompoundTag.CODEC).orElse(new CompoundTag());
        if (tag.contains(TAG_ENERGY)) {
            this.energy = tag.getLongOr(TAG_ENERGY, 0L);
        }
        if (maxEnergy <= 0 && level != null) {
            ensureInitialized();
        }
    }
}
