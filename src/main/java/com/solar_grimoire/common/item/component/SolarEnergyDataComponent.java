package com.solar_grimoire.common.item.component;

import com.gto.registrylib.util.entry.DataComponentTypeEntry;

import static com.solar_grimoire.SolarGrimoire.REGISTRY;

/**
 * 太阳能量 DataComponent 注册
 */
public class SolarEnergyDataComponent {

    public static void init() {}

    public static final DataComponentTypeEntry<SolarEnergy> SOLAR_ENERGY = REGISTRY.dataComponentTypeEntry(
            "solar_energy",
            builder -> builder.persistent(SolarEnergy.CODEC)
                    .networkSynchronized(SolarEnergy.STREAM_CODEC));
}
