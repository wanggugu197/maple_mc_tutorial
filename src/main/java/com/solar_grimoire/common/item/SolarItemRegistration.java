package com.solar_grimoire.common.item;

import com.solar_grimoire.common.item.attachment.SolarEnergyCoreAttachment;
import com.solar_grimoire.common.item.attachment.SolarHealAttachment;
import com.solar_grimoire.common.item.attachment.SolarModeSwitchAttachment;
import com.solar_grimoire.common.item.attachment.SolarOreDiffuserAttachment;
import com.solar_grimoire.common.item.attachment.SolarWandAttachment;
import com.solar_grimoire.common.item.enums.SolarCoreLevel;
import com.solar_grimoire.common.item.enums.SolarDiffuserLevel;
import com.solar_grimoire.common.item.enums.SolarHealLevel;
import com.solar_grimoire.common.item.enums.SolarWandLevel;

import net.minecraft.world.item.Item;

import com.gto.registrylib.composite.ComponentItem;
import com.gto.registrylib.util.entry.ItemEntry;
import com.mapleutillib.api.composite.ExtComponentItem;
import com.mapleutillib.api.registry.ModGroup;

import static com.solar_grimoire.SolarGrimoire.REGISTRY;
import static com.solar_grimoire.common.item.SolarItemTags.ITEM_COIN;
import static com.solar_grimoire.common.item.TabRegistration.TAB_SOLAR_GRIMOIRE;

/**
 * 太阳能量物品注册类
 */
public class SolarItemRegistration {

    public static void init() {}
    // ========================================================================
    // 通用货币系列：材质由低到高，可用于交易与合成
    // ========================================================================

    private static final ModGroup COIN_GROUP = REGISTRY.group("coin")
            .itemTag(ITEM_COIN)
            .tab(TAB_SOLAR_GRIMOIRE.getKey())
            .build();

    public static final ItemEntry<Item> COPPER_COIN = COIN_GROUP
            .item("copper_coin").langCn("铜币").register();
    public static final ItemEntry<Item> IRON_COIN = COIN_GROUP
            .item("iron_coin").langCn("铁币").register();
    public static final ItemEntry<Item> SILVER_COIN = COIN_GROUP
            .item("silver_coin").langCn("银币").register();
    public static final ItemEntry<Item> GOLD_COIN = COIN_GROUP
            .item("gold_coin").langCn("金币").register();
    public static final ItemEntry<Item> DIAMOND_COIN = COIN_GROUP
            .item("diamond_coin").langCn("钻石币").register();
    public static final ItemEntry<Item> EMERALD_COIN = COIN_GROUP
            .item("emerald_coin").langCn("绿宝石币").register();
    public static final ItemEntry<Item> NETHERITE_COIN = COIN_GROUP
            .item("netherite_coin").langCn("下界合金币").register();

    // ========================================================================
    // 太阳灵力货币系列：蕴含太阳灵力的特殊货币，六阶递进
    // ========================================================================

    public static final ItemEntry<Item> SOLAR_COIN = COIN_GROUP
            .item("solar_coin").langCn("太阳币").register();
    public static final ItemEntry<Item> BLAZE_SOLAR_COIN = COIN_GROUP
            .item("blaze_solar_coin").langCn("炎阳币").register();
    public static final ItemEntry<Item> RADIANT_SOLAR_COIN = COIN_GROUP
            .item("radiant_solar_coin").langCn("耀阳币").register();
    public static final ItemEntry<Item> SCORCHING_SOLAR_COIN = COIN_GROUP
            .item("scorching_solar_coin").langCn("炽阳币").register();
    public static final ItemEntry<Item> HOLY_SOLAR_COIN = COIN_GROUP
            .item("holy_solar_coin").langCn("圣阳币").register();
    public static final ItemEntry<Item> ETERNAL_SOLAR_COIN = COIN_GROUP
            .item("eternal_solar_coin").langCn("恒阳币").register();

    // ========================================================================
    // 太阳矿石扩散器系列：右键矿石 → 消耗能量 → 将周围岩石转为矿石
    // ========================================================================

    /** 太阳矿石扩散器 I 级：基础款，范围 3x3x3，每次消耗 200 能量 */
    public static final ItemEntry<ComponentItem> SOLAR_ORE_DIFFUSER_I = REGISTRY
            .componentItem("solar_ore_diffuser_i")
            .properties(new SolarEnergyCoreAttachment(SolarCoreLevel.I).defaultProperties())
            .langCn("太阳矿石扩散器 I")
            .lang("Solar Ore Diffuser I")
            .addTab(TAB_SOLAR_GRIMOIRE.getKey())
            .attach(new SolarEnergyCoreAttachment(SolarCoreLevel.I))
            .attach(new SolarOreDiffuserAttachment(SolarDiffuserLevel.I))
            .register();

    /** 太阳矿石扩散器 II 级：进阶款，范围 5x5x5，每次消耗 400 能量 */
    public static final ItemEntry<ComponentItem> SOLAR_ORE_DIFFUSER_II = REGISTRY
            .componentItem("solar_ore_diffuser_ii")
            .properties(new SolarEnergyCoreAttachment(SolarCoreLevel.II).defaultProperties())
            .langCn("太阳矿石扩散器 II")
            .lang("Solar Ore Diffuser II")
            .addTab(TAB_SOLAR_GRIMOIRE.getKey())
            .attach(new SolarEnergyCoreAttachment(SolarCoreLevel.II))
            .attach(new SolarOreDiffuserAttachment(SolarDiffuserLevel.II))
            .register();

    /** 太阳矿石扩散器 III 级：至尊款，范围 7x7x7，每次消耗 400 能量 */
    public static final ItemEntry<ComponentItem> SOLAR_ORE_DIFFUSER_III = REGISTRY
            .componentItem("solar_ore_diffuser_iii")
            .properties(new SolarEnergyCoreAttachment(SolarCoreLevel.III).defaultProperties())
            .langCn("太阳矿石扩散器 III")
            .lang("Solar Ore Diffuser III")
            .addTab(TAB_SOLAR_GRIMOIRE.getKey())
            .attach(new SolarEnergyCoreAttachment(SolarCoreLevel.III))
            .attach(new SolarOreDiffuserAttachment(SolarDiffuserLevel.III))
            .register();

    // ========================================================================
    // 太阳法杖系列：右键空气 → 消耗能量 → 发射火球
    // ========================================================================

    /** 太阳法杖 I 级：基础款，每次消耗 50 能量 */
    public static final ItemEntry<ComponentItem> SOLAR_WAND_I = REGISTRY
            .componentItem("solar_wand_i")
            .properties(new SolarEnergyCoreAttachment(SolarCoreLevel.I).defaultProperties())
            .langCn("太阳法杖 I")
            .lang("Solar Wand I")
            .addTab(TAB_SOLAR_GRIMOIRE.getKey())
            .attach(new SolarEnergyCoreAttachment(SolarCoreLevel.I))
            .attach(new SolarWandAttachment(SolarWandLevel.I))
            .register();

    /** 太阳法杖 II 级：进阶款，每次消耗 100 能量（火球火焰持续时间更长） */
    public static final ItemEntry<ComponentItem> SOLAR_WAND_II = REGISTRY
            .componentItem("solar_wand_ii")
            .properties(new SolarEnergyCoreAttachment(SolarCoreLevel.II).defaultProperties())
            .langCn("太阳法杖 II")
            .lang("Solar Wand II")
            .addTab(TAB_SOLAR_GRIMOIRE.getKey())
            .attach(new SolarEnergyCoreAttachment(SolarCoreLevel.II))
            .attach(new SolarWandAttachment(SolarWandLevel.II))
            .register();

    /** 太阳法杖 III 级：至尊款，每次消耗 200 能量（火球火焰持续时间最长） */
    public static final ItemEntry<ComponentItem> SOLAR_WAND_III = REGISTRY
            .componentItem("solar_wand_iii")
            .properties(new SolarEnergyCoreAttachment(SolarCoreLevel.III).defaultProperties())
            .langCn("太阳法杖 III")
            .lang("Solar Wand III")
            .addTab(TAB_SOLAR_GRIMOIRE.getKey())
            .attach(new SolarEnergyCoreAttachment(SolarCoreLevel.III))
            .attach(new SolarWandAttachment(SolarWandLevel.III))
            .register();

    // ========================================================================
    // 太阳治愈法杖系列：右键生物 → 消耗能量 → 恢复目标生命值
    // ========================================================================

    /** 太阳治愈法杖 I 级：消耗 100 能量，恢复 4 生命值（2 心） */
    public static final ItemEntry<ExtComponentItem> SOLAR_HEAL_STAFF_I = REGISTRY
            .extComponentItem("solar_heal_staff_i")
            .properties(new SolarEnergyCoreAttachment(SolarCoreLevel.I).defaultProperties())
            .langCn("太阳治愈法杖 I")
            .lang("Solar Heal Staff I")
            .addTab(TAB_SOLAR_GRIMOIRE.getKey())
            .attach(new SolarEnergyCoreAttachment(SolarCoreLevel.I))
            .attach(new SolarHealAttachment(SolarHealLevel.I))
            .register();

    /** 太阳治愈法杖 II 级：消耗 250 能量，恢复 10 生命值（5 心） */
    public static final ItemEntry<ExtComponentItem> SOLAR_HEAL_STAFF_II = REGISTRY
            .extComponentItem("solar_heal_staff_ii")
            .properties(new SolarEnergyCoreAttachment(SolarCoreLevel.II).defaultProperties())
            .langCn("太阳治愈法杖 II")
            .lang("Solar Heal Staff II")
            .addTab(TAB_SOLAR_GRIMOIRE.getKey())
            .attach(new SolarEnergyCoreAttachment(SolarCoreLevel.II))
            .attach(new SolarHealAttachment(SolarHealLevel.II))
            .register();

    /** 太阳治愈法杖 III 级：消耗 500 能量，恢复 20 生命值（10 心） */
    public static final ItemEntry<ExtComponentItem> SOLAR_HEAL_STAFF_III = REGISTRY
            .extComponentItem("solar_heal_staff_iii")
            .properties(new SolarEnergyCoreAttachment(SolarCoreLevel.III).defaultProperties())
            .langCn("太阳治愈法杖 III")
            .lang("Solar Heal Staff III")
            .addTab(TAB_SOLAR_GRIMOIRE.getKey())
            .attach(new SolarEnergyCoreAttachment(SolarCoreLevel.III))
            .attach(new SolarHealAttachment(SolarHealLevel.III))
            .register();

    // ========================================================================
    // 太阳万象权杖系列：潜行+右键切换模式
    // 扩散矿石 / 火球发射 / 生物治愈 三合一复合工具
    // ========================================================================

    /** 太阳万象权杖 I 级：扩散(200能量/2~4块/范围3) | 火球(50能量/1个/燃烧3秒) | 治愈(100能量/4生命值) */
    public static final ItemEntry<ExtComponentItem> SOLAR_MULTITOOL_I = REGISTRY
            .extComponentItem("solar_multitool_i")
            .properties(new SolarEnergyCoreAttachment(SolarCoreLevel.I).defaultProperties())
            .langCn("太阳万象权杖 I")
            .lang("Solar Multitool I")
            .addTab(TAB_SOLAR_GRIMOIRE.getKey())
            .attach(new SolarEnergyCoreAttachment(SolarCoreLevel.I))
            .attach(new SolarModeSwitchAttachment())
            .attach(new SolarOreDiffuserAttachment(SolarDiffuserLevel.I))
            .attach(new SolarWandAttachment(SolarWandLevel.I))
            .attach(new SolarHealAttachment(SolarHealLevel.I))
            .register();

    /** 太阳万象权杖 II 级：扩散(300能量/4~8块/范围5) | 火球(100能量/5个/燃烧5秒) | 治愈(250能量/10生命值) */
    public static final ItemEntry<ExtComponentItem> SOLAR_MULTITOOL_II = REGISTRY
            .extComponentItem("solar_multitool_ii")
            .properties(new SolarEnergyCoreAttachment(SolarCoreLevel.II).defaultProperties())
            .langCn("太阳万象权杖 II")
            .lang("Solar Multitool II")
            .addTab(TAB_SOLAR_GRIMOIRE.getKey())
            .attach(new SolarEnergyCoreAttachment(SolarCoreLevel.II))
            .attach(new SolarModeSwitchAttachment())
            .attach(new SolarOreDiffuserAttachment(SolarDiffuserLevel.II))
            .attach(new SolarWandAttachment(SolarWandLevel.II))
            .attach(new SolarHealAttachment(SolarHealLevel.II))
            .register();

    /** 太阳万象权杖 III 级：扩散(400能量/8~16块/范围7) | 火球(200能量/13个/燃烧8秒) | 治愈(500能量/20生命值) */
    public static final ItemEntry<ExtComponentItem> SOLAR_MULTITOOL_III = REGISTRY
            .extComponentItem("solar_multitool_iii")
            .properties(new SolarEnergyCoreAttachment(SolarCoreLevel.III).defaultProperties())
            .langCn("太阳万象权杖 III")
            .lang("Solar Multitool III")
            .addTab(TAB_SOLAR_GRIMOIRE.getKey())
            .attach(new SolarEnergyCoreAttachment(SolarCoreLevel.III))
            .attach(new SolarModeSwitchAttachment())
            .attach(new SolarOreDiffuserAttachment(SolarDiffuserLevel.III))
            .attach(new SolarWandAttachment(SolarWandLevel.III))
            .attach(new SolarHealAttachment(SolarHealLevel.III))
            .register();
}
