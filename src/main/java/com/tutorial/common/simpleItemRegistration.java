package com.tutorial.common;

import com.gto.registrylib.util.entry.ItemEntry;
import net.minecraft.world.item.Item;

import static com.tutorial.MapleMCTutorial.REGISTRY;
import static com.tutorial.common.simpleTabRegistration.TAB_SIMPLE;

public class simpleItemRegistration {

    public static void init() {}

    public static final ItemEntry<Item> COPPER_COIN = REGISTRY
            .item("copper_coin")
            .langCn("铜币")
            .lang("1 dollar")
            .addTab(TAB_SIMPLE.getKey())
            .register();
}
