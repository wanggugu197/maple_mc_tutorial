package com.solar_grimoire.data.lang;

import com.mapleutillib.api.registry.ModLangProvider;

import static com.solar_grimoire.SolarGrimoire.REGISTRY;

public class LangHandler {

    public static void addLang(String key, String cn, String en) {
        REGISTRY.lang(key, en);
        REGISTRY.lang(ModLangProvider.LANG_ZH_CN, key, cn);
    }

    public static void init() {
        addLang("example.example.example", "示例", "Example");

        addLang("solar_grimoire.tooltip.energy_core.energy", "§6能量: §e%s §7/ §e%s", "§6Energy: §e%s §7/ §e%s");
        addLang("solar_grimoire.tooltip.energy_core.recharge", "§7恢复: §a每 tick %s §7能量 (白天 + 露天)", "§7Recharge: §a%s §7per tick (Daytime + Open Sky)");

        addLang("solar_grimoire.tooltip.heal.cost", "§7消耗: §c%s §7能量/次", "§7Cost: §c%s §7Energy/use");
        addLang("solar_grimoire.tooltip.heal.restore", "§7恢复: §a%s §7心", "§7Restore: §a%s §7Hearts");

        addLang("solar_grimoire.mode.diffuse", "矿石扩散", "Diffuse Ore");
        addLang("solar_grimoire.mode.fireball", "火球", "Fireball");
        addLang("solar_grimoire.mode.heal", "治愈", "Heal");
        addLang("solar_grimoire.mode.unknown", "未知", "Unknown");

        addLang("solar_grimoire.message.mode_switch", "§6[太阳多功能工具] §7模式: %s", "§6[Solar Multitool] §7Mode: %s");
        addLang("solar_grimoire.tooltip.mode_switch", "§7当前: %s §7(潜行+右键切换)", "§7Current: %s §7(Sneak+RClick to switch)");

        addLang("solar_grimoire.tooltip.diffuser.cost", "§7消耗: §c%s §7能量/次", "§7Cost: §c%s §7Energy/use");
        addLang("solar_grimoire.tooltip.diffuser.range", "§7范围: §b%sx%sx%s §7方块", "§7Range: §b%sx%sx%s §7Blocks");
        addLang("solar_grimoire.tooltip.diffuser.convert", "§7转换: §a随机 %s ~ %s §7个方块", "§7Convert: §aRandom %s ~ %s §7Blocks");

        addLang("solar_grimoire.tooltip.wand.cost", "§7消耗: §c%s §7能量/次", "§7Cost: §c%s §7Energy/use");
        addLang("solar_grimoire.tooltip.wand.fireballs", "§7发射: §e%s §7个火球", "§7Fire: §e%s §7Fireball(s)");
        addLang("solar_grimoire.tooltip.wand.fireballs_fan", "§7发射: §e%s §7个火球 (扇形散开)", "§7Fire: §e%s §7Fireballs (Fan Spread)");
        addLang("solar_grimoire.tooltip.wand.burn", "§7燃烧: §6%s §7秒", "§7Burn: §6%s §7Seconds");

        addLang("solar_grimoire.module.energy_core", "§6§l太阳能量核心", "§6§lSolar Energy Core");
        addLang("solar_grimoire.module.heal", "§6§l太阳治愈", "§6§lSolar Heal");
        addLang("solar_grimoire.module.mode_switch", "§6§l太阳模式切换", "§6§lSolar Mode Switch");
        addLang("solar_grimoire.module.diffuser", "§6§l太阳矿石扩散器", "§6§lSolar Ore Diffuser");
        addLang("solar_grimoire.module.wand", "§6§l太阳法杖", "§6§lSolar Wand");

        addLang("config.jade.plugin_solar_grimoire.energy_storage", "太阳能能量显示", "Solar Energy Display");
        addLang("solar_grimoire.jade.energy", "能量: %s / %s", "Energy: %s / %s");
    }
}
