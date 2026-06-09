package com.tutorial.common;

import com.tutorial.data.lang.TutorialLangHandler;

import net.neoforged.bus.api.IEventBus;

/**
 * 通用初始化类
 */
public class CommonInit {

    private static IEventBus modBus;

    public static void init(IEventBus modBus) {
        CommonInit.modBus = modBus;
        TutorialLangHandler.init();
        TutorialRegistration.init();

        simpleItemTags.init();
        simpleBlockTags.init();

        simpleItemRegistration.init();
        simpleBlockRegistration.init();

        simpleRecipeRegistration.init();
    }
}
