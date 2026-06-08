package com.tutorial.common;

import com.gto.registrylib.composite.ComponentItem;
import com.gto.registrylib.tooltip.SubNode;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import com.gto.registrylib.util.entry.BlockEntry;
import com.gto.registrylib.util.entry.ItemEntry;

import static com.tutorial.MapleMCTutorial.REGISTRY;
import static com.tutorial.common.TutorialTab.TAB_EXAMPEL;

/**
 * 方块和实体注册类
 */
public class TutorialRegistration {

    public static void init() {}

    public static final ItemEntry<Item> NXAMPLE_ITEM = REGISTRY
            .item("example_item")
            .langCn("示例物品")
            .addTab(TAB_EXAMPEL.getKey())
            .register();

    public static final BlockEntry<Block> NXAMPLE_BLOCK = REGISTRY
            .block("example_block")
            .langCn("示例块")
            .item(builder -> builder.addTab(TAB_EXAMPEL.getKey()))
            .register();
}
