package com.solar_grimoire.common.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;

import com.gto.registrylib.util.entry.BlockEntry;

import static com.solar_grimoire.SolarGrimoire.REGISTRY;
import static com.solar_grimoire.common.block.SolarBlockTags.BLOCK_COIN_ORE;
import static com.solar_grimoire.common.item.SolarItemRegistration.COPPER_COIN;
import static com.solar_grimoire.common.item.SolarItemTags.ITEM_COIN_ORE;
import static com.solar_grimoire.common.item.TabRegistration.TAB_SOLAR_GRIMOIRE;

public class SolarBlockRegistration {

    public static void init() {}

    public static final BlockEntry<Block> COPPER_COIN_ORE_BLOCK = REGISTRY
            .block("copper_coin_ore")
            .langCn("铜币矿石")
            .initialProperties(() -> Blocks.STONE)
            .properties(p -> p.lightLevel((_) -> 15).sound(SoundType.WOOD))
            .loot((t, b) -> t.add(b, t.createOreDrop(b, COPPER_COIN.asItem())))
            .loot((t, b) -> t.dropOther(b, COPPER_COIN.asItem()))
            .addTag(BLOCK_COIN_ORE)
            .defaultItemTab(TAB_SOLAR_GRIMOIRE.getKey())
            .item(i -> i.addTag(ITEM_COIN_ORE))
            .register();
}
