package com.tutorial.common.item;

import net.minecraft.world.item.CreativeModeTab;

import com.gto.registrylib.util.entry.RegistryEntry;

import java.util.Map;

import static com.tutorial.MapleMCTutorial.REGISTRY;
import static com.tutorial.common.item.simpleItemRegistration.COPPER_COIN;

public class simpleTabRegistration {

    // 创造模式标签注册
    public static final RegistryEntry<CreativeModeTab, CreativeModeTab> TAB_SIMPLE = REGISTRY
            .creativeTab("simple_tab", "Simple", Map.of("zh_cn", "简易"),
                    builder -> builder.icon(COPPER_COIN::asStack));
}
