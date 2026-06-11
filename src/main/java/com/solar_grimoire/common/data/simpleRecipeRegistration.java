package com.solar_grimoire.common.data;

import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.world.item.Items;

import com.gto.registrylib.util.DataIngredient;

import static com.solar_grimoire.SolarGrimoire.REGISTRY;
import static com.solar_grimoire.common.block.SolarBlockRegistration.COPPER_COIN_ORE_BLOCK;
import static com.solar_grimoire.common.item.SolarItemRegistration.COPPER_COIN;

public class simpleRecipeRegistration {

    public static void init() {
        REGISTRY.addRecipeData(prov -> {
            // 有序配方
            prov.shaped(RecipeCategory.MISC, COPPER_COIN_ORE_BLOCK.get())
                    .pattern("ICI")
                    .pattern("CCC")
                    .define('C', COPPER_COIN.get())
                    .define('I', Items.IRON_INGOT)
                    .unlockedBy("has_copper_coin", prov.has(COPPER_COIN))
                    .save(prov, "solar_grimoire:copper_coin_ore_from_copper_coin_and_iron");
            prov.shaped(RecipeCategory.MISC, Items.DIAMOND)
                    .pattern("CCC")
                    .pattern("CGC")
                    .pattern("CCC")
                    .define('C', COPPER_COIN.get())
                    .define('G', Items.GOLD_INGOT)
                    .unlockedBy("has_copper_coin", prov.has(COPPER_COIN))
                    .save(prov, "solar_grimoire:diamond_from_copper_coin_and_gold");
            // 普通无序合成
            prov.shapeless(RecipeCategory.MISC, Items.EMERALD, 2)
                    .requires(COPPER_COIN.get())
                    .requires(Items.GOLD_INGOT)
                    .unlockedBy("has_copper_coin", prov.has(COPPER_COIN))
                    .save(prov, "solar_grimoire:emerald_from_copper_coin_and_gold");
            prov.shapeless(RecipeCategory.MISC, COPPER_COIN.get(), 4)
                    .requires(Items.DIAMOND)
                    .requires(Items.IRON_INGOT)
                    .unlockedBy("has_diamond", prov.has(Items.DIAMOND))
                    .save(prov, "solar_grimoire:copper_coin_from_diamond_and_iron");
            // 储物合成与拆解
            prov.storage(
                    COPPER_COIN,
                    RecipeCategory.MISC,
                    COPPER_COIN_ORE_BLOCK);
            // 熔炉配方
            prov.smelting(
                    DataIngredient.items(COPPER_COIN.get()),
                    RecipeCategory.MISC,
                    () -> Items.GOLD_INGOT,
                    0.3F);
            prov.smelting(
                    DataIngredient.items(Items.IRON_INGOT),
                    RecipeCategory.MISC,
                    COPPER_COIN,
                    0.2F);
            // 高炉配方
            prov.blasting(
                    DataIngredient.items(COPPER_COIN_ORE_BLOCK.get()),
                    RecipeCategory.MISC,
                    () -> Items.DIAMOND,
                    0.5F);
            // 单物品转换配方
            prov.singleItem(
                    DataIngredient.items(Items.EMERALD),
                    RecipeCategory.MISC,
                    COPPER_COIN,
                    1,
                    4);
            prov.singleItem(
                    DataIngredient.items(COPPER_COIN_ORE_BLOCK.get()),
                    RecipeCategory.MISC,
                    () -> Items.IRON_INGOT,
                    1,
                    8);
        });
    }
}
