package com.tutorial.common;

import com.tutorial.common.block.simpleBlockRegistration;
import com.tutorial.common.block.simpleBlockTags;
import com.tutorial.common.data.simpleRecipeRegistration;
import com.tutorial.common.item.simpleItemRegistration;
import com.tutorial.common.item.simpleItemTags;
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
