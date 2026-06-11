package com.solar_grimoire.common.item;

import com.solar_grimoire.SolarGrimoire;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

import static com.solar_grimoire.SolarGrimoire.REGISTRY;

public class SolarItemTags {

    public static void init() {
        REGISTRY.itemTags()
                .add(ITEM_COIN)
                .add(ITEM_COIN_ORE);
    }

    public static final TagKey<Item> ITEM_COIN = createItemTag("coin");
    public static final TagKey<Item> ITEM_COIN_ORE = createItemTag("coin_ore");

    private static TagKey<Item> createItemTag(String path) {
        return TagKey.create(Registries.ITEM, SolarGrimoire.id(path));
    }
}
