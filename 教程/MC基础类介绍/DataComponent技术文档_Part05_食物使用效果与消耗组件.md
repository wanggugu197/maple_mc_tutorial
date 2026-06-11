# DataComponent 数据组件系统 — Part 05：食物、使用效果与消耗组件

> **适用版本**: NeoForge 26.1.x / Minecraft 1.21.x  
> **参考源码位置**:  
> - 组件注册：[DataComponents.java](minecraft-sources/net/minecraft/core/component/DataComponents.java)  
> - 值类型：[FoodProperties.java](minecraft-sources/net/minecraft/world/item/component/FoodProperties.java)、[UseEffects.java](minecraft-sources/net/minecraft/world/item/component/UseEffects.java)、[UseCooldown.java](minecraft-sources/net/minecraft/world/item/component/UseCooldown.java)、[Consumable.java](minecraft-sources/net/minecraft/world/item/component/Consumable.java)、[UseRemainder.java](minecraft-sources/net/minecraft/world/item/component/UseRemainder.java)、[ConsumableListener.java](minecraft-sources/net/minecraft/world/item/component/ConsumableListener.java)  
> - 🔷 **NeoForge 扩展**：模组端可扩展 ConsumableListener 实现自定义消耗效果

---

## 目录

1. [概述](#1-概述)
2. [FOOD — 食物属性](#2-food--食物属性)
3. [USE_EFFECTS — 使用行为参数](#3-use_effects--使用行为参数)
4. [USE_COOLDOWN — 使用冷却](#4-use_cooldown--使用冷却)
5. [CONSUMABLE — 可消耗物品标记](#5-consumable--可消耗物品标记)
6. [USE_REMAINDER — 使用后剩余物品](#6-use_remainder--使用后剩余物品)
7. [CONSUMABLE_LISTENER — 消耗监听器](#7-consumable_listener--消耗监听器)
8. [综合示例：自定义药水与魔法食物](#8-综合示例自定义药水与魔法食物)

---

## 1. 概述

本章节介绍与**物品使用**相关的组件。这些组件定义了：
- 物品**能否被使用**（`CONSUMABLE`）
- **如何被使用**（`USE_EFFECTS` — 速度、动画、振动）
- **使用时产生的效果**（`FOOD` — 饥饿值、药水效果）
- **使用后的后果**（`USE_COOLDOWN` — 冷却，`USE_REMAINDER` — 剩余物品）

| 组件 | 值类型 | 默认值（基础原型） | 功能 | 源码位置 |
|-----|--------|-------------------|------|---------|
| `FOOD` | `FoodProperties` (record) | null | 食物属性（饱和度、食用时间、药水效果） | [DataComponents.java:167](minecraft-sources/net/minecraft/core/component/DataComponents.java#L167-L167) |
| `USE_EFFECTS` | `UseEffects` (record) | `UseEffects.DEFAULT` | 使用时的行为参数（速度、冲刺、振动） | [DataComponents.java:119](minecraft-sources/net/minecraft/core/component/DataComponents.java#L119-L119) |
| `USE_COOLDOWN` | `UseCooldown` (record) | null | 使用后的冷却时间（如末影珍珠、盾牌） | [DataComponents.java:176](minecraft-sources/net/minecraft/core/component/DataComponents.java#L176-L176) |
| `CONSUMABLE` | `Consumable` (record) | null | 标记物品为"可消耗"（可右键使用） | [DataComponents.java:170](minecraft-sources/net/minecraft/core/component/DataComponents.java#L170-L170) |
| `USE_REMAINDER` | `UseRemainder`（⚠️ **不是 `ItemStack`**） | null | 使用/消耗后剩余的物品（如蜂蜜瓶→玻璃瓶） | [DataComponents.java:173](minecraft-sources/net/minecraft/core/component/DataComponents.java#L173-L173) |
|（⚠️ 没有 `CONSUMABLE_LISTENER` 组件） | — | — | 见下方"ConsumableListener 是接口，不是组件"一节 | — |

---

## 2. FOOD — 食物属性

### 2.1 组件注册

```java
public static final DataComponentType<FoodProperties> FOOD = register(
    "food",
    b -> b.persistent(FoodProperties.CODEC)
          .networkSynchronized(FoodProperties.STREAM_CODEC)
          .cacheEncoding()
);
```

### 2.2 FoodProperties 值类型

```java
public record FoodProperties(
    int nutrition,                  // 食物恢复的饥饿值（1 = 半格鸡腿）
    float saturation,               // 食物的"饱食度加成"
    boolean canAlwaysEat,           // 即使饱腹也可食用（如金苹果、蛋糕）
    float eatSeconds,               // 食用耗时（秒）
    Optional<ItemStack> usingConvertsTo,  // 使用后转换为的物品
    List<FoodEffect> effects        // 食用时施加的药水效果
) {
    // 默认值（用于 Codec 的 optionalFieldOf）
    private static final float DEFAULT_EAT_SECONDS = 1.6F;  // 大多数食物
    
    // 便捷 Builder
    public static class Builder {
        private int nutrition;
        private float saturation;
        private boolean canAlwaysEat;
        private float eatSeconds = DEFAULT_EAT_SECONDS;
        private Optional<ItemStack> usingConvertsTo = Optional.empty();
        private final List<FoodEffect> effects = new ArrayList<>();
        
        public Builder nutrition(int nutrition) { this.nutrition = nutrition; return this; }
        public Builder saturation(float saturation) { this.saturation = saturation; return this; }
        public Builder alwaysEdible() { this.canAlwaysEat = true; return this; }
        public Builder fast() { this.eatSeconds = 0.8F; return this; }  // 快速食物
        public Builder effect(MobEffectInstance effect, float probability) {
            this.effects.add(new FoodEffect(effect, probability));
            return this;
        }
        public Builder usingConvertsTo(ItemStack stack) {
            this.usingConvertsTo = Optional.of(stack); return this;
        }
        public FoodProperties build() { ... }
    }
    
    // --- 药水效果条目 ---
    public record FoodEffect(MobEffectInstance effect, float probability) {
        public static final Codec<FoodEffect> CODEC = ...;
    }
    
    public static final Codec<FoodProperties> CODEC = RecordCodecBuilder.create(
        i -> i.group(
            Codec.INT.fieldOf("nutrition").forGetter(FoodProperties::nutrition),
            Codec.FLOAT.fieldOf("saturation").forGetter(FoodProperties::saturation),
            Codec.BOOL.optionalFieldOf("can_always_eat", false).forGetter(FoodProperties::canAlwaysEat),
            Codec.FLOAT.optionalFieldOf("eat_seconds", DEFAULT_EAT_SECONDS).forGetter(FoodProperties::eatSeconds),
            ItemStack.CODEC.optionalFieldOf("using_converts_to").forGetter(FoodProperties::usingConvertsTo),
            FoodEffect.CODEC.listOf().optionalFieldOf("effects", List.of()).forGetter(FoodProperties::effects)
        ).apply(i, FoodProperties::new)
    );
}
```

### 2.3 参数详解

| 字段 | 类型 | 默认值 | 说明 |
|-----|------|--------|------|
| `nutrition` | `int` | 必需 | 恢复的饥饿值。1 = ½ 鸡腿图标 |
| `saturation` | `float` | 必需 | 饱食度（不直接显示为图标，影响"不饿的持续时间"） |
| `canAlwaysEat` | `boolean` | `false` | 即使饱腹也可食用（如金苹果、蜂蜜瓶） |
| `eatSeconds` | `float` | `1.6F` | 食用所需时间（1.6 秒 ≈ 32 tick，默认） |
| `usingConvertsTo` | `Optional<ItemStack>` | 空 | 食用完成后替换为这个物品（如牛奶桶→空桶） |
| `effects` | `List<FoodEffect>` | 空 | 概率性施加的药水效果 |

### 2.4 原版典型食物配置

| 食物 | nutrition | saturation | eatSeconds | canAlwaysEat | 特殊 |
|-----|-----------|-----------|------------|-------------|------|
| 苹果 | 4 | 2.4 | 1.6 | false | |
| 面包 | 5 | 6.0 | 1.6 | false | |
| 牛排 | 8 | 12.8 | 1.6 | false | |
| 金苹果 | 4 | 9.6 | 1.6 | **true** | 给予 生命回复 II + 伤害吸收 |
| 附魔金苹果 | 4 | 9.6 | 1.6 | **true** | 给予 生命回复 II + 抗性提升 + 防火 |
| 生牛肉 | 3 | 1.8 | 1.6 | false | |
| 熟猪排 | 8 | 12.8 | 1.6 | false | |
| 曲奇 | 2 | 0.4 | 1.6 | false | |
| 甜浆果 | 2 | 1.2 | **0.8** | false | **快速食物** |
| 腐肉 | 4 | 0.8 | 1.6 | false | 80% 概率饥饿 30 秒 |
| 牛奶桶 | 0 | 0 | 1.6 | **true** | 清除所有状态效果，转换为空桶 |
| 可疑的炖菜 | 6 | 7.2 | **0.8** | false | 根据花的种类给予不同效果 |

### 2.5 代码示例

**使用 Builder 定义自定义食物**：
```java
FoodProperties magicPie = new FoodProperties.Builder()
    .nutrition(10)                // 恢复 5 个鸡腿
    .saturation(15.0F)            // 很高的饱食度
    .eatSeconds(2.0F)             // 需要 2 秒吃完
    .alwaysEdible()               // 即使饱腹也可以吃
    .effect(
        new MobEffectInstance(MobEffects.REGENERATION, 100, 2),  // 回复 II, 5 秒
        1.0F  // 100% 概率
    )
    .effect(
        new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 1),  // 力量 I, 10 秒
        1.0F
    )
    .effect(
        new MobEffectInstance(MobEffects.NIGHT_VISION, 600, 0),  // 夜视, 30 秒
        0.5F  // 50% 概率
    )
    .build();

// 设置到物品
public static final Item MAGIC_PIE = new Item(new Item.Properties()
    .component(DataComponents.FOOD, magicPie)
    .component(DataComponents.MAX_STACK_SIZE, 16)
    .component(DataComponents.RARITY, Rarity.RARE)
);
```

**有"使用后转换"的食物**（如蜂蜜瓶）：
```java
FoodProperties honeyBottle = new FoodProperties.Builder()
    .nutrition(6)
    .saturation(1.2F)
    .alwaysEdible()
    .usingConvertsTo(new ItemStack(Items.GLASS_BOTTLE))  // 喝完变空瓶
    .effect(new MobEffectInstance(MobEffects.POISON, 60, 0), 1.0F)  // 中毒 III
    .build();
```

**游戏逻辑中使用 FOOD**：
```java
// 玩家使用食物的核心逻辑
ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
    FoodProperties food = stack.get(DataComponents.FOOD);
    if (food == null) return stack;
    
    // 1. 饥饿恢复
    if (entity instanceof Player player) {
        player.getFoodData().eat(food.nutrition(), food.saturation());
    }
    
    // 2. 应用药水效果（按概率）
    for (FoodProperties.FoodEffect effect : food.effects()) {
        if (!level.isClientSide && level.random.nextFloat() < effect.probability()) {
            entity.addEffect(effect.effect());
        }
    }
    
    // 3. 物品消耗 + 转换
    stack.consume(1, entity);
    
    // 4. 使用后转换（如牛奶桶 → 空桶）
    if (food.usingConvertsTo().isPresent()) {
        return food.usingConvertsTo().get().copy();
    }
    
    return stack;
}
```

### 2.6 持久化格式（NBT）

**Codec**：`FoodProperties.CODEC`

```nbt
{
  nutrition: 4,
  saturation: 1.2f,
  can_always_eat: true,
  eat_seconds: 1.6f,
  using_converts_to: {         // 可选，物品栈
    id: "minecraft:glass_bottle",
    count: 1
  },
  effects: [                    // 药水效果列表
    {
      effect: {
        id: "minecraft:regeneration",
        duration: 100,
        amplifier: 1
      },
      probability: 1.0f
    }
  ]
}
```

| 字段 | 类型 | 默认值 | 说明 |
|-----|------|--------|------|
| `nutrition` | `int` | 必需 | 恢复的饥饿值（1 = 半格鸡腿） |
| `saturation` | `float` | 必需 | 饱食度加成（不显示图标，影响"不饿的持续时间"） |
| `can_always_eat` | `boolean` | `false` | 即使饱腹也可食用（如金苹果、蜂蜜瓶） |
| `eat_seconds` | `float` | `1.6f` | 食用所需时间（秒） |
| `using_converts_to` | `ItemStack` | 空 | 食用完成后替换为此物品（如牛奶桶→空桶） |
| `effects` | `List<FoodEffect>` | 空 | 概率性施加的药水效果列表 |

**与旧版 NBT 的对应**：旧版通过硬编码 `Item.FOOD` 或 `Item.getFoodProperties()` 返回 `FoodComponent` 对象，食物属性直接写死在物品类代码中。现在通过 NBT 组件动态配置，无需继承 `Item` 子类即可实现自定义食物。

**数据驱动配置示例**：

```json
{
  "components": {
    "minecraft:food": {
      "nutrition": 6,
      "saturation": 2.4,
      "can_always_eat": true,
      "eat_seconds": 1.2,
      "effects": [
        {
          "effect": {
            "id": "minecraft:regeneration",
            "duration": 100,
            "amplifier": 1
          },
          "probability": 1.0
        },
        {
          "effect": {
            "id": "minecraft:fire_resistance",
            "duration": 600,
            "amplifier": 0
          },
          "probability": 0.5
        }
      ]
    },
    "minecraft:consumable": {}
  }
}
```

---

## 3. USE_EFFECTS — 使用行为参数

### 3.1 组件注册

```java
public static final DataComponentType<UseEffects> USE_EFFECTS = register(
    "use_effects",
    b -> b.persistent(UseEffects.CODEC)
          .networkSynchronized(UseEffects.STREAM_CODEC)
          .cacheEncoding()
);
```

### 3.2 UseEffects 值类型

```java
public record UseEffects(
    boolean canSprint,           // 使用时是否可以冲刺（默认 false）
    boolean interactVibrations,  // 是否产生"使用中"的振动事件（默认 true）
    float speedMultiplier        // 使用时的移动速度倍率（默认 0.2 = 只能慢慢走）
) {
    public static final UseEffects DEFAULT =
        new UseEffects(false, true, 0.2F);
    
    public static final Codec<UseEffects> CODEC = RecordCodecBuilder.create(
        i -> i.group(
            Codec.BOOL.optionalFieldOf("can_sprint", false)
                .forGetter(UseEffects::canSprint),
            Codec.BOOL.optionalFieldOf("interact_vibrations", true)
                .forGetter(UseEffects::interactVibrations),
            Codec.floatRange(0.0F, 1.0F).optionalFieldOf("speed_multiplier", 0.2F)
                .forGetter(UseEffects::speedMultiplier)
        ).apply(i, UseEffects::new)
    );
}
```

### 3.3 参数详解

| 字段 | 类型 | 默认值 | 说明 |
|-----|------|--------|------|
| `canSprint` | `boolean` | `false` | 使用物品时是否允许冲刺。弓 = false（拉弓时不能冲刺），钓鱼竿 = true |
| `interactVibrations` | `boolean` | `true` | 是否产生振动（影响潜影贝、监听器的探测） |
| `speedMultiplier` | `float` | `0.2F` | 使用时的移动速度倍率（0.0 = 完全不能移动，1.0 = 正常速度） |

### 3.4 典型应用场景

| 物品 | canSprint | interactVibrations | speedMultiplier | 说明 |
|-----|-----------|-------------------|-----------------|------|
| 弓 | false | true | 0.2 | 拉弓时速度极慢，不能冲刺 |
| 食物 | false | true | 0.2 | 吃食物时速度慢 |
| 药水 | false | true | 0.2 | 喝药水时速度慢 |
| 盾牌 | **true** | true | **0.5** | 持盾时可以冲刺（慢速） |
| 三叉戟 | **true** | true | **1.0** | 三叉戟蓄力时可正常移动 |
| 望远镜 | **true** | true | **1.0** | 望眼镜不影响移动 |

> **COMMON_ITEM_COMPONENTS 中设置了 `USE_EFFECTS = DEFAULT`**，即所有物品默认 `canSprint=false, speed=0.2`。需要不同行为的物品必须显式覆盖。

### 3.5 代码示例

**盾牌的使用效果**：
```java
UseEffects shieldUse = new UseEffects(
    true,    // 允许冲刺（虽慢但可移动）
    true,    // 产生振动
    0.5F     // 50% 正常速度
);
```

**望远镜**（几乎不影响移动）：
```java
UseEffects spyglassUse = new UseEffects(
    true,    // 允许冲刺
    true,    // 产生振动
    1.0F     // 100% 速度（不减速）
);
```

**游戏逻辑中应用速度限制**：
```java
// 玩家使用物品时的速度修改
void modifyPlayerSpeed(Player player) {
    if (player.isUsingItem()) {
        UseEffects use = player.getUseItem().getOrDefault(
            DataComponents.USE_EFFECTS, UseEffects.DEFAULT);
        
        // 限制速度
        if (!use.canSprint()) {
            player.setSprinting(false);  // 禁止冲刺
        }
        
        // 速度倍率（影响 moveSpeed）
        player.getAbilities().walkingSpeed *= use.speedMultiplier();
    }
}
```

### 3.6 持久化格式（NBT）

**Codec**：`UseEffects.CODEC`

```nbt
{
  can_sprint: false,
  interact_vibrations: true,
  speed_multiplier: 0.2f
}
```

| 字段 | 类型 | 默认值 | 说明 |
|-----|------|--------|------|
| `can_sprint` | `boolean` | `false` | 使用物品时是否允许冲刺 |
| `interact_vibrations` | `boolean` | `true` | 是否产生"使用中"的振动事件（影响潜影贝、监听器探测） |
| `speed_multiplier` | `float`（0.0~1.0） | `0.2f` | 使用时的移动速度倍率 |

**与旧版 NBT 的对应**：旧版通过 `Item.getUseAnimation()` 返回 `UseAnim` 枚举（`NONE`/`BLOCK`/`BOW`/`SPEAR`/`CROSSBOW`/`SPYGLASS`/`TOOT_HORN`/`BRUSH`）决定使用行为，速度限制硬编码在 `LivingEntity.updateUsingItem()` 中。新版通过组件字段细粒度控制。

**数据驱动配置示例**：

```json
{
  "components": {
    "minecraft:use_effects": {
      "can_sprint": true,
      "interact_vibrations": true,
      "speed_multiplier": 1.0
    }
  }
}
```

---

## 4. USE_COOLDOWN — 使用冷却

### 4.1 组件注册

```java
public static final DataComponentType<UseCooldown> USE_COOLDOWN = register(
    "use_cooldown",
    b -> b.persistent(UseCooldown.CODEC)
          .networkSynchronized(UseCooldown.STREAM_CODEC)
          .cacheEncoding()
);
```

### 4.2 UseCooldown 值类型

```java
public record UseCooldown(
    float seconds,                 // 冷却时间（秒）
    Optional<Identifier> cooldownGroup  // 冷却组 ID（同组物品共享冷却）
) {
    public UseCooldown(float seconds) {
        this(seconds, Optional.empty());  // 无冷却组
    }
    
    public int ticks() {
        return (int)(this.seconds * 20.0F);  // 秒 → tick（1秒=20tick）
    }
    
    // 在物品使用完成后应用冷却
    public void apply(ItemStack stack, LivingEntity user) {
        if (user instanceof Player player) {
            player.getCooldowns().addCooldown(stack, this.ticks());
        }
    }
    
    public static final Codec<UseCooldown> CODEC = RecordCodecBuilder.create(
        i -> i.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("seconds").forGetter(UseCooldown::seconds),
            Identifier.CODEC.optionalFieldOf("cooldown_group").forGetter(UseCooldown::cooldownGroup)
        ).apply(i, UseCooldown::new)
    );
}
```

### 4.3 参数详解

| 字段 | 类型 | 说明 |
|-----|------|------|
| `seconds` | `float` | 冷却持续时间（秒）。最小值 > 0 |
| `cooldownGroup` | `Optional<Identifier>` | 冷却组 ID。同一组的物品**共享冷却**（使用一个物品会触发整个组的冷却） |

### 4.4 原版应用

| 物品 | seconds | cooldownGroup | 效果 |
|-----|---------|---------------|------|
| 末影珍珠 | **3.2** | — | 使用后 3.2 秒内不能再次使用末影珍珠 |
| 盾牌 | **0.25** | — | 盾牌关闭/被打破后短暂冷却 |
| 刷怪蛋 | **5.0** | `minecraft:goat_horn_sounding` | 使用刷怪蛋有冷却 |
| 山羊角 | **0.25** | `minecraft:goat_horn_sounding` | 所有山羊角共享冷却组 |
| 不死图腾 | **60.0** | — | 使用后的复活冷却 |

**冷却组（cooldownGroup）的工作原理**：
```java
// 例如：山羊角都有 cooldownGroup = "minecraft:goat_horn_sounding"
// 当玩家吹响任何一个山羊角，所有山羊角物品都进入冷却

// 内部实现（CooldownTracker）：
public void addCooldown(Item item, int ticks) {
    UseCooldown cooldown = item.components().get(DataComponents.USE_COOLDOWN);
    if (cooldown == null) return;
    
    if (cooldown.cooldownGroup().isPresent()) {
        Identifier group = cooldown.cooldownGroup().get();
        // 给所有同组物品添加冷却
        for (ItemStack stack : player.getInventory().items) {
            UseCooldown itemCooldown = stack.get(DataComponents.USE_COOLDOWN);
            if (itemCooldown != null && itemCooldown.cooldownGroup()
                .map(id -> id.equals(group)).orElse(false)) {
                this.cooldowns.put(stack.getItem(), new CooldownInstance(ticks));
            }
        }
    } else {
        // 仅对这个物品本身添加冷却
        this.cooldowns.put(item, new CooldownInstance(ticks));
    }
}
```

### 4.5 代码示例

**给投掷物添加冷却**：
```java
// 自定义"魔法飞弹"物品：使用后 1.5 秒冷却
public static final Item MAGIC_MISSILE = new Item(new Item.Properties()
    .component(DataComponents.MAX_STACK_SIZE, 16)
    .component(DataComponents.USE_COOLDOWN, new UseCooldown(1.5F))  // 1.5秒冷却
    .component(DataComponents.USE_EFFECTS, new UseEffects(true, true, 0.5F))
);
```

**自定义冷却组**（多个物品共享冷却）：
```java
// 定义一组法术，任意一个使用后全部进入冷却
UseCooldown sharedCooldown = new UseCooldown(
    3.0F,  // 3 秒
    Optional.of(Identifier.of("mymod", "fire_spells"))  // 法术组 ID
);

// 火焰弹、冰霜弹、闪电弹都使用同一个冷却组
fireball.set(DataComponents.USE_COOLDOWN, sharedCooldown);
frostbolt.set(DataComponents.USE_COOLDOWN, sharedCooldown);
lightning.set(DataComponents.USE_COOLDOWN, sharedCooldown);
```

**在物品使用后应用冷却**：
```java
// 在 Item.finishUsingItem() 中
public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
    UseCooldown cooldown = stack.get(DataComponents.USE_COOLDOWN);
    if (cooldown != null) {
        cooldown.apply(stack, entity);  // 自动添加冷却
    }
    return stack;
}
```

### 4.6 持久化格式（NBT）

**Codec**：`UseCooldown.CODEC`

```nbt
{
  seconds: 3.2f,
  cooldown_group: "minecraft:goat_horn_sounding"  // 可选
}
```

| 字段 | 类型 | 默认值 | 说明 |
|-----|------|--------|------|
| `seconds` | `float`（> 0） | 必需 | 冷却持续时间（秒） |
| `cooldown_group` | `Identifier` | 空 | 冷却组 ID；同一组物品共享冷却（使用一个物品触发整个组冷却） |

**与旧版 NBT 的对应**：旧版通过 `Player.getCooldowns().addCooldown(Item, int)` 在 `Item.finishUsingItem()` 或 `Item.use()` 中手动硬编码添加冷却，无冷却组机制。新版将冷却配置从代码移到 NBT 组件。

**数据驱动配置示例**：

```json
{
  "components": {
    "minecraft:use_cooldown": {
      "seconds": 3.0,
      "cooldown_group": "mymod:fire_spells"
    }
  }
}
```

---

## 5. CONSUMABLE — 可消耗物品标记

### 5.1 组件注册

```java
public static final DataComponentType<Consumable> CONSUMABLE = register(
    "consumable",
    b -> b.persistent(Consumable.CODEC)
          .networkSynchronized(Consumable.STREAM_CODEC)
          .cacheEncoding()
);
```

### 5.2 Consumable 值类型

```java
// 最简 record：标记物品为"可以右键消耗"
// 有此组件的物品可以通过右键"吃"或"喝"
// 实际效果由 FOOD 组件或其他机制定义
public record Consumable(Optional<SoundEvent> sound) {
    
    public static final Consumable DEFAULT = new Consumable(Optional.empty());
    
    public static final Codec<Consumable> CODEC = RecordCodecBuilder.create(
        i -> i.group(
            SoundEvent.CODEC.optionalFieldOf("sound").forGetter(Consumable::sound)
        ).apply(i, Consumable::new)
    );
}
```

### 5.3 功能特性

1. **使物品可以被"使用"**：有 `CONSUMABLE` 组件的物品才支持 `use/rightClick`
2. **使用声音**：可选的使用完成声音
3. **与 `FOOD` 组件的关系**：
   - 有 `FOOD` 的物品通常也有 `CONSUMABLE`（但不是自动的）
   - 没有 `FOOD` 但有 `CONSUMABLE` 的物品可被使用但不恢复饥饿值（如药水、烟花火箭）

### 5.4 代码示例

**普通食物**：
```java
// 面包的组件组合
public static final Item BREAD = new Item(new Item.Properties()
    .component(DataComponents.FOOD, new FoodProperties.Builder()
        .nutrition(5).saturation(6.0F).build())
    .component(DataComponents.CONSUMABLE, Consumable.DEFAULT)  // 可使用
    .component(DataComponents.USE_EFFECTS, UseEffects.DEFAULT)  // 使用行为
    .component(DataComponents.MAX_STACK_SIZE, 64)
);
```

**特殊"可消耗"物品**（不是食物但可使用）：
```java
// 烟花火箭（可消耗 + 发射效果）
public static final Item FIREWORK_ROCKET = new Item(new Item.Properties()
    .component(DataComponents.CONSUMABLE,
        new Consumable(Optional.of(SoundEvents.FIREWORK_LAUNCH)))
    .component(DataComponents.USE_EFFECTS, new UseEffects(true, true, 1.0F))
    .component(DataComponents.MAX_STACK_SIZE, 16)
);
```

### 5.5 持久化格式（NBT）

**Codec**：`Consumable.CODEC`

```nbt
{
  sound: "minecraft:entity.generic.eat"  // 可选；使用完成时播放的声音事件
}
```

| 字段 | 类型 | 默认值 | 说明 |
|-----|------|--------|------|
| `sound` | `SoundEvent`（Identifier） | 空 | 使用完成时播放的声音；省略时使用默认的"吃"声音 |

**与旧版 NBT 的对应**：旧版通过 `Item.getUseAnimation()` 返回 `EAT`/`DRINK` 使物品"可被使用"，`Item.isEdible()` 控制物品是否可食用。新版通过一个独立的 `CONSUMABLE` 组件标记物品的可消耗特性，与食物效果解耦。

**数据驱动配置示例**：

```json
{
  "components": {
    "minecraft:consumable": {
      "sound": "minecraft:entity.generic.drink"
    }
  }
}
```

---

## 6. USE_REMAINDER — 使用后剩余物品（⚠️ 值类型是 `UseRemainder` record，不是 `ItemStack`）

### 6.1 组件注册

**原版注册**（[DataComponents.java:173](minecraft-sources/net/minecraft/core/component/DataComponents.java#L173-L173)）：
```java
public static final DataComponentType<UseRemainder> USE_REMAINDER = register(
    "use_remainder",
    b -> b.persistent(UseRemainder.CODEC)
          .networkSynchronized(UseRemainder.STREAM_CODEC)
          .cacheEncoding()
);
```

### 6.2 UseRemainder 值类型

源码位置：[UseRemainder.java](minecraft-sources/net/minecraft/world/item/component/UseRemainder.java)

```java
// UseRemainder 包裹了一个 ItemStackTemplate（"物品模板"，不是 ItemStack）
public record UseRemainder(ItemStackTemplate convertInto) {

    public static final Codec<UseRemainder> CODEC = ItemStackTemplate.CODEC
        .xmap(UseRemainder::new, UseRemainder::convertInto);

    public static final StreamCodec<RegistryFriendlyByteBuf, UseRemainder> STREAM_CODEC =
        ItemStackTemplate.STREAM_CODEC.map(UseRemainder::new, UseRemainder::convertInto);
}
```

`ItemStackTemplate` 描述"应该返回什么物品"的模板（支持 id/count/components 字段），由原版运行时在消耗动作完成后生成真正的 `ItemStack`。

### 6.3 功能特性

- **使用/消耗物品后返回的剩余物品**
- 与 `FoodProperties.usingConvertsTo` 类似，但更通用（不仅限于食物）
- 典型应用：
  - 牛奶桶 → 空桶
  - 水瓶 → 玻璃瓶
  - 刷怪蛋 → 激活副本（特殊逻辑）

### 6.4 与其他机制的对比

| 机制 | 适用场景 | 返回物品 |
|-----|---------|---------|
| `FOOD.usingConvertsTo` | 食物食用后 | `Optional<ItemStackTemplate>` |
| `USE_REMAINDER` | 通用使用后（如右键用桶取水） | `UseRemainder`（内含 `ItemStackTemplate`） |
| `Item.getCraftingRemainingItem()` | 合成/熔炼后 | 通常是物品（如空桶） |

### 6.5 代码示例

**牛奶桶的完整配置**（`UseRemainder` 包裹 `ItemStackTemplate`）：
```java
public static final Item MILK_BUCKET = new Item(new Item.Properties()
    .component(DataComponents.MAX_STACK_SIZE, 1)
    // 可食用：恢复 0 饥饿值，但会清除所有效果（由 Item 类实现 ConsumableListener 处理）
    .component(DataComponents.FOOD, new FoodProperties.Builder()
        .nutrition(0).saturation(0).alwaysEdible().build())
    .component(DataComponents.CONSUMABLE, Consumable.DEFAULT)
    .component(DataComponents.USE_EFFECTS, UseEffects.DEFAULT)
    // 饮用后返回空桶（UseRemainder 包裹 ItemStackTemplate）
    .component(DataComponents.USE_REMAINDER,
        new UseRemainder(ItemStackTemplate.of(Items.BUCKET)))
);
```

### 6.6 持久化格式（NBT）

**Codec**：`UseRemainder.CODEC`（内部使用 `ItemStackTemplate.CODEC`）

```nbt
{
  id: "minecraft:bucket",
  count: 1
}
```

| 字段 | 类型 | 默认值 | 说明 |
|-----|------|--------|------|
| （根） | `ItemStackTemplate` | 必需 | 使用/消耗后返回给玩家的物品模板（格式与 ItemStack 基本一致，支持 id/count/components） |

**与旧版 NBT 的对应**：旧版通过 `Item.getCraftingRemainingItem()` 返回合成后的容器类物品，或通过硬编码 `Item.finishUsingItem()` 返回剩余物。新版将此机制独立为一个组件，使得"使用后剩余"不再是硬编码逻辑。

**数据驱动配置示例**：
```json
{
  "components": {
    "minecraft:use_remainder": {
      "id": "minecraft:bucket",
      "count": 1
    }
  }
}
```

---

## 7.（无组件）ConsumableListener 是接口，不是组件

> ⚠️ **重要更正**：`DataComponents.java` 中 **没有** `CONSUMABLE_LISTENER` 字段。`ConsumableListener` 是 **interface**（见 [ConsumableListener.java](minecraft-sources/net/minecraft/world/item/component/ConsumableListener.java)），它为物品提供"消耗时的回调钩子"：
> ```java
> public interface ConsumableListener {
>     void onConsume(Level level, LivingEntity user, ItemStack stack, Consumable consumable);
> }
> ```
> `FOOD` / `USE_COOLDOWN` / `USE_REMAINDER` **组件内部的执行逻辑**会调用此接口；但它**不是一个可直接 set 的 `DataComponentType<?>` 字段**，因此**不能写 `itemStack.set(DataComponents.CONSUMABLE_LISTENER, ...)`**。

### 7.1 "消耗时产生效果"的正确方式

| 场景 | 正确的原版组件 |
|-----|---------------|
| 恢复饥饿值、附带药水效果 | `FOOD`（`FoodProperties.Builder#effect(MobEffectInstance, float)`） |
| 使用后触发冷却 | `USE_COOLDOWN` |
| 使用后返还某物品 | `USE_REMAINDER` |
| 模组自定义消耗逻辑 | 让 `Item` 子类 `implements ConsumableListener`（硬编码钩子，不是组件） |

### 7.2 模组自定义"消耗时的副作用"（推荐做法）

让 `Item` 类实现 `ConsumableListener`，并在物品原型上设置必要的 `FOOD` / `CONSUMABLE` 组件：

```java
public class HealingBrewItem extends Item implements ConsumableListener {
    public HealingBrewItem(Properties properties) { super(properties); }

    @Override
    public void onConsume(Level level, LivingEntity user, ItemStack stack, Consumable consumable) {
        if (!level.isClientSide) {
            user.addEffect(new MobEffectInstance(MobEffects.HEAL, 1, 1));
        }
    }
}
```

```java
new Item(new Item.Properties()
    .component(DataComponents.FOOD,
        new FoodProperties.Builder().nutrition(2).saturation(0.5F).build())
    .component(DataComponents.CONSUMABLE, Consumable.DEFAULT)
    .component(DataComponents.USE_EFFECTS, UseEffects.DEFAULT)
    .component(DataComponents.USE_COOLDOWN, new UseCooldown(0.5F))
)
```

### 7.3 ConsumeEffect 的层次（概念性解释，非组件）

原版内部用多种 `ConsumeEffect` 子类型描述"消耗时产生的效果"：

- `ApplyStatusEffectsConsumeEffect(List<MobEffectInstance>)` — 应用状态效果（金苹果、药水）
- `ClearAllStatusEffectsConsumeEffect()` — 清除所有状态效果（牛奶）
- `RemoveRandomStatusEffectConsumeEffect()` — 随机移除一个效果
- `TeleportConsumeEffect(int searchRadius)` — 随机传送（紫颂果）

但这些**不是组件本身**——它们由 `FoodProperties` 的 `effects` 字段（`List<FoodEffect>`）或 `PotionContents` 持有，由原版引擎在内部调用。若你需要自定义数据驱动的消耗效果，应把它们配置到 `FoodProperties` 内，或自定义一个 `DataComponentType`。

**之前文档中的 `DataComponents.CONSUMABLE_LISTENER` 参考是错误的**，请勿在模组代码中使用。

---

## 8. 综合示例：自定义药水与魔法食物

### 8.1 "力量药水"的完整配置

```java
ItemStack createStrengthPotion() {
    ItemStack stack = new ItemStack(Items.POTION);
    
    // 1. 名称（红色 "力量药水"）
    stack.set(DataComponents.CUSTOM_NAME,
        Component.translatable("item.minecraft.potion.effect.strength")
            .withStyle(ChatFormatting.RED));
    
    // 2. 可消耗（喝）
    stack.set(DataComponents.CONSUMABLE, Consumable.DEFAULT);
    stack.set(DataComponents.USE_EFFECTS, UseEffects.DEFAULT);
    
    // 3. 食物属性（无营养、随时可喝、快速饮用）
    stack.set(DataComponents.FOOD, new FoodProperties.Builder()
        .nutrition(0)
        .saturation(0)
        .alwaysEdible()
        .eatSeconds(1.0F)
        .usingConvertsTo(new ItemStack(Items.GLASS_BOTTLE))  // 喝完变玻璃瓶
        .build());
    
    // 4. 使用效果：力量 III（5 分钟）+ 速度 I（3 分钟）
    // ⚠️ 注意：CONSUMABLE_LISTENER 不是 DataComponentType，不能直接 set。
    //    "消耗时施加状态效果" 的正确方式是写进 FOOD.effects 字段：
    FoodProperties currentFood = stack.get(DataComponents.FOOD);
    if (currentFood != null) {
        stack.set(DataComponents.FOOD, new FoodProperties(
            currentFood.nutrition(),
            currentFood.saturation(),
            true,  // canAlwaysEat: 即使饱腹也可饮用
            1.0F,  // eatSeconds: 1 秒喝完
            currentFood.usingConvertsTo(),
            List.of(
                new FoodProperties.FoodEffect(
                    new MobEffectInstance(MobEffects.DAMAGE_BOOST, 6000, 2),  // 力量 III, 5 分钟
                    1.0F),
                new FoodProperties.FoodEffect(
                    new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 3600, 0),  // 速度 I, 3 分钟
                    1.0F)
            )
        ));
    }
    // 对于硬编码的高级消耗效果，应让物品类 implements ConsumableListener
    
    // 5. 0.5 秒冷却
    stack.set(DataComponents.USE_COOLDOWN, new UseCooldown(0.5F));
    
    // 6. 不显示"属性修饰器"和"食物信息"（保持简洁）
    stack.set(DataComponents.TOOLTIP_DISPLAY, new TooltipDisplay(Set.of(
        TooltipDisplayMode.MODIFIERS
    )));
    
    return stack;
}
```

### 8.2 使用效果流程图

```
玩家右键持有的可消耗物品
          ↓
检查 CONSUMABLE 组件是否存在
          ↓
进入"使用中"状态（持续 eatSeconds 秒）
          ↓
┌──────────────────────────────────────┐
│  使用过程中（每 tick 执行）：           │
│  1. 播放使用动画                       │
│  2. 检查 USE_EFFECTS：                 │
│     ├─ 限制速度（speedMultiplier）    │
│     ├─ 禁止冲刺（canSprint=false）    │
│     └─ 产生振动信号（interactVibrations）│
└──────────────────────────────────────┘
          ↓
使用时间完成 → 触发"finishUsingItem"
          ↓
┌──────────────────────────────────────┐
│  消耗阶段（服务端执行）：               │
│  1. 应用 FOOD：                        │
│     ├─ 玩家饥饿值 += nutrition         │
│     ├─ 玩家饱食度 += saturation        │
│     └─ 按概率应用 FoodEffect 效果      │
│  2. 应用消耗回调（ConsumableListener / ConsumeEffect）│
│     └─ 逐个执行 FOOD.effects 中的条目（数据驱动）│
│  3. 物品数量 -1（stack.consume）        │
│  4. 应用 USE_REMAINDER（如玻璃瓶）       │
│  5. 应用 USE_COOLDOWN：                 │
│     └─ 玩家物品冷却器添加冷却           │
└──────────────────────────────────────┘
          ↓
客户端更新 HUD（显示冷却图标）
```

---

## 9. 与旧 NBT 系统的对应关系

| 旧版机制 | 新版 DataComponent |
|---------|-------------------|
| `Food`（hardcoded in Item class） | `FOOD` + `CONSUMABLE` |
| Item.useAnimation 方法 | `USE_EFFECTS` |
| Item.getUseDuration 方法 | `FOOD.eatSeconds` |
| Item.finishUsingItem 硬编码逻辑 | `ConsumableListener` (interface) + `USE_REMAINDER` + `FOOD` |
| PlayerItemCooldown Forge 事件 | `USE_COOLDOWN` |
| 硬编码食物效果代码 | `FOOD.effects` 字段（数据驱动的概率性药水效果） |

> **核心改进**：在 1.21 之前，一个物品"能否吃/喝"是由 `Item.getUseAnimation()` 返回 `EAT/DRINK` 来决定的，且效果逻辑在 `Item.finishUsingItem()` 方法中硬编码。现在这些都可以通过组件动态配置，无需继承 Item 子类即可实现自定义食物/消耗品。
