package com.solar_grimoire.common.block.base;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import lombok.Getter;
import org.jspecify.annotations.NonNull;

/**
 * 太阳能方块实体抽象基类。
 * <p>
 * 提取了 {@code SolarBatteryBlockEntity} 和 {@code SolarEnergyAccumulatorBlockEntity}
 * 的公共逻辑：能量存储、自动充能、融冰、序列化。
 * <p>
 * 子类只需实现少量抽象方法即可获得完整的太阳能方块实体行为。
 *
 * @see IEnergyStorage
 * @see IAutoChargeable
 * @see ISolarLevel
 */
public abstract class AbstractSolarBlockEntity extends DirectionBlockEntity
                                               implements IEnergyStorage, IAutoChargeable {

    // ── 公共常量 ────────────────────────────────────────────────

    /** NBT 键名：当前能量值 */
    protected static final String TAG_ENERGY = "Energy";
    /** 天空光照阈值（0-15，达到该值才允许充能） */
    protected static final int SKY_BRIGHTNESS_THRESHOLD = 10;
    /** 粒子生成间隔（每 N 个 tick 生成一次，避免每 tick 生成导致卡顿） */
    protected static final long PARTICLE_INTERVAL = 20L;
    /** 融冰检查间隔（每 N 个游戏 tick 检查一次，降低性能开销） */
    protected static final long MELT_CHECK_INTERVAL = 80L;

    // ── 能量字段 ────────────────────────────────────────────────

    /** 当前能量值：在 tick 中累积，使用 long 确保大数值不溢出 */
    @Getter
    protected long energy;
    /** 能量上限：由等级派生，不存盘 */
    @Getter
    protected long maxEnergy = -1L;
    /** 每 tick 能量获取量：由等级派生，不存盘 */
    @Getter
    protected long energyPerTick;

    // ── 构造器 ──────────────────────────────────────────────────

    /**
     * 带等级参数的构造器（由 Block.newBlockEntity() 调用）。
     *
     * @param type  BlockEntity 类型
     * @param pos   方块位置
     * @param state 方块状态
     * @param level 太阳能等级，可为 null（此时参数由 {@link #ensureInitialized()} 延迟获取）
     */
    protected AbstractSolarBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state,
                                       ISolarLevel level) {
        super(type, pos, state);
        if (level != null) {
            this.maxEnergy = level.getMaxEnergy();
            this.energyPerTick = level.getEnergyPerTick();
        }
    }

    /**
     * 无等级参数的构造器（由 BlockEntityType 注册 + NBT 反序列化时使用）。
     * 等级参数由 {@link #ensureInitialized()} 在首次 tick 或 load 时延迟获取。
     */
    protected AbstractSolarBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    // ── 抽象方法（子类实现）────────────────────────────────────

    /** 从方块状态中提取 {@link ISolarLevel}，若方块类型不匹配则返回 null */
    protected abstract ISolarLevel extractLevelFromBlock(BlockState state);

    /** 兜底等级：当无法从方块状态获取等级时使用 */
    protected abstract ISolarLevel getFallbackLevel();

    /** 融冰最大半径（能量充满时） */
    protected abstract int getMaxMeltRadius();

    /** NBT 数据存储键名，用于区分不同类型方块实体的持久化数据 */
    protected abstract String getNbtDataKey();

    /** 生成充能时的粒子效果（子类可自定义粒子类型和样式） */
    protected abstract void spawnChargeParticles();

    // ── IEnergyStorage 实现 ─────────────────────────────────────

    @Override
    public boolean isFull() {
        return energy >= maxEnergy;
    }

    // ── IAutoChargeable 实现 ────────────────────────────────────

    @Override
    public void tickCharge() {
        if (!(level instanceof ServerLevel)) return;
        if (maxEnergy <= 0) ensureInitialized();
        if (level.getGameTime() % MELT_CHECK_INTERVAL == 0L && energy > 0 && maxEnergy > 0) {
            meltNearbyIce();
        }
        if (!canCharge()) return;
        long gained = Math.min(energyPerTick, maxEnergy - energy);
        if (gained > 0) {
            energy += gained;
            if (level.getGameTime() % PARTICLE_INTERVAL == 0L) {
                spawnChargeParticles();
            }
            setChanged();
        }
    }

    @Override
    public boolean canCharge() {
        if (!(level instanceof ServerLevel)) return false;
        if (maxEnergy <= 0 || energy >= maxEnergy) return false;
        if (15 - level.getSkyDarken() < SKY_BRIGHTNESS_THRESHOLD) return false;
        if (!level.canSeeSky(worldPosition.above())) return false;
        if (level.isRaining() || level.isThundering()) return false;
        return true;
    }

    // ── 内部方法 ────────────────────────────────────────────────

    /**
     * 统一初始化：从当前位置的方块状态派生等级参数。
     * 若世界未加载或方块类型不匹配，则使用兜底等级。
     */
    protected void ensureInitialized() {
        if (level != null) {
            BlockState currentState = level.getBlockState(worldPosition);
            ISolarLevel lvl = extractLevelFromBlock(currentState);
            if (lvl != null) {
                this.maxEnergy = lvl.getMaxEnergy();
                this.energyPerTick = lvl.getEnergyPerTick();
                return;
            }
        }
        ISolarLevel fallback = getFallbackLevel();
        this.maxEnergy = fallback.getMaxEnergy();
        this.energyPerTick = fallback.getEnergyPerTick();
    }

    /**
     * 扫描附近区域并融化冰块。
     * 融冰半径随能量比例线性增长，能量越满半径越大。
     */
    protected void meltNearbyIce() {
        if (level == null) return;
        int radius = 1 + (int) ((energy / (double) maxEnergy) * getMaxMeltRadius());
        if (radius < 1) return;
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

    // ── 序列化 ──────────────────────────────────────────────────

    @Override
    protected void saveAdditional(@NonNull ValueOutput output) {
        super.saveAdditional(output);
        CompoundTag tag = new CompoundTag();
        tag.putLong(TAG_ENERGY, energy);
        output.store(getNbtDataKey(), CompoundTag.CODEC, tag);
    }

    @Override
    protected void loadAdditional(@NonNull ValueInput input) {
        super.loadAdditional(input);
        CompoundTag tag = input.read(getNbtDataKey(), CompoundTag.CODEC).orElse(new CompoundTag());
        if (tag.contains(TAG_ENERGY)) {
            this.energy = tag.getLongOr(TAG_ENERGY, 0L);
        }
        if (maxEnergy <= 0 && level != null) {
            ensureInitialized();
        }
    }
}
