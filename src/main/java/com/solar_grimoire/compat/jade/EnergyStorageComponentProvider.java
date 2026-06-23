package com.solar_grimoire.compat.jade;

import com.solar_grimoire.common.block.base.IEnergyStorage;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;

import org.jspecify.annotations.NonNull;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.ui.Element;
import snownee.jade.api.ui.JadeUI;

/**
 * 为继承 {@link IEnergyStorage} 接口的方块实体提供 Jade 能量条显示。
 * <p>
 * 优先从服务端同步数据（StreamServerDataProvider，250ms 间隔）读取，
 * 确保数值实时更新；服务端数据不可用时回退到直接读取客户端 BlockEntity。
 */
public class EnergyStorageComponentProvider implements IBlockComponentProvider {

    public static final EnergyStorageComponentProvider INSTANCE = new EnergyStorageComponentProvider();

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        // 1. 优先从服务端同步数据读取（即时更新）
        var opt = EnergyStorageDataProvider.INSTANCE.decodeFromData(accessor);

        long energy;
        long maxEnergy;

        if (opt.isPresent()) {
            energy = opt.get().energy();
            maxEnergy = opt.get().maxEnergy();
        } else {
            // 2. 回退：直接从客户端 BlockEntity 读取（单机 / 数据未就绪）
            BlockEntity be = accessor.getBlockEntity();
            if (!(be instanceof IEnergyStorage storage)) {
                return;
            }
            energy = storage.getEnergy();
            maxEnergy = storage.getMaxEnergy();
            if (maxEnergy <= 0) {
                return;
            }
        }

        // 行1：红石图标 + "能量: X,XXX / Y,YYY"
        Element icon = JadeUI.smallItem(new ItemStack(Items.REDSTONE));
        tooltip.add(icon);
        String energyStr = String.format("%,d", energy);
        String maxEnergyStr = String.format("%,d", maxEnergy);
        tooltip.append(Component.translatable("solar_grimoire.jade.energy", energyStr, maxEnergyStr));
    }

    @Override
    public @NonNull Identifier getUid() {
        return Identifier.fromNamespaceAndPath("solar_grimoire", "energy_storage");
    }

    @Override
    public int getDefaultPriority() {
        return 4200;
    }
}
