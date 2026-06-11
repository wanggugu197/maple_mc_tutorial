# DataComponent 数据组件系统 — Part 06：战斗进阶组件

> **适用版本**: NeoForge 26.1.x / Minecraft 1.21.x  
> **参考源码位置**:  
> - 组件注册：[DataComponents.java](minecraft-sources/net/minecraft/core/component/DataComponents.java)  
> - 值类型：[PiercingWeapon.java](minecraft-sources/net/minecraft/world/item/component/PiercingWeapon.java)、[KineticWeapon.java](minecraft-sources/net/minecraft/world/item/component/KineticWeapon.java)、[DamageResistant.java](minecraft-sources/net/minecraft/world/item/component/DamageResistant.java)、[DeathProtection.java](minecraft-sources/net/minecraft/world/item/component/DeathProtection.java)、[BlocksAttacks.java](minecraft-sources/net/minecraft/world/item/component/BlocksAttacks.java)、[AttackRange.java](minecraft-sources/net/minecraft/world/item/component/AttackRange.java)  
> - 🔷 **NeoForge 扩展**：模组可向任何物品注入这些战斗组件，无需继承特殊 Item 子类

---

## 目录

1. [概述](#1-概述)
2. [PIERCING_WEAPON — 穿透武器（戟/长矛）](#2-piercing_weapon--穿透武器戟长矛)
3. [KINETIC_WEAPON — 动能武器（三叉戟/回旋镖）](#3-kinetic_weapon--动能武器三叉戟回旋镖)
4. [MINIMUM_ATTACK_CHARGE — 最小攻击蓄力](#4-minimum_attack_charge--最小攻击蓄力)
5. [DAMAGE_TYPE — 攻击伤害类型](#5-damage_type--攻击伤害类型)
6. [DAMAGE_RESISTANT — 伤害抗性](#6-damage_resistant--伤害抗性)
7. [DEATH_PROTECTION — 死亡保护（不死图腾）](#7-death_protection--死亡保护不死图腾)
8. [BLOCKS_ATTACKS — 格挡攻击（盾牌）](#8-blocks_attacks--格挡攻击盾牌)
9. [ATTACK_RANGE — 攻击范围](#9-attack_range--攻击范围)
10. [战斗系统综合示例](#10-战斗系统综合示例)
11. [与旧版系统的对比](#11-与旧版系统的对比)

---

## 1. 概述

本章节介绍 Minecraft 1.21 中与**高级/近战攻击机制**相关的组件。这些组件实现了：
- **穿透武器**（戟/长矛） — 一次攻击在正前方范围内命中多个目标
- **动能武器**（三叉戟） — 基于蓄力进度/移动速度计算伤害，配合条件判断
- **最小攻击蓄力** — 某些武器（如三叉戟）需蓄力到一定阈值才能释放
- **伤害类型（Holder<DamageType>）** — 某些物品/护甲免疫特定伤害
- **伤害抗性（DamageResistant record）** — 对特定 `DamageType` 集合免疫
- **死亡保护** — 死亡时触发的复活效果（不死图腾）
- **格挡攻击** — 盾牌的格挡属性（含冷却/减伤列表/绕过条件）
- **攻击范围** — 非标准攻击距离（6 字段 record，非单一 Float）

这些组件使得"战斗属性"从硬编码的子类方法（`BowItem`、`TridentItem`、`ShieldItem`）转变为可配置的组件集合，极大简化了模组添加自定义武器类型的工作。

| 组件 | 值类型 | 默认值 | 功能 | 原版注册位置 |
|-----|--------|--------|------|-------------|
| `PIERCING_WEAPON` | `PiercingWeapon`（4 字段 record） | null | 戟/长矛 — 前方锥形范围内命中多目标 | [DataComponents.java](minecraft-sources/net/minecraft/core/component/DataComponents.java) |
| `KINETIC_WEAPON` | `KineticWeapon`（9 字段 record） | null | 三叉戟/回旋镖动能武器 | 同上 |
| `MINIMUM_ATTACK_CHARGE` | `Float`（0.0~1.0） | null | 最小蓄力百分比（如弩完全拉满才发射） | 同上 |
| `DAMAGE_RESISTANT` | `DamageResistant`（1 字段 record，持有 `HolderSet<DamageType>`） | null | 对特定伤害类型免疫 | 同上 |
| `DEATH_PROTECTION` | `DeathProtection`（1 字段 record） | null | 死亡时触发的复活效果（不死图腾） | 同上 |
| `BLOCKS_ATTACKS` | `BlocksAttacks`（7 字段 record） | null | 盾牌的格挡属性（冷却/减伤/音效/绕过条件） | 同上 |
| `ATTACK_RANGE` | `AttackRange`（6 字段 record） | null | 攻击范围（生存/创造/小怪各自不同） | 同上 |

> ⚠️ **重要更正（对比文档旧版）**：本章节所有组件的值类型**都不是简单的 `int` / `Unit` / `Float`**。原版 1.21 使用复杂 record 描述行为语义，而非单一数值。请见各小节。

---

## 2. PIERCING_WEAPON — 穿透武器（戟/长矛）

> ⚠️ **更正**：旧版文档将此组件描述为 `int`（"穿透等级"）。实际注册值类型是 **`PiercingWeapon` record**（4 字段）。此组件主要用于**近战长矛/戟**，而非弩。弩的"穿透附魔"保留在 `Enchantments.PIERCING`，不使用此组件。

### 2.1 组件注册

```java
// 来自 DataComponents.java
public static final DataComponentType<PiercingWeapon> PIERCING_WEAPON = register(
    "piercing_weapon",
    b -> b.persistent(PiercingWeapon.CODEC)
          .networkSynchronized(PiercingWeapon.STREAM_CODEC)
);
```

### 2.2 值类型

源码位置：[PiercingWeapon.java](minecraft-sources/net/minecraft/world/item/component/PiercingWeapon.java)

```java
public record PiercingWeapon(
    boolean dealsKnockback,                    // 攻击是否造成击退
    boolean dismounts,                         // 攻击是否使目标从坐骑上摔落
    Optional<Holder<SoundEvent>> sound,        // 挥舞时的声音
    Optional<Holder<SoundEvent>> hitSound      // 命中时的声音
) {
    public static final Codec<PiercingWeapon> CODEC = RecordCodecBuilder.create(
        i -> i.group(
            Codec.BOOL.optionalFieldOf("deals_knockback", true).forGetter(PiercingWeapon::dealsKnockback),
            Codec.BOOL.optionalFieldOf("dismounts", false).forGetter(PiercingWeapon::dismounts),
            SoundEvent.CODEC.optionalFieldOf("sound").forGetter(PiercingWeapon::sound),
            SoundEvent.CODEC.optionalFieldOf("hit_sound").forGetter(PiercingWeapon::hitSound)
        ).apply(i, PiercingWeapon::new)
    );
    // STREAM_CODEC 同理，使用 ByteBufCodecs.BOOL + SoundEvent.STREAM_CODEC
}
```

原版使用 `PiercingWeapon.attack(LivingEntity attacker, EquipmentSlot hand)` 方法实现穿透攻击：
1. 读取 `Attributes.ATTACK_DAMAGE` 作为基础伤害
2. 结合 `ATTACK_RANGE` 确定锥形攻击范围
3. 遍历该范围内所有目标，命中每个目标一次（即"穿透"命中所有目标，而非每次只命中一个）
4. 按 `dealsKnockback` / `dismounts` / `sound` / `hitSound` 决定行为

### 2.3 代码示例

**长矛：**
```java
new Item(new Item.Properties()
    .component(DataComponents.ATTRIBUTE_MODIFIERS,
        new ItemAttributeModifiers(
            List.of(new ItemAttributeModifiers.Entry(
                Attributes.ATTACK_DAMAGE,
                new AttributeModifier(new ResourceLocation("example", "spear_damage"),
                    6.0D, AttributeModifier.Operation.ADD_VALUE),
                EquipmentSlotGroup.MAINHAND))
        )
    )
    .component(DataComponents.ATTACK_RANGE,
        new AttackRange(0.0F, 4.0F, 0.0F, 5.0F, 0.3F, 1.0F))
    .component(DataComponents.PIERCING_WEAPON,
        new PiercingWeapon(true, true, Optional.empty(), Optional.empty()))
);
```

### 2.4 持久化格式（JSON）

```json
{
  "components": {
    "minecraft:piercing_weapon": {
      "deals_knockback": true,
      "dismounts": true
    }
  }
}
```

| 字段 | 类型 | 默认值 | 说明 |
|-----|------|--------|------|
| `deals_knockback` | `bool` | `true` | 是否造成击退 |
| `dismounts` | `bool` | `false` | 是否令骑手跌落 |
| `sound` | `SoundEvent`（Registry） | null | 挥舞时播放的声音 |
| `hit_sound` | `SoundEvent`（Registry） | null | 命中时播放的声音 |

---

## 3. KINETIC_WEAPON — 动能武器（三叉戟/回旋镖）

> ⚠️ **更正**：旧版文档将此组件描述为 `Unit`（空标志）。实际是 **9 字段 record**，描述蓄力/冷却/条件/伤害倍增等完整行为。

### 3.1 组件注册

```java
// 来自 DataComponents.java
public static final DataComponentType<KineticWeapon> KINETIC_WEAPON = register(
    "kinetic_weapon",
    b -> b.persistent(KineticWeapon.CODEC)
          .networkSynchronized(KineticWeapon.STREAM_CODEC)
);
```

### 3.2 值类型

源码位置：[KineticWeapon.java](minecraft-sources/net/minecraft/world/item/component/KineticWeapon.java)

```java
public record KineticWeapon(
    int contactCooldownTicks,                         // 两次命中同一实体的冷却（tick）
    int delayTicks,                                   // 蓄力前延迟（tick）
    Optional<KineticWeapon.Condition> dismountConditions,   // 令敌人掉落的条件
    Optional<KineticWeapon.Condition> knockbackConditions,  // 触发击退的条件
    Optional<KineticWeapon.Condition> damageConditions,     // 触发伤害的条件
    float forwardMovement,                              // 仅考虑"前方"速度的比例（0..1）
    float damageMultiplier,                             // 伤害倍率（基础伤害 * 动能 * 此值）
    Optional<Holder<SoundEvent>> sound,                 // 挥舞声音
    Optional<Holder<SoundEvent>> hitSound               // 命中声音
) { ... }
```

其中 `KineticWeapon.Condition` 是嵌套 record：
```java
public record Condition(int maxDurationTicks, float minSpeedSquared, float maxSpeedSquared) {
    public static final Codec<Condition> CODEC = RecordCodecBuilder.create(
        i -> i.group(
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("max_duration_ticks", 0).forGetter(Condition::maxDurationTicks),
            Codec.FLOAT.optionalFieldOf("min_speed_squared", 0.0F).forGetter(Condition::minSpeedSquared),
            Codec.FLOAT.optionalFieldOf("max_speed_squared", Float.MAX_VALUE).forGetter(Condition::maxSpeedSquared)
        ).apply(i, Condition::new)
    );
}
```

原版核心攻击逻辑：
```java
public void damageEntities(ItemStack stack, int ticksRemaining,
                           LivingEntity livingEntity, EquipmentSlot equipmentSlot) {
    int ticksUsed = stack.getUseDuration(livingEntity) - ticksRemaining;
    if (ticksUsed >= this.delayTicks) {
        ticksUsed -= this.delayTicks;
        Vec3 attackerLook = livingEntity.getLookAngle();
        double speedProjection = attackerLook.dot(KineticWeapon.getMotion(livingEntity));
        // 对前方范围内每个目标计算：若满足 damageConditions，则造成伤害；
        // knockbackConditions / dismountConditions 控制相应额外行为；
        // 最终伤害 = livingEntity.getAttributeBaseValue(ATTACK_DAMAGE) * damageMultiplier * (1 + 速度因子)
    }
}
```

### 3.3 代码示例

**三叉戟（原版默认配置，示意）：**
```java
new Item(new Item.Properties()
    .component(DataComponents.KINETIC_WEAPON, new KineticWeapon(
        10,           // contactCooldownTicks = 10 tick 不能重复命中同一目标
        0,            // delayTicks = 0，立刻开始蓄力
        Optional.of(new KineticWeapon.Condition(0, 0.0F, Float.MAX_VALUE)),
        Optional.of(new KineticWeapon.Condition(0, 0.0F, Float.MAX_VALUE)),
        Optional.of(new KineticWeapon.Condition(0, 0.0F, Float.MAX_VALUE)),
        0.0F,         // forwardMovement = 0：不要求向前移动
        1.0F,         // damageMultiplier = 1
        Optional.empty(),
        Optional.empty()
    ))
);
```

### 3.4 持久化格式（JSON）

```json
{
  "components": {
    "minecraft:kinetic_weapon": {
      "contact_cooldown_ticks": 10,
      "delay_ticks": 0,
      "forward_movement": 0.0,
      "damage_multiplier": 1.0,
      "damage_conditions": {
        "min_speed_squared": 0.0,
        "max_speed_squared": 3.4e+38
      }
    }
  }
}
```

## 4. MINIMUM_ATTACK_CHARGE — 最小攻击蓄力

### 4.1 组件注册

```java
public static final DataComponentType<Float> MINIMUM_ATTACK_CHARGE = register(
    "minimum_attack_charge",
    b -> b.persistent(Codec.FLOAT)
          .networkSynchronized(ByteBufCodecs.FLOAT)
);
```

### 4.2 参数详解

| 值范围 | 含义 | 示例物品 |
|-------|------|---------|
| `0.0F` | 点击即可发射（默认） | 剑、弓（早期版本） |
| `0.5F` | 必须蓄力 50% 才能发射 | — |
| `1.0F` | **必须完全蓄力**才能发射 | 弩 |

- 蓄力 100% 需要约 `1.25 秒`（弓的最大蓄力时间）
- 未达到最小蓄力时 → **扣 1 点耐久 + 发射失败**

### 4.3 原版应用

**弩的严格蓄力**：
```java
// CrossbowItem.java — 使用检查
@Override
public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
    ItemStack stack = player.getItemInHand(hand);
    
    if (isCharged(stack)) {
        // 已装填 → 检查蓄力程度
        Float minCharge = stack.get(DataComponents.MINIMUM_ATTACK_CHARGE);
        float charge = getChargeDuration(stack);
        
        if (minCharge != null && charge < minCharge) {
            // 蓄力不足 → 发射失败，扣耐久
            stack.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
            return InteractionResultHolder.fail(stack);
        }
        
        // 蓄力完成 → 发射
        performShooting(level, player, hand, stack, ...);
        return InteractionResultHolder.success(stack);
    }
    
    // 未装填 → 开始装填
    player.startUsingItem(hand);
    return InteractionResultHolder.consume(stack);
}
```

### 4.4 代码示例

**制作"需要完全蓄力的长弓"**：
```java
ItemStack longbow = new ItemStack(Items.BOW);
longbow.set(DataComponents.MINIMUM_ATTACK_CHARGE, 1.0F);  // 必须完全蓄力
longbow.set(DataComponents.CUSTOM_NAME,
    Component.literal("长弓").withStyle(ChatFormatting.GREEN));
longbow.set(DataComponents.LORE, new ItemLore(List.of(
    Component.literal("必须完全蓄力才能射击").withStyle(ChatFormatting.GRAY),
    Component.literal("伤害更高，但需要更多时间").withStyle(ChatFormatting.GRAY)
)));
```

### 4.5 持久化格式（NBT）

**Codec**：`Codec.FLOAT`

```nbt
1.0f  // 必需蓄力百分比（0.0 = 立即发射，1.0 = 完全蓄力）
```

| 字段 | 类型 | 默认值 | 说明 |
|-----|------|--------|------|
| （根值） | `float`（0.0~1.0） | 0.0 / null | 攻击/发射所需的最小蓄力百分比 |

**与旧版 NBT 的对应**：旧版在 `CrossbowItem.performShooting()` 中硬编码检查 `getChargeDuration`；弓则通过 `Player.getAttackStrengthScale(1.0F)` 计算蓄力。新版将"最低蓄力要求"配置到组件中。

**数据驱动配置示例**：

```json
{
  "components": {
    "minecraft:minimum_attack_charge": 0.75
  }
}
```

---

## 5. DAMAGE_TYPE — 攻击伤害类型（新增）

> ⚠️ 注意：原版 `DataComponents.java` 注册有 `DAMAGE_TYPE` 组件，它与 `DamageResistant` 配合使用——前者指定"此物品在攻击时使用哪种伤害类型"，后者指定"持有时对哪些伤害类型免疫"。

### 5.1 组件注册

```java
// 来自 DataComponents.java
public static final DataComponentType<Holder<DamageType>> DAMAGE_TYPE = register(
    "damage_type",
    b -> b.persistent(DamageType.CODEC)
          .networkSynchronized(DamageType.STREAM_CODEC)
);
```

### 5.2 语义

- 当一件武器设有 `DataComponents.DAMAGE_TYPE` 时，其近战/远程伤害会被标记为"此种伤害类型"。
- 默认武器不设置时，使用原版硬编码的 `player_attack` / `arrow` / `trident` 等。
- 模组自定义伤害类型可通过数据驱动（`data/minecraft/damage_type/xxx.json`）注册，然后用此组件指定。

---

## 6. DAMAGE_RESISTANT — 伤害抗性

### 6.1 组件注册

```java
public static final DataComponentType<DamageResistant> DAMAGE_RESISTANT = register(
    "damage_resistant",
    b -> b.persistent(DamageResistant.CODEC)
          .networkSynchronized(DamageResistant.STREAM_CODEC)
          .cacheEncoding()
);
```

### 6.2 DamageResistant 值类型

```java
// 物品对特定伤害类型具有抗性
// 主要用于：下界合金装备抗爆炸、龙蛋抗火焰、不死图腾抗一切
public record DamageResistant(HolderSet<DamageType> types) {
    
    // 检查是否对给定伤害源免疫
    public boolean isResistantTo(DamageSource source) {
        return this.types.contains(source.typeHolder());
    }
    
    // Codec：使用 HolderSet 解析（支持方块标签/伤害类型标签）
    public static final Codec<DamageResistant> CODEC = RecordCodecBuilder.create(
        i -> i.group(
            RegistryCodecs.homogeneousList(Registries.DAMAGE_TYPE)
                .fieldOf("types").forGetter(DamageResistant::types)
        ).apply(i, DamageResistant::new)
    );
}
```

### 6.3 原版典型应用

| 物品 | 免疫的伤害类型 | 说明 |
|-----|--------------|------|
| 下界合金工具/盔甲 | `#minecraft:is_explosion` | 抗爆炸（不掉落） |
| 龙蛋 | `#minecraft:is_fire` | 火焰不会破坏龙蛋 |
| 不死图腾 | `#minecraft:bypasses_armor` | 无视护甲的伤害 |
| 鞘翅 | — | 不特别免疫（但有飞行能力） |

**注**：`HolderSet<DamageType>` 支持两种写法：
- **标签引用**：`"#minecraft:is_explosion"` — 一组伤害类型
- **具体类型**：`"minecraft:arrow"` — 单一伤害类型

### 6.4 代码示例

**为物品添加爆炸抗性**：
```java
// 方法 A：使用标签（推荐）
DamageResistant explosionProof = new DamageResistant(
    HolderSet.direct(BuiltInRegistries.DAMAGE_TYPE.getOrCreateTag(
        new TagKey<>(Registries.DAMAGE_TYPE, Identifier.of("is_explosion"))
    ))
);
ItemStack safeBomb = new ItemStack(Items.TNT);
safeBomb.set(DataComponents.DAMAGE_RESISTANT, explosionProof);

// 方法 B：更精确的爆炸抗性（直接使用原版机制）
ItemStack netheritePick = new ItemStack(Items.NETHERITE_PICKAXE);
// 原版下界合金物品默认就有 DAMAGE_RESISTANT = {is_explosion}
```

**在爆炸事件中检查抗性**：
```java
// 物品在爆炸中的检查逻辑
boolean shouldDestroyItem(ItemStack stack, DamageSource source) {
    DamageResistant resistance = stack.get(DataComponents.DAMAGE_RESISTANT);
    if (resistance != null && resistance.isResistantTo(source)) {
        return false;  // 免疫此伤害 → 不销毁物品
    }
    return true;  // 正常销毁
}
```

### 6.5 持久化格式（NBT）

**Codec**：`DamageResistant.CODEC`（基于 `RegistryCodecs.homogeneousList(Registries.DAMAGE_TYPE)`）

```nbt
{
  types: [
    "#minecraft:is_explosion",   // 标签引用（以 # 开头）
    "#minecraft:is_fire",
    "minecraft:arrow"            // 单个伤害类型
  ]
}
```

| 字段 | 类型 | 默认值 | 说明 |
|-----|------|--------|------|
| `types` | `List<Holder<DamageType>>` | 必需 | 免疫的伤害类型标签/单个类型列表 |

**与旧版 NBT 的对应**：旧版 `Item.canBeHurtByExplosion()`、`Item.isFireResistant()` 等硬编码 boolean 方法控制物品是否被特定伤害破坏。新版通过 `DamageType` 标签列表灵活定义免疫范围。

**数据驱动配置示例**：

```json
{
  "components": {
    "minecraft:damage_resistant": {
      "types": [
        "#minecraft:is_explosion",
        "#minecraft:is_fire"
      ]
    }
  }
}
```

---

## 7. DEATH_PROTECTION — 死亡保护（不死图腾）

### 7.1 组件注册

```java
public static final DataComponentType<DeathProtection> DEATH_PROTECTION = register(
    "death_protection",
    b -> b.persistent(DeathProtection.CODEC)
          .networkSynchronized(DeathProtection.STREAM_CODEC)
          .cacheEncoding()
);
```

### 7.2 DeathProtection 值类型

```java
// 当持有者生命值归零（死亡）时触发的"复活效果"
// 原版不死图腾实现此机制
public record DeathProtection(List<ConsumeEffect> deathEffects) {
    
    // 原版不死图腾的配置：
    // 1. 清除所有状态效果
    // 2. 给予：回复 II (4:30)、防火 I (5:00)、吸收 I (0:40)
    public static final DeathProtection TOTEM_OF_UNDYING = new DeathProtection(List.of(
        new ClearAllStatusEffectsConsumeEffect(),
        new ApplyStatusEffectsConsumeEffect(List.of(
            new MobEffectInstance(MobEffects.REGENERATION, 900, 1),  // 回复 II, 45 秒
            new MobEffectInstance(MobEffects.ABSORPTION, 100, 1),   // 伤害吸收 I, 5 秒
            new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 800, 0)  // 防火, 40 秒
        ))
    ));
    
    public static final Codec<DeathProtection> CODEC = RecordCodecBuilder.create(
        i -> i.group(
            ConsumeEffect.CODEC.listOf()
                .optionalFieldOf("death_effects", List.of())
                .forGetter(DeathProtection::deathEffects)
        ).apply(i, DeathProtection::new)
    );
    
    // 执行死亡保护效果
    public void applyEffects(ItemStack stack, LivingEntity entity) {
        for (ConsumeEffect effect : this.deathEffects) {
            effect.apply(entity.level(), stack, entity);
        }
    }
}
```

### 7.3 工作原理

**不死图腾的触发流程**：
```
玩家/实体生命值 ≤ 0
         ↓
检查装备栏/主手/副手是否有 DEATH_PROTECTION 组件的物品
         ↓
┌─ 有匹配物品：──────────────────────────────┐
│  1. 强制将生命值设为 1（不会死亡）          │
│  2. 消耗该物品（从物品栏移除 1 个）          │
│  3. 播放特殊动画（不死图腾粒子 + 音效）       │
│  4. 执行 deathEffects 列表：                  │
│     ├─ ClearAllStatusEffects                 │
│     └─ ApplyStatusEffects（回复 + 防火 + 吸收）│
└────────────────────────────────────────────┘
         ↓
无匹配物品 → 正常死亡

```

### 7.4 代码示例

**创建一个"更强大的不死图腾"**：
```java
DeathProtection superTotem = new DeathProtection(List.of(
    // 1. 清除所有负面效果
    new ClearAllStatusEffectsConsumeEffect(),
    
    // 2. 强力回复（III 级，5 分钟）
    new ApplyStatusEffectsConsumeEffect(List.of(
        new MobEffectInstance(MobEffects.REGENERATION, 6000, 3),  // 回复 III, 5 分钟
        new MobEffectInstance(MobEffects.ABSORPTION, 6000, 4),   // 伤害吸收 V, 5 分钟
        new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 6000, 2),  // 抗性提升 III
        new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 6000, 0),
        new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 6000, 1),
        new MobEffectInstance(MobEffects.DAMAGE_BOOST, 6000, 1)
    ))
));

ItemStack superSaviour = new ItemStack(Items.TOTEM_OF_UNDYING);
superSaviour.set(DataComponents.DEATH_PROTECTION, superTotem);
superSaviour.set(DataComponents.CUSTOM_NAME,
    Component.literal("超级不死图腾").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
superSaviour.set(DataComponents.RARITY, Rarity.EPIC);
```

**游戏逻辑中的检查**：
```java
// LivingEntity 处理致命伤害时
boolean checkTotem(LivingEntity entity, DamageSource source) {
    for (ItemStack stack : entity.getHandSlots()) {  // 检查双手
        DeathProtection protection = stack.get(DataComponents.DEATH_PROTECTION);
        if (protection != null) {
            // 触发不死图腾机制
            entity.setHealth(1.0F);
            protection.applyEffects(stack, entity);
            
            // 消耗图腾
            if (entity instanceof Player player) {
                stack.shrink(1);
                player.awardStat(Stats.ITEM_USED.get(stack.getItem()));
            }
            
            // 播放动画 + 广播
            entity.level().broadcastEntityEvent(entity, (byte)35);
            return true;  // 已复活
        }
    }
    return false;  // 没有不死图腾 → 正常死亡
}
```

### 7.5 注意事项

- `DEATH_PROTECTION` **只对主手/副手物品生效**（原版检查 `getHandSlots()`）
- 触发后**物品会被消耗**（数量 -1）
- 效果动画是**硬编码的实体事件**（byte 35），不由组件控制
- 可以通过扩展 `ConsumeEffect` 自定义更多"复活后"效果

### 7.6 持久化格式（NBT）

**Codec**：`DeathProtection.CODEC`（`ConsumeEffect.CODEC.listOf()`）

```nbt
{
  death_effects: [
    { type: "minecraft:clear_all_effects" },
    {
      type: "minecraft:apply_effects",
      effects: [
        { id: "minecraft:regeneration", duration: 900, amplifier: 1 },
        { id: "minecraft:fire_resistance", duration: 800, amplifier: 0 },
        { id: "minecraft:absorption", duration: 100, amplifier: 1 }
      ]
    }
  ]
}
```

| 字段 | 类型 | 默认值 | 说明 |
|-----|------|--------|------|
| `death_effects` | `List<ConsumeEffect>` | 空列表 | 玩家生命归零后触发的效果列表 |

**与旧版 NBT 的对应**：旧版硬编码 `TotemOfUndyingItem` 为特殊物品类，`LivingEntity.checkTotemDeathProtection()` 中判断手持物品是否是 `Items.TOTEM_OF_UNDYING`。新版通过组件判断，任何物品都可以配置死亡保护效果。

**数据驱动配置示例**：

```json
{
  "components": {
    "minecraft:death_protection": {
      "death_effects": [
        { "type": "minecraft:clear_all_effects" },
        {
          "type": "minecraft:apply_effects",
          "effects": [
            { "id": "minecraft:regeneration", "duration": 6000, "amplifier": 3 },
            { "id": "minecraft:absorption", "duration": 6000, "amplifier": 4 }
          ]
        }
      ]
    }
  }
}
```

---

## 8. BLOCKS_ATTACKS — 格挡攻击（盾牌）

> 原版实现见 [BlocksAttacks.java](minecraft-sources/net/minecraft/world/item/component/BlocksAttacks.java)。值类型是一个包含 7 个字段、两个内部嵌套 record（`DamageReduction`、`ItemDamageFunction`）的复杂 record。

### 8.1 组件注册

```java
// 来自 DataComponents.java
public static final DataComponentType<BlocksAttacks> BLOCKS_ATTACKS = register(
    "blocks_attacks",
    b -> b.persistent(BlocksAttacks.CODEC)
          .networkSynchronized(BlocksAttacks.STREAM_CODEC)
          .cacheEncoding()
);
```

### 8.2 BlocksAttacks 值类型

```java
// 来自 BlocksAttacks.java
public record BlocksAttacks(
    float blockDelaySeconds,            // 格挡反应延迟（秒）
    float disableCooldownScale,         // 破盾冷却倍率（1.0 = 正常）
    List<DamageReduction> damageReductions,  // 多角度/多伤害类型减伤
    ItemDamageFunction itemDamage,      // 格挡时对盾牌本身造成的耐久消耗
    Optional<HolderSet<DamageType>> bypassedBy, // 能绕过此盾的伤害类型（黑名单）
    Optional<Holder<SoundEvent>> blockSound,    // 格挡成功音效
    Optional<Holder<SoundEvent>> disableSound   // 破盾音效
) {
    // ===== 内部：DamageReduction 嵌套 record =====
    public record DamageReduction(
        float horizontalBlockingAngle,          // 水平可格挡角度（度）；默认 90
        Optional<HolderSet<DamageType>> type,   // 仅对这些伤害类型生效；null = 所有
        float base,                             // 基础格挡伤害
        float factor                            // 格挡伤害随伤害值增加的系数
    ) {
        // 对一发攻击计算实际被格挡的伤害
        // 当角度超过 horizontalBlockingAngle 时返回 0（未挡到）
        public float resolve(DamageSource source, float dealtDamage, double angle) {
            if (angle > (float) (Math.PI / 180.0) * this.horizontalBlockingAngle) {
                return 0.0F;
            }
            return this.type.isPresent() && !this.type.get().contains(source.typeHolder())
                ? 0.0F
                : Mth.clamp(this.base + this.factor * dealtDamage, 0.0F, dealtDamage);
        }
    }

    // ===== 内部：ItemDamageFunction 嵌套 record =====
    public record ItemDamageFunction(
        float threshold,   // 伤害小于此阈值 → 盾牌不掉耐久
        float base,        // 基础伤害（固定消耗耐久）
        float factor       // 伤害值 * factor → 额外消耗耐久
    ) {
        public static final ItemDamageFunction DEFAULT =
            new ItemDamageFunction(1.0F, 0.0F, 1.0F);
        public int apply(float dealtDamage) {
            return dealtDamage < this.threshold
                ? 0
                : Mth.floor(this.base + this.factor * dealtDamage);
        }
    }

    // ===== 顶层：计算整次攻击被盾挡掉多少伤害 =====
    public float resolveBlockedDamage(DamageSource source, float dealtDamage, double angle) {
        float blocked = 0.0F;
        for (BlocksAttacks.DamageReduction r : this.damageReductions) {
            blocked += r.resolve(source, dealtDamage, angle);
        }
        return Mth.clamp(blocked, 0.0F, dealtDamage);
    }

    // ===== 对被格挡的盾牌扣耐久 =====
    public void hurtBlockingItem(
        Level level, ItemStack item, LivingEntity user,
        InteractionHand hand, float damage, int fixedDamage
    ) { /* 调用 itemDamage.apply(damage) → item.hurtAndBreak(...) */ }
}
```

### 8.3 原版盾牌的默认配置

原版 `Items.SHIELD` 在 `net/minecraft/item/Item.java` 的属性中写入以下 `BlocksAttacks`（相当于：正面 90° 全挡，破盾需要 5 秒，格挡时盾牌按伤害消耗耐久）：

```java
// 概念性还原（实际由原版 codec 的默认字段决定）
BlocksAttacks SHIELD_DEFAULT = new BlocksAttacks(
    0.0F,                          // blockDelaySeconds
    1.0F,                          // disableCooldownScale
    List.of(new BlocksAttacks.DamageReduction(
        90.0F, Optional.empty(), 0.0F, 1.0F  // 正面 90°、任何伤害类型、base=0、factor=1 → 完全格挡
    )),
    BlocksAttacks.ItemDamageFunction.DEFAULT,   // threshold=1, base=0, factor=1
    Optional.empty(),                           // bypassedBy = 空（无黑名单 → 任何伤害类型都可格挡）
    Optional.empty(),                           // 格挡音效（外部注册）
    Optional.empty()                            // 破盾音效
);
```

### 8.4 参数详解

| 顶层字段 | 类型 | 默认值 | 说明 |
|---------|------|--------|------|
| `blockDelaySeconds` | `float` | `0.0` | 举盾后需要多少秒才能真正格挡（0 = 瞬间） |
| `disableCooldownScale` | `float` | `1.0` | 被斧头破盾时的冷却倍率（越大冷却越久） |
| `damageReductions` | `List<DamageReduction>` | 单个 90° 全挡 rule | 按顺序叠加的"格挡规则"，支持角度、伤害类型、base/factor 减伤 |
| `itemDamage` | `ItemDamageFunction` | `(threshold=1, base=0, factor=1)` | 盾牌自身的耐久消耗公式 |
| `bypassedBy` | `Optional<HolderSet<DamageType>>` | 空 | **黑名单**：此标签中的伤害类型直接绕过此盾（例如 `#minecraft:bypasses_shield`） |
| `blockSound` / `disableSound` | `Optional<Holder<SoundEvent>>` | 空 | 格挡成功 / 破盾时播放的音效 |

`DamageReduction` 子规则字段：

| 字段 | 类型 | 默认值 | 说明 |
|-----|------|--------|------|
| `horizontalBlockingAngle` | `float`（度） | `90` | 仅正面 ±X° 范围内能挡 |
| `type` | `Optional<HolderSet<DamageType>>` | 空（= 所有类型） | 仅对这些伤害类型生效 |
| `base` / `factor` | `float` / `float` | `0` / `1` | 被格挡伤害 = clamp(`base + factor * dealt`, `0`, `dealt`) |

### 8.5 代码示例

**制作一个"木盾"**（只能挡 60%、角度更窄、不消耗耐久）：
```java
BlocksAttacks woodenShield = new BlocksAttacks(
    0.1F,                 // 举盾 0.1s 后才能格挡
    2.0F,                 // 被斧头破盾后冷却 2 倍
    List.of(new BlocksAttacks.DamageReduction(
        60.0F,             // 仅正面 60°（比原版窄）
        Optional.empty(),
        0.0F, 0.6F        // 每次格挡 60% 伤害（40% 仍会打到玩家）
    )),
    new BlocksAttacks.ItemDamageFunction(
        0.0F, 0.0F, 0.0F  // 从不消耗耐久（木盾是消耗品概念，耐久写在 MAX_DAMAGE 里）
    ),
    Optional.empty(),
    Optional.empty(),
    Optional.empty()
);

ItemStack woodShield = new ItemStack(Items.SHIELD);
woodShield.set(DataComponents.BLOCKS_ATTACKS, woodenShield);
woodShield.set(DataComponents.MAX_DAMAGE, 80);
```

**制作一个"反魔法盾"**（只格挡魔法/女巫伤害类型，正面 180°）：
```java
HolderSet<DamageType> magicTypes = BuiltInRegistries.DAMAGE_TYPE
    .getOrCreateTag(DamageTypeTags.WITCH_RESISTANT_TO);

BlocksAttacks magicShield = new BlocksAttacks(
    0.0F, 1.0F,
    List.of(new BlocksAttacks.DamageReduction(
        180.0F, Optional.of(magicTypes), 0.0F, 1.0F
    )),
    BlocksAttacks.ItemDamageFunction.DEFAULT,
    Optional.empty(),
    Optional.empty(), Optional.empty()
);
```

### 8.6 持久化格式（JSON）

```json
{
  "block_delay_seconds": 0.0,
  "disable_cooldown_scale": 1.0,
  "damage_reductions": [
    {
      "horizontal_blocking_angle": 90.0,
      "type": ["#minecraft:is_lightning"],   // 也可省略（表示任何类型）
      "base": 0.0,
      "factor": 1.0
    }
  ],
  "item_damage": { "threshold": 1.0, "base": 0.0, "factor": 1.0 },
  "bypassed_by": ["#minecraft:bypasses_shield"],
  "block_sound": "minecraft:item.shield.block",
  "disabled_sound": "minecraft:item.shield.break"
}
```

| 字段 | 类型 | 默认值 | 说明 |
|-----|------|--------|------|
| `block_delay_seconds` | `float` | `0.0` | — |
| `disable_cooldown_scale` | `float` | `1.0` | — |
| `damage_reductions` | `List<DamageReduction>` | 1 条（90°, 0, 1） | — |
| `item_damage` | `ItemDamageFunction` | `(1, 0, 1)` | — |
| `bypassed_by` | `HolderSet<DamageType>` | 空 | 能直接绕过此盾的伤害类型 |
| `block_sound` / `disabled_sound` | `SoundEvent` | 空 | 格挡/破盾音效 |

---

## 9. ATTACK_RANGE — 攻击范围

> 原版实现见 [AttackRange.java](minecraft-sources/net/minecraft/world/item/component/AttackRange.java)。值类型是 6 字段 record：区分生存/创造模式的"最小-最大攻击距离"，并支持"碰撞盒膨胀"与"怪物因子"。

### 9.1 组件注册

```java
// 来自 DataComponents.java
public static final DataComponentType<AttackRange> ATTACK_RANGE = register(
    "attack_range",
    b -> b.persistent(AttackRange.CODEC)
          .networkSynchronized(AttackRange.STREAM_CODEC)
          .cacheEncoding()
);
```

### 9.2 AttackRange 值类型

```java
// 来自 AttackRange.java
public record AttackRange(
    float minReach,             // 生存模式最小命中距离
    float maxReach,             // 生存模式最大命中距离
    float minCreativeReach,     // 创造模式最小命中距离
    float maxCreativeReach,     // 创造模式最大命中距离
    float hitboxMargin,         // 目标碰撞盒的膨胀量（默认 0.3）
    float mobFactor             // 怪物持有时的攻击距离倍率（默认 1.0）
) {
    // 用于物品没有该组件时，从实体属性推算默认值
    public static AttackRange defaultFor(LivingEntity entity) {
        float range = (float)entity.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE);
        return new AttackRange(0.0F, range, 0.0F, range, 0.0F, 1.0F);
    }

    // 根据实体类型取"实际生效"范围
    public float effectiveMaxRange(Entity entity) {
        if (entity instanceof Player player)
            return player.isCreative() ? this.maxCreativeReach : this.maxReach;
        return this.maxReach * this.mobFactor;
    }

    // 综合判定 attacker 能否打到 location
    public boolean isInRange(LivingEntity attacker, AABB boundingBox, double extraBuffer) {
        double distance = Math.sqrt(boundingBox.distanceToSqr(attacker.getEyePosition()));
        double minR = this.effectiveMinRange(attacker) - this.hitboxMargin - extraBuffer;
        double maxR = this.effectiveMaxRange(attacker) + this.hitboxMargin + extraBuffer;
        return distance >= minR && distance <= maxR;
    }
}
```

### 9.3 字段说明

| 字段 | 类型 | 默认值 | 说明 |
|-----|------|--------|------|
| `minReach` / `maxReach` | `float` | `0.0` / `3.0` | 生存模式的近战距离（方块） |
| `minCreativeReach` / `maxCreativeReach` | `float` | `0.0` / `5.0` | 创造模式的近战距离 |
| `hitboxMargin` | `float` | `0.3` | 命中盒膨胀量：目标比视觉大 0.3，更易命中 |
| `mobFactor` | `float` | `1.0` | 怪物手持该物品时，攻击距离按此倍率放大 |

### 9.4 代码示例

**制作一把"长矛"**（正面范围 6 格、hitbox 更宽容）：
```java
AttackRange spearRange = new AttackRange(
    0.0F, 6.0F,    // 生存：0 ~ 6 格（比 3 格剑远一倍）
    0.0F, 8.0F,    // 创造：0 ~ 8 格
    0.5F,          // hitbox 膨胀 0.5 → 容错更大
    1.2F           // 怪物持矛：距离再 ×1.2
);

ItemStack spear = new ItemStack(Items.IRON_SWORD);
spear.set(DataComponents.ATTACK_RANGE, spearRange);
spear.set(DataComponents.WEAPON, new Weapon(8, 0.9F));
```

**制作"毒匕首"**（攻击距离短、命中严格、不适合怪物）：
```java
AttackRange daggerRange = new AttackRange(
    0.0F, 1.8F,    // 生存：仅 1.8 格
    0.0F, 2.5F,    // 创造：2.5 格
    0.1F,          // hitbox 小 → 需要瞄准
    0.6F           // 怪物几乎拿它打不到你
);
```

**原版攻击距离判定**：
```java
// 实际由 ServerGamePacketListenerImpl / PlayerInteractionManager 等调用
boolean canAttack(LivingEntity attacker, Entity target, ItemStack weapon) {
    AttackRange r = weapon.getOrDefault(
        DataComponents.ATTACK_RANGE,
        AttackRange.defaultFor(attacker)
    );
    return r.isInRange(attacker, target.getBoundingBox(), 0.0);
}
```

### 9.5 持久化格式（JSON）

```json
{
  "components": {
    "minecraft:attack_range": {
      "min_reach": 0.0,
      "max_reach": 6.0,
      "min_creative_reach": 0.0,
      "max_creative_reach": 8.0,
      "hitbox_margin": 0.5,
      "mob_factor": 1.2
    }
  }
}
```

| 字段 | 类型 | 默认值 | 说明 |
|-----|------|--------|------|
| `min_reach` / `max_reach` | `float` | `0.0` / `3.0` | 生存模式距离 |
| `min_creative_reach` / `max_creative_reach` | `float` | `0.0` / `5.0` | 创造模式距离 |
| `hitbox_margin` | `float` | `0.3` | 命中盒膨胀 |
| `mob_factor` | `float` | `1.0` | 怪物倍率 |

---

## 10. 战斗系统综合示例

### 10.1 打造一把"终极武器"

```java
ItemStack createUltimateWeapon() {
    ItemStack stack = new ItemStack(Items.NETHERITE_AXE);
    
    // === 基础属性 ===
    stack.set(DataComponents.MAX_STACK_SIZE, 1);
    stack.set(DataComponents.MAX_DAMAGE, 5000);
    stack.set(DataComponents.RARITY, Rarity.EPIC);
    stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
    
    // === 武器属性（同时是工具和武器）===
    stack.set(DataComponents.WEAPON, new Weapon(15, 5.0F));
        // 15 点伤害 + 5 秒破盾时间（更久）
    
    stack.set(DataComponents.TOOL, new Tool(
        List.of(
            Tool.Rule.minesAndDrops(BlockTags.MINEABLE_WITH_AXE, 20.0F),
            Tool.Rule.minesAndDrops(BlockTags.MINEABLE_WITH_PICKAXE, 15.0F)
        ),
        1.0F,  // 默认速度
        2,     // 每次破坏扣 2 耐久（贵的工具）
        true
    ));
    
    // === 属性修饰器（攻击力 + 攻击速度 + 攻击范围）===
    stack.set(DataComponents.ATTRIBUTE_MODIFIERS,
        ItemAttributeModifiers.builder()
            .add(Attributes.ATTACK_DAMAGE,
                 new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID,
                    13.0, AttributeModifier.Operation.ADD_VALUE),
                 EquipmentSlotGroup.MAINHAND)
            .add(Attributes.ATTACK_SPEED,
                 new AttributeModifier(Item.BASE_ATTACK_SPEED_ID,
                    -2.0, AttributeModifier.Operation.ADD_VALUE),
                 EquipmentSlotGroup.MAINHAND)
            .add(Attributes.ATTACK_KNOCKBACK,
                 new AttributeModifier(new Identifier("mymod", "extra_knockback"),
                    2.0, AttributeModifier.Operation.ADD_VALUE),
                 EquipmentSlotGroup.MAINHAND)
            .build());
    
    // === 攻击范围 ===
    // ⚠️ ATTACK_RANGE 不能直接设置为 float；其值类型是 6 字段 AttackRange record
    stack.set(DataComponents.ATTACK_RANGE,
        new AttackRange(
            0.0F, 4.5F,     // min/max reach
            0.0F, 4.5F,     // min/max creative reach
            0.3F,              // hitbox margin
            1.0F                // mob factor
        ));
    
    // === 动能武器（挥击速度影响伤害）===
    // ⚠️ KINETIC_WEAPON 不能直接设置为 Unit；其值类型是完整的 KineticWeapon record
    stack.set(DataComponents.KINETIC_WEAPON, new KineticWeapon(
        10,     // contactCooldownTicks
        0,       // delayTicks
        java.util.Optional.empty(),  // knockbackConditions（注意：原版字段为 dismountConditions、knockback 等 Condition 嵌套类型）
        java.util.Optional.empty(),  // damageConditions
        0.0F,   // forwardMovement
        1.0F,    // damageMultiplier
        java.util.Optional.empty(),  // sound
        java.util.Optional.empty()   // hitSound
    ));
    
    // === 附魔 ===
    ItemEnchantments.Mutable enchants = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
    enchants.set(Enchantments.SHARPNESS, 5);
    enchants.set(Enchantments.FIRE_ASPECT, 2);
    enchants.set(Enchantments.UNBREAKING, 3);
    enchants.set(Enchantments.MENDING, 1);
    stack.set(DataComponents.ENCHANTMENTS, enchants.toImmutable());
    
    // === 不可破坏（配合耐久附魔）===
    stack.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
    
    // === 名称与描述 ===
    stack.set(DataComponents.CUSTOM_NAME,
        Component.literal("★ 黎明之斧 ★")
            .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
            .withStyle(style -> style.withItalic(false)));
    
    stack.set(DataComponents.LORE, new ItemLore(List.of(
        Component.literal(""),
        Component.literal("破晓之时，光芒万丈。").withStyle(ChatFormatting.GRAY),
        Component.literal("此斧所及之处，无物不破。").withStyle(ChatFormatting.GRAY),
        Component.literal(""),
        Component.literal("攻击力 +15").withStyle(ChatFormatting.DARK_GREEN),
        Component.literal("攻击速度 -2.0").withStyle(ChatFormatting.RED),
        Component.literal("攻击距离 +1.5 格").withStyle(ChatFormatting.DARK_GREEN),
        Component.literal("破盾时间 +5 秒").withStyle(ChatFormatting.DARK_GREEN),
        Component.literal("不毁于火焰与爆炸。").withStyle(ChatFormatting.GOLD)
    )));
    
    // === 额外抗性（物品自身抗爆炸）===
    stack.set(DataComponents.DAMAGE_RESISTANT, new DamageResistant(
        HolderSet.direct(BuiltInRegistries.DAMAGE_TYPE.getOrCreateTag(
            DamageTypeTags.IS_EXPLOSION
        ))
    ));
    stack.set(DataComponents.FIRE_RESISTANT, Unit.INSTANCE);
    
    return stack;
}
```

### 10.2 战斗系统组件依赖关系图

```
┌─────────────────────────────────────────────────────────────────────┐
│                        物品攻击流程总览                                │
├─────────────────────────────────────────────────────────────────────┤
│                                                                     │
│  玩家点击攻击 → 读取手持物品                                          │
│         │                                                            │
│         ├── 检查 MINIMUM_ATTACK_CHARGE — 蓄力是否满足？               │
│         │                                                            │
│         ├── 计算 ATTACK_RANGE — 目标是否在攻击距离内？                 │
│         │                                                            │
│         ├── 读取 ATTRIBUTE_MODIFIERS — 获取最终攻击力/攻速              │
│         │                                                            │
│         ├── 读取 WEAPON — 基础伤害 + 破盾时间                          │
│         │                                                            │
│         ├── 读取 KINETIC_WEAPON — 速度是否影响伤害？                    │
│         │                                                            │
│         ├── 读取 PIERCING_WEAPON — 一次攻击穿透多少目标？                │
│         │                                                            │
│         └── 计算最终伤害 = 基础 × 攻速 × 附魔 × 暴击 × 动能加成           │
│                                                                     │
├─────────────────────────────────────────────────────────────────────┤
│                                                                     │
│  目标受到攻击 → 读取目标装备                                          │
│         │                                                            │
│         ├── 检查 BLOCKS_ATTACKS — 盾牌能否格挡此类型伤害？              │
│         │    └─ 若可格挡 → 伤害减少 × damageReduction                 │
│         │                                                            │
│         ├── 检查 DAMAGE_RESISTANT — 目标装备对该伤害是否免疫？          │
│         │                                                            │
│         ├── 检查 DEATH_PROTECTION — 若致命伤是否有不死图腾？            │
│         │    └─ 若有 → 复活 + 应用 deathEffects                       │
│         │                                                            │
│         └── 读取 ATTRIBUTE_MODIFIERS — 目标护甲/抗性影响最终伤害         │
│                                                                     │
└─────────────────────────────────────────────────────────────────────┘
```

---

## 11. 与旧版系统的对比

| 旧版机制（1.20） | 新版组件（1.21+） | 改进点 |
|-----------------|-------------------|--------|
| CrossbowItem.hardcoded | `PIERCING_WEAPON` | 任何物品都可设置穿透（不需继承 CrossbowItem） |
| TridentItem 动能公式 | `KINETIC_WEAPON` | 任何物品都可使用动能公式（不需继承 TridentItem）|
| ShieldItem.canBlock() | `BLOCKS_ATTACKS` | 任何物品都能格挡（不需继承 ShieldItem）|
| Player.getAttackRange() | `ATTACK_RANGE` | 可按物品自定义攻击距离 |
| TotemItem.checkTotem() | `DEATH_PROTECTION` | 任何物品都可提供死亡保护（无需是 TotemItem） |
| 硬编码的弩蓄力检查 | `MINIMUM_ATTACK_CHARGE` | 可配置的蓄力百分比 |

> **核心改进**：在 1.21 之前，实现"自定义盾牌"需要继承 `ShieldItem`，实现"自定义弩"需要继承 `CrossbowItem`，但一个物品不能同时继承多个父类。使用组件系统后，**一个物品可以同时具有所有这些属性**——例如一把既是盾牌又是动能武器且自带死亡保护的"神之盾"。
