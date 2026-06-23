package com.solar_grimoire.common.block;

import com.solar_grimoire.common.block.enums.SolarBatteryLevel;
import com.solar_grimoire.common.block.enums.SolarEnergyAccumulatorLevel;
import com.solar_grimoire.common.block.enums.SolarStorageBoxLevel;
import com.solar_grimoire.common.block.solar.SolarBatteryBlock;
import com.solar_grimoire.common.block.solar.SolarBatteryBlockEntity;
import com.solar_grimoire.common.block.solar.SolarEnergyAccumulatorBlock;
import com.solar_grimoire.common.block.solar.SolarEnergyAccumulatorBlockEntity;
import com.solar_grimoire.common.block.solar.SolarStorageBoxBlock;
import com.solar_grimoire.common.block.solar.SolarStorageBoxBlockEntity;

import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;

import com.gto.registrylib.util.entry.BlockEntityTypeEntry;
import com.gto.registrylib.util.entry.BlockEntry;

import static com.solar_grimoire.SolarGrimoire.REGISTRY;
import static com.solar_grimoire.common.block.SolarBlockTags.BLOCK_COIN_ORE;
import static com.solar_grimoire.common.item.SolarItemRegistration.COPPER_COIN;
import static com.solar_grimoire.common.item.SolarItemTags.ITEM_COIN_ORE;
import static com.solar_grimoire.common.item.TabRegistration.TAB_SOLAR_GRIMOIRE;

public class SolarBlockRegistration {

    /** 占位 init：被模组初始化阶段调用，保证本类静态字段被加载并触发注册 */
    public static void init() {}

    public static final BlockEntry<Block> COPPER_COIN_ORE_BLOCK = REGISTRY
            .block("copper_coin_ore")
            .langCn("铜币矿石")
            .initialProperties(() -> Blocks.STONE)
            .properties(p -> p.lightLevel((_) -> 15).sound(SoundType.WOOD).requiresCorrectToolForDrops())
            .loot((t, b) -> t.add(b, t.createOreDrop(b, COPPER_COIN.asItem())))
            .loot((t, b) -> t.dropOther(b, COPPER_COIN.asItem()))
            .addTag(BLOCK_COIN_ORE)
            .addTag(BlockTags.MINEABLE_WITH_PICKAXE)
            .defaultItemTab(TAB_SOLAR_GRIMOIRE.getKey())
            .item(i -> i.addTag(ITEM_COIN_ORE))
            .register();

    // ── 聚能器方块（I/II/III）──────────────────────────────────────────────

    /** 等级 I - 基础款 */
    public static final BlockEntry<SolarEnergyAccumulatorBlock> SOLAR_ACCUMULATOR_I = REGISTRY
            .block("solar_accumulator_i", props -> new SolarEnergyAccumulatorBlock(
                    SolarEnergyAccumulatorLevel.I, props))
            .langCn("太阳能量聚能器 I")
            .lang("Solar Energy Accumulator I")
            .initialProperties(() -> Blocks.IRON_BLOCK)
            .properties(p -> p.strength(3.0F, 6.0F).sound(SoundType.METAL).lightLevel((_) -> 8).requiresCorrectToolForDrops())
            .addTag(BlockTags.MINEABLE_WITH_PICKAXE)
            .defaultItemTab(TAB_SOLAR_GRIMOIRE.getKey())
            .simpleItem()
            .register();

    /** 等级 II - 进阶款 */
    public static final BlockEntry<SolarEnergyAccumulatorBlock> SOLAR_ACCUMULATOR_II = REGISTRY
            .block("solar_accumulator_ii", props -> new SolarEnergyAccumulatorBlock(
                    SolarEnergyAccumulatorLevel.II, props))
            .langCn("太阳能量聚能器 II")
            .lang("Solar Energy Accumulator II")
            .initialProperties(() -> Blocks.IRON_BLOCK)
            .properties(p -> p.strength(3.5F, 7.0F).sound(SoundType.METAL).lightLevel((_) -> 10).requiresCorrectToolForDrops())
            .addTag(BlockTags.MINEABLE_WITH_PICKAXE)
            .defaultItemTab(TAB_SOLAR_GRIMOIRE.getKey())
            .defaultLoot()
            .simpleItem()
            .register();

    /** 等级 III - 至尊款 */
    public static final BlockEntry<SolarEnergyAccumulatorBlock> SOLAR_ACCUMULATOR_III = REGISTRY
            .block("solar_accumulator_iii", props -> new SolarEnergyAccumulatorBlock(
                    SolarEnergyAccumulatorLevel.III, props))
            .langCn("太阳能量聚能器 III")
            .lang("Solar Energy Accumulator III")
            .initialProperties(() -> Blocks.DIAMOND_BLOCK)
            .properties(p -> p.strength(4.0F, 8.0F).sound(SoundType.METAL).lightLevel((_) -> 15).requiresCorrectToolForDrops())
            .addTag(BlockTags.MINEABLE_WITH_PICKAXE)
            .defaultItemTab(TAB_SOLAR_GRIMOIRE.getKey())
            .defaultLoot()
            .simpleItem()
            .register();

    public static final BlockEntityTypeEntry<SolarEnergyAccumulatorBlockEntity> BLOCK_ENTITY_SOLAR_ACCUMULATOR = REGISTRY.blockEntity(REGISTRY, "solar_accumulator",
            (_, p, s) -> new SolarEnergyAccumulatorBlockEntity(p, s))
            .validBlock(SOLAR_ACCUMULATOR_I)
            .validBlock(SOLAR_ACCUMULATOR_II)
            .validBlock(SOLAR_ACCUMULATOR_III)
            .register();

    // ── 电池方块（I/II/III）──────────────────────────────────────────────

    public static final BlockEntry<SolarBatteryBlock> SOLAR_BATTERY_I = REGISTRY
            .block("solar_battery_i", props -> new SolarBatteryBlock(SolarBatteryLevel.I, props))
            .langCn("太阳能量电池 I")
            .lang("Solar Energy Battery I")
            .initialProperties(() -> Blocks.IRON_BLOCK)
            .properties(p -> p.strength(3.0F, 6.0F).sound(SoundType.METAL).lightLevel((_) -> 8).requiresCorrectToolForDrops())
            .addTag(BlockTags.MINEABLE_WITH_PICKAXE)
            .defaultItemTab(TAB_SOLAR_GRIMOIRE.getKey())
            .defaultLoot()
            .simpleItem()
            .register();

    public static final BlockEntry<SolarBatteryBlock> SOLAR_BATTERY_II = REGISTRY
            .block("solar_battery_ii", props -> new SolarBatteryBlock(SolarBatteryLevel.II, props))
            .langCn("太阳能量电池 II")
            .lang("Solar Energy Battery II")
            .initialProperties(() -> Blocks.IRON_BLOCK)
            .properties(p -> p.strength(3.5F, 7.0F).sound(SoundType.METAL).lightLevel((_) -> 10).requiresCorrectToolForDrops())
            .addTag(BlockTags.MINEABLE_WITH_PICKAXE)
            .defaultItemTab(TAB_SOLAR_GRIMOIRE.getKey())
            .defaultLoot()
            .simpleItem()
            .register();

    public static final BlockEntry<SolarBatteryBlock> SOLAR_BATTERY_III = REGISTRY
            .block("solar_battery_iii", props -> new SolarBatteryBlock(SolarBatteryLevel.III, props))
            .langCn("太阳能量电池 III")
            .lang("Solar Energy Battery III")
            .initialProperties(() -> Blocks.DIAMOND_BLOCK)
            .properties(p -> p.strength(4.0F, 8.0F).sound(SoundType.METAL).lightLevel((_) -> 15).requiresCorrectToolForDrops())
            .addTag(BlockTags.MINEABLE_WITH_PICKAXE)
            .defaultItemTab(TAB_SOLAR_GRIMOIRE.getKey())
            .defaultLoot()
            .simpleItem()
            .register();

    public static final BlockEntityTypeEntry<SolarBatteryBlockEntity> BLOCK_ENTITY_SOLAR_BATTERY = REGISTRY.blockEntity(REGISTRY, "solar_battery",
            (_, p, s) -> new SolarBatteryBlockEntity(p, s))
            .validBlock(SOLAR_BATTERY_I)
            .validBlock(SOLAR_BATTERY_II)
            .validBlock(SOLAR_BATTERY_III)
            .register();

    // ── 存储箱方块（I/II/III）──────────────────────────────────────────────

    public static final BlockEntry<SolarStorageBoxBlock> SOLAR_STORAGE_BOX_I = REGISTRY
            .block("solar_storage_box_i", props -> new SolarStorageBoxBlock(
                    SolarStorageBoxLevel.I, props))
            .langCn("太阳能量存储箱 I")
            .lang("Solar Energy Storage Box I")
            .initialProperties(() -> Blocks.IRON_BLOCK)
            .properties(p -> p.strength(3.0F, 6.0F).sound(SoundType.METAL).lightLevel((_) -> 8).requiresCorrectToolForDrops())
            .addTag(BlockTags.MINEABLE_WITH_PICKAXE)
            .defaultItemTab(TAB_SOLAR_GRIMOIRE.getKey())
            .item(i -> i.properties(p -> p.component(DataComponents.CONTAINER, ItemContainerContents.EMPTY)))
            .register();

    public static final BlockEntry<SolarStorageBoxBlock> SOLAR_STORAGE_BOX_II = REGISTRY
            .block("solar_storage_box_ii", props -> new SolarStorageBoxBlock(
                    SolarStorageBoxLevel.II, props))
            .langCn("太阳能量存储箱 II")
            .lang("Solar Energy Storage Box II")
            .initialProperties(() -> Blocks.IRON_BLOCK)
            .properties(p -> p.strength(3.5F, 7.0F).sound(SoundType.METAL).lightLevel((_) -> 10).requiresCorrectToolForDrops())
            .addTag(BlockTags.MINEABLE_WITH_PICKAXE)
            .defaultItemTab(TAB_SOLAR_GRIMOIRE.getKey())
            .item(i -> i.properties(p -> p.component(DataComponents.CONTAINER, ItemContainerContents.EMPTY)))
            .register();

    public static final BlockEntry<SolarStorageBoxBlock> SOLAR_STORAGE_BOX_III = REGISTRY
            .block("solar_storage_box_iii", props -> new SolarStorageBoxBlock(
                    SolarStorageBoxLevel.III, props))
            .langCn("太阳能量存储箱 III")
            .lang("Solar Energy Storage Box III")
            .initialProperties(() -> Blocks.DIAMOND_BLOCK)
            .properties(p -> p.strength(4.0F, 8.0F).sound(SoundType.METAL).lightLevel((_) -> 15).requiresCorrectToolForDrops())
            .addTag(BlockTags.MINEABLE_WITH_PICKAXE)
            .defaultItemTab(TAB_SOLAR_GRIMOIRE.getKey())
            .item(i -> i.properties(p -> p.component(DataComponents.CONTAINER, ItemContainerContents.EMPTY)))
            .register();

    public static final BlockEntityTypeEntry<SolarStorageBoxBlockEntity> BLOCK_ENTITY_SOLAR_STORAGE_BOX = REGISTRY.blockEntity(REGISTRY, "solar_storage_box",
            (_, p, s) -> new SolarStorageBoxBlockEntity(p, s))
            .validBlock(SOLAR_STORAGE_BOX_I)
            .validBlock(SOLAR_STORAGE_BOX_II)
            .validBlock(SOLAR_STORAGE_BOX_III)
            .register();
}
