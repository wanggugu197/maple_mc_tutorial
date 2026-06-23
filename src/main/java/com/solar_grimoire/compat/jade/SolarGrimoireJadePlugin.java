package com.solar_grimoire.compat.jade;

import com.solar_grimoire.common.block.base.AbstractSolarBlockEntity;

import net.minecraft.world.level.block.Block;

import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

@WailaPlugin
public class SolarGrimoireJadePlugin implements IWailaPlugin {

    @Override
    public void register(IWailaCommonRegistration registration) {
        // 注册 StreamServerDataProvider：以 250ms 间隔推送能量数据到客户端
        // 参考 Jade 内置 EnergyStorageProvider 同样使用此方式保障即时更新
        registration.registerBlockDataProvider(
                EnergyStorageDataProvider.INSTANCE,
                AbstractSolarBlockEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(
                EnergyStorageComponentProvider.INSTANCE,
                Block.class);
    }
}
