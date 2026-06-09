package com.tutorial.common.block;

import com.tutorial.MapleMCTutorial;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

import static com.tutorial.MapleMCTutorial.REGISTRY;

public class simpleBlockTags {

    public static void init() {
        REGISTRY.blockTags()
                .add(BLOCK_COIN_ORE);
    }

    public static final TagKey<Block> BLOCK_COIN_ORE = createBlockTag("coin_ore");

    private static TagKey<Block> createBlockTag(String path) {
        return TagKey.create(Registries.BLOCK, MapleMCTutorial.id(path));
    }
}
