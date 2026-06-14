package com.solar_grimoire.common;

import com.solar_grimoire.common.block.SolarBlockRegistration;
import com.solar_grimoire.common.block.SolarBlockTags;
import com.solar_grimoire.common.data.simpleRecipeRegistration;
import com.solar_grimoire.common.item.SolarItemRegistration;
import com.solar_grimoire.common.item.SolarItemTags;
import com.solar_grimoire.common.item.component.SolarEnergyDataComponent;
import com.solar_grimoire.data.lang.LangHandler;

import net.neoforged.bus.api.IEventBus;

/**
 * 通用初始化类
 */
public class CommonInit {

    private static IEventBus modBus;

    public static void init(IEventBus modBus) {
        CommonInit.modBus = modBus;
        LangHandler.init();

        SolarEnergyDataComponent.init();

        SolarItemTags.init();
        SolarBlockTags.init();

        SolarItemRegistration.init();
        SolarBlockRegistration.init();

        simpleRecipeRegistration.init();
    }
}
