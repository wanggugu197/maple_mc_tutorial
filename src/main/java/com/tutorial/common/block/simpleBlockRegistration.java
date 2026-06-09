package com.tutorial.common.block;

import com.tutorial.common.entity.CrystalGuardian;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;

import com.gto.registrylib.util.entry.BlockEntry;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

import static com.tutorial.MapleMCTutorial.REGISTRY;
import static com.tutorial.common.block.simpleBlockTags.BLOCK_COIN_ORE;
import static com.tutorial.common.item.simpleItemRegistration.COPPER_COIN;
import static com.tutorial.common.item.simpleItemTags.ITEM_COIN_ORE;
import static com.tutorial.common.item.simpleTabRegistration.TAB_SIMPLE;

public class simpleBlockRegistration {

    public static void init() {}

    public static final BlockEntry<Block> COPPER_COIN_ORE_BLOCK = REGISTRY
            .block("copper_coin_ore")
            .langCn("铜币矿石")
            .initialProperties(() -> Blocks.STONE)
            .properties(p -> p.lightLevel((_) -> 15).sound(SoundType.WOOD))
            .loot((t, b) -> t.add(b, t.createOreDrop(b, COPPER_COIN.asItem())))
            .loot((t,b)-> t.dropOther(b,COPPER_COIN.asItem()))
            .addTag(BLOCK_COIN_ORE)
            .defaultItemTab(TAB_SIMPLE.getKey())
            .item(i -> i.addTag(ITEM_COIN_ORE))
            .register();
}
