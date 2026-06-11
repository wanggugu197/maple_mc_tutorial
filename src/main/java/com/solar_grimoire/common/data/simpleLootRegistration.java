package com.solar_grimoire.common.data;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

import com.gto.registrylib.datagen.ProviderType;

import static com.gto.registrylib.RegistryLib.MOD_ID;
import static com.solar_grimoire.SolarGrimoire.REGISTRY;

public class simpleLootRegistration {

    public static void init() {
        REGISTRY.addDataGenerator(ProviderType.LOOT, provider -> {
            provider.addLootAction(LootContextParamSets.CHEST, output -> {
                output.accept(
                        ResourceKey.create(
                                Registries.LOOT_TABLE,
                                Identifier.fromNamespaceAndPath(MOD_ID, "chests/ruby_treasure")),
                        LootTable.lootTable()
                                .withPool(LootPool.lootPool()
                                        .setRolls(ConstantValue.exactly(1.0F))
                                        .add(LootItem.lootTableItem(Items.DIAMOND))));
            });
        });
    }
}
