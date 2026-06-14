package com.solar_grimoire.common.block;

import com.solar_grimoire.common.block.accumulator.SolarEnergyAccumulatorBlock;
import com.solar_grimoire.common.block.accumulator.SolarEnergyAccumulatorBlockEntity;
import com.solar_grimoire.common.block.accumulator.SolarEnergyAccumulatorLevel;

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
            .properties(p -> p.lightLevel((_) -> 15).sound(SoundType.WOOD))
            .loot((t, b) -> t.add(b, t.createOreDrop(b, COPPER_COIN.asItem())))
            .loot((t, b) -> t.dropOther(b, COPPER_COIN.asItem()))
            .addTag(BLOCK_COIN_ORE)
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
            .properties(p -> p.strength(3.0F, 6.0F).sound(SoundType.METAL).lightLevel((_) -> 8))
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
            .properties(p -> p.strength(3.5F, 7.0F).sound(SoundType.METAL).lightLevel((_) -> 10))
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
            .properties(p -> p.strength(4.0F, 8.0F).sound(SoundType.METAL).lightLevel((_) -> 15))
            .defaultItemTab(TAB_SOLAR_GRIMOIRE.getKey())
            .defaultLoot()
            .simpleItem()
            .register();

    // ── BlockEntityType ──────────────────────────────────────────────────

    /**
     * 3 个等级的方块共用一个 BlockEntityType。
     * <p>
     * 通过 BlockEntityType.Builder 的工厂函数创建 BlockEntity 时，
     * 会调用双参数构造器（pos, state）并在其中通过
     * 查询方块状态来确定等级参数。
     * <p>
     * validBlock 声明将 3 个等级的方块都绑定到这个 BlockEntityType，
     * 使得 MC 在加载/放置这 3 个方块时都能创建正确的实体。
     */
    public static final BlockEntityTypeEntry<SolarEnergyAccumulatorBlockEntity> BLOCK_ENTITY_SOLAR_ACCUMULATOR = REGISTRY.blockEntity(REGISTRY, "solar_accumulator",
            (_, p, s) -> new SolarEnergyAccumulatorBlockEntity(p, s))
            .validBlock(SOLAR_ACCUMULATOR_I)
            .validBlock(SOLAR_ACCUMULATOR_II)
            .validBlock(SOLAR_ACCUMULATOR_III)
            .register();
}
