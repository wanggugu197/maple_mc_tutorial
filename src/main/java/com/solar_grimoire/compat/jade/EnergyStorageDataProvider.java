package com.solar_grimoire.compat.jade;

import com.solar_grimoire.common.block.base.IEnergyStorage;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;

import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.StreamServerDataProvider;

/**
 * 服务端能量数据提供器。
 * <p>
 * 以 250ms 固定间隔将 {@link IEnergyStorage#getEnergy()} 和
 * {@link IEnergyStorage#getMaxEnergy()} 推送到客户端。
 * <p>
 * 参考 Jade 内置的 {@code EnergyStorageProvider}，其同样是
 * {@link StreamServerDataProvider}，通过服务端推送保障显示即时更新。
 */
public class EnergyStorageDataProvider
                                       implements StreamServerDataProvider<BlockAccessor, EnergyStorageDataProvider.EnergyData> {

    public static final EnergyStorageDataProvider INSTANCE = new EnergyStorageDataProvider();

    /** 能量数据传输对象 */
    public record EnergyData(long energy, long maxEnergy) {}

    @Override
    public @Nullable EnergyData streamData(BlockAccessor accessor) {
        if (accessor.getBlockEntity() instanceof IEnergyStorage storage) {
            long maxEnergy = storage.getMaxEnergy();
            if (maxEnergy <= 0) {
                return null;
            }
            return new EnergyData(storage.getEnergy(), maxEnergy);
        }
        return null;
    }

    @Override
    public @NonNull StreamCodec<RegistryFriendlyByteBuf, EnergyData> streamCodec() {
        return StreamCodec.composite(
                ByteBufCodecs.VAR_LONG, EnergyData::energy,
                ByteBufCodecs.VAR_LONG, EnergyData::maxEnergy,
                EnergyData::new);
    }

    @Override
    public @NonNull Identifier getUid() {
        return Identifier.fromNamespaceAndPath("solar_grimoire", "energy_storage");
    }
}
