package com.tutorial.common;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;

import com.gto.registrylib.util.entry.BlockEntry;

import static com.tutorial.MapleMCTutorial.REGISTRY;
import static com.tutorial.common.simpleBlockTags.BLOCK_COIN_ORE;
import static com.tutorial.common.simpleItemRegistration.COPPER_COIN;
import static com.tutorial.common.simpleItemTags.ITEM_COIN_ORE;
import static com.tutorial.common.simpleTabRegistration.TAB_SIMPLE;

public class simpleBlockRegistration {

    public static void init() {}

    public static final BlockEntry<Block> COPPER_COIN_ORE_BLOCK = REGISTRY
            .block("copper_coin_ore")
            .langCn("铜币矿石")
            .initialProperties(() -> Blocks.STONE)
            .properties(p -> p.lightLevel((_) -> 15).sound(SoundType.WOOD))
            .loot((t, b) -> t.add(b, t.createOreDrop(b, COPPER_COIN.asItem())))
            .addTag(BLOCK_COIN_ORE)
            .defaultItemTab(TAB_SIMPLE.getKey())
            .item(i -> i.addTag(ITEM_COIN_ORE))
            .register();
}
