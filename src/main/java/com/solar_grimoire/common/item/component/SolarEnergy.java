package com.solar_grimoire.common.item.component;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * 太阳能量数据记录
 *
 * @param current 当前能量值
 * @param max     能量存储上限
 */
public record SolarEnergy(long current, long max) {

    /** 空能量：无存储上限、无当前能量 */
    public static final SolarEnergy EMPTY = new SolarEnergy(0, 0);

    public static final Codec<SolarEnergy> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.LONG.fieldOf("current").forGetter(SolarEnergy::current),
            Codec.LONG.fieldOf("max").forGetter(SolarEnergy::max)).apply(instance, SolarEnergy::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, SolarEnergy> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, SolarEnergy::current,
            ByteBufCodecs.VAR_LONG, SolarEnergy::max,
            SolarEnergy::new);

    /**
     * 创建一个指定上限、当前能量为 0 的新能量记录
     * 用于物品默认 DataComponent 初始化
     */
    public static SolarEnergy ofMax(long max) {
        return new SolarEnergy(0, max);
    }

    /** 返回一个新的记录，仅更新 current 值 */
    public SolarEnergy withCurrent(long newCurrent) {
        return new SolarEnergy(Math.clamp(newCurrent, 0, max), max);
    }

    /** 返回一个新的记录，仅更新 max 值 */
    public SolarEnergy withMax(long newMax) {
        return new SolarEnergy(Math.min(current, newMax), newMax);
    }

    /** 当前能量是否已满（等于上限） */
    public boolean isFull() {
        return max > 0 && current >= max;
    }

    /** 存储是否已初始化（max 大于 0） */
    public boolean isInitialized() {
        return max > 0;
    }
}
