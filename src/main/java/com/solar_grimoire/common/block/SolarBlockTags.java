package com.solar_grimoire.common.block;

import com.solar_grimoire.SolarGrimoire;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import com.gto.registrylib.datagen.ProviderType;
import com.mapleutillib.utils.RLUtils;

import static com.solar_grimoire.SolarGrimoire.REGISTRY;

public class SolarBlockTags {

    public static void init() {
        REGISTRY.blockTags()
                .add(BLOCK_COIN_ORE)
                .add(ORE_DIFFUSIBLE);
        REGISTRY.addDataGenerator(ProviderType.BLOCK_TAGS, provider -> {
            provider.tag(ORE_DIFFUSIBLE)
                    .addTag(createBlockTag("c", "stones"))
                    .add(Blocks.CALCITE, Blocks.DRIPSTONE_BLOCK);
        });
    }

    public static final TagKey<Block> BLOCK_COIN_ORE = createBlockTag("coin_ore");

    public static final TagKey<Block> ORE_DIFFUSIBLE = createBlockTag("ore_diffusible");

    private static TagKey<Block> createBlockTag(String path) {
        return TagKey.create(Registries.BLOCK, SolarGrimoire.id(path));
    }

    private static TagKey<Block> createBlockTag(String nameSpace, String path) {
        return TagKey.create(Registries.BLOCK, RLUtils.get(nameSpace, path));
    }
}
