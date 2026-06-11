package com.solar_grimoire.common.item;

import net.minecraft.world.item.CreativeModeTab;

import com.gto.registrylib.util.entry.RegistryEntry;

import java.util.Map;

import static com.solar_grimoire.SolarGrimoire.REGISTRY;
import static com.solar_grimoire.common.item.SolarItemRegistration.COPPER_COIN;

public class TabRegistration {

    // 创造模式标签注册
    public static final RegistryEntry<CreativeModeTab, CreativeModeTab> TAB_SOLAR_GRIMOIRE = REGISTRY
            .creativeTab("solar_grimoire_tab", "Solar Grimoire", Map.of("zh_cn", "炎阳秘典"),
                    builder -> builder.icon(COPPER_COIN::asStack));
}
