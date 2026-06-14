package com.solar_grimoire.common.block.accumulator;

import com.solar_grimoire.common.block.SolarBlockRegistration;
import com.solar_grimoire.common.block.base.BaseBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import lombok.Getter;
import org.jetbrains.annotations.NotNull;

/**
 * 太阳能量聚能器方块实体。
 * ----------------------------------------------------------------------------
 * 保存聚能器的当前能量值，并在服务端每秒检查环境条件后累积能量。
 * 能量上限与每秒增量由 {@link SolarEnergyAccumulatorLevel} 派生，
 * 不单独存盘，以便你在开发期调整等级参数后已放置的方块仍能享受到新数值。
 * <p>
 * <b>产能生效条件（全部满足才会积累能量）：</b>
 * <ol>
 * <li>运行在服务端（由 getTicker 保证，客户端不调度 tick）</li>
 * <li>方块位置天空光照足够强</li>
 * <li>方块上方没有遮挡</li>
 * <li>当前没有下雨或打雷</li>
 * <li>能量未达到上限</li>
 * </ol>
 * ----------------------------------------------------------------------------
 */
public class SolarEnergyAccumulatorBlockEntity extends BaseBlockEntity {

    // ── NBT 键名 ────────────────────────────────────────────────────────────

    /** NBT 键名：当前能量值（唯一需要持久化到磁盘的字段） */
    private static final String TAG_ENERGY = "Energy";

    // ── 常量 ────────────────────────────────────────────────────────────────

    /** 天空光照阈值（0-15，达到该值才能产能） */
    private static final int SKY_BRIGHTNESS_THRESHOLD = 12;

    // ── 实例字段 ────────────────────────────────────────────────────────────

    /** 当前能量值：在 tick 中累积 */
    @Getter
    private int energy;

    /** 能量上限：由等级派生，不存盘 */
    @Getter
    private int maxEnergy;

    /** 每 tick 能量获取量：由等级派生，不存盘 */
    @Getter
    private int energyPerTick;

    // ── 构造器 ─────────────────────────────────────────────────────────────

    /**
     * 兼容 BlockEntityType.Builder 的通用构造器。
     * 运行时会根据位置的方块状态，查询该位置方块的等级。
     *
     * @param pos   方块位置
     * @param state 方块状态
     */
    public SolarEnergyAccumulatorBlockEntity(BlockPos pos, BlockState state) {
        super(SolarBlockRegistration.BLOCK_ENTITY_SOLAR_ACCUMULATOR.get(), pos, state);
        initializeFromBlock(state);
    }

    /**
     * 由方块直接创建 BlockEntity，携带明确的等级参数。
     * 优先使用这个构造器——能避免运行时对方块的依赖查询。
     */
    public SolarEnergyAccumulatorBlockEntity(BlockPos pos, BlockState state,
                                             SolarEnergyAccumulatorLevel level) {
        super(SolarBlockRegistration.BLOCK_ENTITY_SOLAR_ACCUMULATOR.get(), pos, state);
        this.maxEnergy = level.getMaxEnergy();
        this.energyPerTick = level.getEnergyPerTick();
    }

    /**
     * 从方块状态推断等级参数（用于通用 Builder 工厂的 fallback）。
     * 当 BlockEntity 从 NBT 加载恢复时也会通过此路径——因为 NBT 中
     * 不保存 maxEnergy / energyPerTick，所以每次加载都需要重新
     * 根据方块等级派生。
     */
    private void initializeFromBlock(BlockState state) {
        if (state.getBlock() instanceof SolarEnergyAccumulatorBlock block) {
            SolarEnergyAccumulatorLevel level = block.getAccumulatorLevel();
            this.maxEnergy = level.getMaxEnergy();
            this.energyPerTick = level.getEnergyPerTick();
        } else {
            // 回退：理论上不应发生，但若方块类型不匹配则使用最低等级参数
            this.maxEnergy = SolarEnergyAccumulatorLevel.I.getMaxEnergy();
            this.energyPerTick = SolarEnergyAccumulatorLevel.I.getEnergyPerTick();
        }
    }

    // ── 核心逻辑 ────────────────────────────────────────────────────────────

    /**
     * 每秒执行一次的服务端逻辑：检测条件并累积能量。
     * <p>
     * 由 {@link SolarEnergyAccumulatorBlock#getTicker} 保证只在服务端被调度，
     * 且只在正确类型的 BlockEntity 上执行。
     * <p>
     * 执行顺序：
     * <ol>
     * <li>游戏时间对 20 取余不为 0 → 跳过（降频到每秒一次）</li>
     * <li>天空光照不足 → 不产能</li>
     * <li>上方有遮挡 → 不产能</li>
     * <li>下雨或打雷 → 不产能</li>
     * <li>能量已达到上限 → 不产能（避免无意义的 setChanged 调用）</li>
     * <li>否则：累加 energyPerTick，夹在上限以内，并调用 setChanged()
     * 标记数据已更改（触发磁盘持久化与可选的客户端同步）</li>
     * </ol>
     */
    public void tick() {
        if (level == null) return;
        // 通过游戏时间对 20 取余实现每秒一次
        if (level.getGameTime() % 20L != 0L) return;
        if (level.getMaxLocalRawBrightness(worldPosition) < SKY_BRIGHTNESS_THRESHOLD) return;

        if (!level.canSeeSky(worldPosition)) return;

        if (level.isRaining() || level.isThundering()) return;

        if (energy >= maxEnergy) return;

        int newEnergy = Math.min(energy + energyPerTick * 20, maxEnergy);
        if (newEnergy != energy) {
            energy = newEnergy;
            // 标记方块数据变化——服务端将在合适时机写回 NBT 并向客户端同步
            setChanged();
        }
    }

    // ── 对外只读接口 ────────────────────────────────────────────────────────────

    /** 判断聚能器是否已充满能量（给外部机器/UI 查询用） */
    public boolean isFull() {
        return energy >= maxEnergy;
    }

    // ── NBT 持久化 ───────────────────────────────────────────────────────────

    /**
     * 将聚能器的自定义数据写入磁盘（NBT / ValueOutput 形式）。
     * 只保存 {@code energy}，其他参数由等级派生——这样你在开发期修改等级数值
     * 后，已存在于世界中的方块会自然使用新数值，不会被旧存档锁死。
     */
    @Override
    protected void saveAdditional(@NotNull ValueOutput output) {
        super.saveAdditional(output);
        CompoundTag tag = new CompoundTag();
        tag.putInt(TAG_ENERGY, energy);
        output.store("SolarEnergyAccumulatorData", CompoundTag.CODEC, tag);
    }

    /**
     * 从磁盘读取聚能器的自定义数据。
     * 只读取 {@code energy}，maxEnergy / energyPerTick 由构造器或
     * {@link #initializeFromBlock(BlockState)} 中的等级查询得到。
     */
    @Override
    protected void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        CompoundTag tag = input.read("SolarEnergyAccumulatorData", CompoundTag.CODEC).orElse(new CompoundTag());
        if (tag.contains(TAG_ENERGY)) {
            this.energy = tag.getIntOr(TAG_ENERGY, 0);
        }
    }
}
