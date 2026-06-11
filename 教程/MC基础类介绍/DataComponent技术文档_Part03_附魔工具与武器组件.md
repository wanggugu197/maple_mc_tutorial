# DataComponent 数据组件系统 — Part 03：附魔、工具与武器组件

> **适用版本**: NeoForge 26.1.x / Minecraft 1.21.x  
> **参考源码位置**:  
> - 组件注册：[DataComponents.java](minecraft-sources/net/minecraft/core/component/DataComponents.java)  
> - 值类型：[ItemEnchantments.java](minecraft-sources/net/minecraft/world/item/enchantment/ItemEnchantments.java)、[Tool.java](minecraft-sources/net/minecraft/world/item/component/Tool.java)、[Weapon.java](minecraft-sources/net/minecraft/world/item/component/Weapon.java)、[ItemAttributeModifiers.java](minecraft-sources/net/minecraft/world/item/component/ItemAttributeModifiers.java)  
> - 🔷 **NeoForge 扩展**: 在对应章节明确标注。

---

## 目录

1. [概述](#1-概述)
2. [ENCHANTMENTS — 物品附魔列表](#2-enchantments--物品附魔列表)
3. [STORED_ENCHANTMENTS — 存储附魔（附魔书）](#3-stored_enchantments--存储附魔附魔书)
4. [REPAIR_COST — 铁砧修复惩罚系数](#4-repair_cost--铁砧修复惩罚系数)
5. [TOOL — 工具属性（挖掘速度与规则）](#5-tool--工具属性挖掘速度与规则)
6. [WEAPON — 武器属性（攻击伤害与格挡）](#6-weapon--武器属性攻击伤害与格挡)
7. [ITEM_ATTRIBUTE_MODIFIERS — 实体属性修饰器](#7-item_attribute_modifiers--实体属性修饰器)

---

## 1. 概述

本章节介绍与**物品能力**相关的核心组件 —— 附魔系统、工具挖掘机制、武器战斗机制、以及物品对实体属性的修饰。这些组件构成了 Minecraft 中最复杂的物品行为系统。

| 组件 | 值类型 | 默认值（基础原型） | 功能 | 源码位置 |
|-----|--------|-------------------|------|---------|
| `ENCHANTMENTS` | `ItemEnchantments` | `ItemEnchantments.EMPTY`（无附魔） | 物品上已生效的附魔 | [DataComponents.java:141](minecraft-sources/net/minecraft/core/component/DataComponents.java#L141-L143) |
| `STORED_ENCHANTMENTS` | `ItemEnchantments` | — | 附魔书上"存储"的附魔（不直接生效） | [DataComponents.java:218](minecraft-sources/net/minecraft/core/component/DataComponents.java#L218-L220) |
| `REPAIR_COST` | `Integer` | `0` | 铁砧操作基础惩罚 | [DataComponents.java:159](minecraft-sources/net/minecraft/core/component/DataComponents.java#L159-L161) |
| `TOOL` | `Tool` (record) | — | 挖掘速度、方块匹配规则、是否可在创造模式破坏 | [DataComponents.java:182](minecraft-sources/net/minecraft/core/component/DataComponents.java#L182-L182) |
| `WEAPON` | `Weapon` (record) | — | 每次攻击伤害、格挡击退时间 | [DataComponents.java:183](minecraft-sources/net/minecraft/core/component/DataComponents.java#L183-L185) |
| `ATTRIBUTE_MODIFIERS` | `ItemAttributeModifiers` | `EMPTY` | 装备/手持物品时对实体属性的加成 | [DataComponents.java:150](minecraft-sources/net/minecraft/core/component/DataComponents.java#L150-L152) |

---

## 2. ENCHANTMENTS — 物品附魔列表

### 2.1 组件注册

**原版注册**（来自 [DataComponents.java:141](minecraft-sources/net/minecraft/core/component/DataComponents.java#L141-L143)）：
```java
public static final DataComponentType<ItemEnchantments> ENCHANTMENTS = register(
    "enchantments",
    b -> b.persistent(ItemEnchantments.CODEC)
          .networkSynchronized(ItemEnchantments.STREAM_CODEC)
          .cacheEncoding()  // 附魔列表变化不频繁，启用编码缓存
);
```

### 2.2 ItemEnchantments 值类型详解

**源码位置**：[ItemEnchantments.java](minecraft-sources/net/minecraft/world/item/enchantment/ItemEnchantments.java)（包 `net.minecraft.world.item.enchantment`，注意：不是 `component` 包）

```java
// ⚠️ 它是普通 class，不是 record！
// 实现了 TooltipProvider，可被统一的悬浮提示系统调用
public class ItemEnchantments implements TooltipProvider {

    // 空附魔单例（COMMON_ITEM_COMPONENTS 使用它作为默认值）
    public static final ItemEnchantments EMPTY = new ItemEnchantments(new Object2IntOpenHashMap<>());

    // 等级范围：1..255
    private static final Codec<Integer> LEVEL_CODEC = Codec.intRange(1, 255);

    // 磁盘 Codec：Map<Enchantment, Integer> 形式反序列化，值类型是 fastutil 的 Object2IntOpenHashMap
    public static final Codec<ItemEnchantments> CODEC = Codec.unboundedMap(
        Enchantment.CODEC, LEVEL_CODEC
    ).xmap(
        map -> new ItemEnchantments(
            new Object2IntOpenHashMap<>((Map<? extends Holder<Enchantment>, ? extends Integer>) map)
        ),
        enchantments -> enchantments.enchantments   // 注意：内部字段是 `enchantments`（Map<Holder<Enchantment>, Integer>）
    );

    // 网络 Codec
    public static final StreamCodec<RegistryFriendlyByteBuf, ItemEnchantments> STREAM_CODEC =
        StreamCodec.composite(
            ByteBufCodecs.map(Object2IntOpenHashMap::new, Enchantment.STREAM_CODEC, ByteBufCodecs.VAR_INT),
            c -> c.enchantments,
            ItemEnchantments::new
        );

    // 核心字段（⚠️ 没有 showInTooltip！）
    private final Object2IntOpenHashMap<Holder<Enchantment>> enchantments;

    // 构造器私有 —— 通过 CODEC / STREAM_CODEC 反序列化构造
    private ItemEnchantments(Object2IntOpenHashMap<Holder<Enchantment>> enchantments) {
        this.enchantments = enchantments;
        for (var entry : enchantments.object2IntEntrySet()) {
            int level = entry.getIntValue();
            if (level < 0 || level > 255)
                throw new IllegalArgumentException("Enchantment " + entry.getKey() + " has invalid level " + level);
        }
    }

    // === 只读查询 API ===
    public int getLevel(Holder<Enchantment> enchantment) { return this.enchantments.getInt(enchantment); }
    public Set<Holder<Enchantment>> keySet()            { return Collections.unmodifiableSet(this.enchantments.keySet()); }
    public Set<Object2IntMap.Entry<Holder<Enchantment>>> entrySet() {
        return Collections.unmodifiableSet(this.enchantments.object2IntEntrySet());
    }
    public int size()      { return this.enchantments.size(); }
    public boolean isEmpty(){ return this.enchantments.isEmpty(); }

    // === 悬浮提示（按 EnchantmentTags#TOOLTIP_ORDER tag 排序）===
    @Override
    public void addToTooltip(Item.TooltipContext context, Consumer<Component> consumer,
                             TooltipFlag flag, DataComponentGetter components) { ... }
}
```

> ✅ **关键事实**：
> 1. 它**不是 `record`**，而是普通 `class`；
> 2. **没有 `showInTooltip` 字段**（此概念已废弃，是否显示由上层 UI 流程决定）；
> 3. **有 `ItemEnchantments.Mutable` 静态内部类**（原版源码第 124 行），可用于修改附魔，然后通过 `toImmutable()` 生成新的 `ItemEnchantments` 实例；
> 4. 键类型是 `Holder<Enchantment>`（不是裸 `Enchantment` 枚举），因为 `Enchantment` 在 1.21+ 也是注册表对象（通过 `BuiltInRegistries.ENCHANTMENT` 查找）；
> 5. 等级约束 `[1, 255]`，由 `CODEC` 校验。

### 2.3 参数详解

| 项目 | 说明 |
|-----|------|
| **组件 ID** | `minecraft:enchantments` |
| **值类型** | `ItemEnchantments`（普通 class，不是 record） |
| **内部结构** | `Object2IntOpenHashMap<Holder<Enchantment>> enchantments`（仅这一个字段，**没有 `showInTooltip`**） |
| **等级约束** | `Codec.intRange(1, 255)` —— 最小 1，最大 255 |
| **默认值** | `ItemEnchantments.EMPTY`（`COMMON_ITEM_COMPONENTS` 中设置） |
| **磁盘 Codec** | 序列化键为 `Holder<Enchantment>`（注册表键名），值为整数等级 |
| **cacheEncoding** | 是 |

### 2.4 代码示例

> ✅ 重要：原版 `ItemEnchantments` **有 `ItemEnchantments.Mutable` 静态内部类**（位于 [ItemEnchantments.java:124](minecraft-sources/net/minecraft/world/item/enchantment/ItemEnchantments.java#L124-L124)），它是修改附魔的标准方式。
> 使用流程：`new ItemEnchantments.Mutable(base)` → `set(Enchantment, level)` → `.toImmutable()`。
> 🔷 **NeoForge 补充**：NeoForge 同时提供 `EnchantmentHelper` 及 `ItemStack#enchant(Enchantment, int)` 快捷方法（见下文 §2.4 示例）。

**给物品添加附魔（推荐的 NeoForge 方式）**：
```java
ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);

// 使用 EnchantmentHelper/NeoForge 的 EnchantmentComponentUtils：
sword.enchant(Enchantments.SHARPNESS, 5);                // 直接附魔（ItemStack 快捷方法）
sword.enchant(Enchantments.UNBREAKING, 3);
```

**手写 Codec 重新构造（若需精确控制）**：
```java
Holder<Enchantment> sharpness =
    registryAccess.lookupOrThrow(Registries.ENCHANTMENT)
                  .getOrThrow(Enchantments.SHARPNESS);

Object2IntOpenHashMap<Holder<Enchantment>> map = new Object2IntOpenHashMap<>();
map.put(sharpness, 5);
map.put(registryAccess.lookupOrThrow(Registries.ENCHANTMENT)
                      .getOrThrow(Enchantments.FIRE_ASPECT), 2);

// 通过 CODEC 构造一个新的 ItemEnchantments（DataResult<ItemEnchantments>）
DataResult<ItemEnchantments> result =
    ItemEnchantments.CODEC.parse(JsonOps.INSTANCE, map.entrySet().stream()
        .collect(java.util.stream.Collectors.toMap(e -> Enchantment.CODEC.encodeStart(JsonOps.INSTANCE, e.getKey()).result().orElseThrow(), e -> e.getValue())));

result.result().ifPresent(ie -> sword.set(DataComponents.ENCHANTMENTS, ie));
```

**查询附魔等级**：
```java
ItemEnchantments enchants = sword.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
int sharpnessLevel = enchants.getLevel(
    registryAccess.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS));
if (sharpnessLevel > 0) { ... }

// 遍历所有附魔（返回的是 fastutil 的 Object2IntMap.Entry 视图，不可修改）
for (Object2IntMap.Entry<Holder<Enchantment>> entry : enchants.entrySet()) {
    Component name = Enchantment.getFullname(entry.getKey(), entry.getIntValue());
    consumer.accept(name);
}
```

**清除所有附魔**：
```java
sword.set(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
// 由于默认值就是 EMPTY，patch 中该条目会被"清除"（自动优化为空）
```

**附魔在铁砧中的应用** —— 原版逻辑不再暴露 `Mutable`，改为直接构造新 map：
```java
ItemEnchantments left = leftStack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
ItemEnchantments right = rightStack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);

Object2IntOpenHashMap<Holder<Enchantment>> merged = new Object2IntOpenHashMap<>();
left.entrySet().forEach(e -> merged.put(e.getKey(), e.getIntValue()));
for (Object2IntMap.Entry<Holder<Enchantment>> entry : right.entrySet()) {
    int current = merged.getInt(entry.getKey());
    int newLevel = (current == entry.getIntValue()) ? current + 1 :
                    Math.max(current, entry.getIntValue());
    if (newLevel > 0) merged.put(entry.getKey(), newLevel);
}
// 通过 CODEC parse 构造一个新的 ItemEnchantments：
ItemEnchantments.CODEC.parse(JsonOps.INSTANCE, /* 构造的 JSON */).result()
    .ifPresent(ie -> output.set(DataComponents.ENCHANTMENTS, ie));
```

### 2.5 持久化格式（NBT）

`ENCHANTMENTS` 组件以 `Map<EnchantmentID, Level>` 的形式存储在 `components` 标签下。**键是附魔的注册表 ID（如 `minecraft:sharpness`）**，**值是等级（必须 ≥ 1，由 `ExtraCodecs.POSITIVE_INT` 约束）**。

```nbt
{
  "components": {
    "minecraft:enchantments": {
      "minecraft:sharpness": 5,
      "minecraft:fire_aspect": 2,
      "minecraft:unbreaking": 3
    }
  }
}
```

| 字段 | 类型 | 含义 | 约束 |
|-----|------|------|------|
| `minecraft:enchantments.<enchant_id>` | `Int` | 附魔等级 | 1 ≤ level ≤ 255 |
| `<enchant_id>` | `String`（作为 compound 键） | 附魔的命名空间 ID | 必须是有效的附魔注册表 ID |

**值类型结构**：`ItemEnchantments` = `Object2IntOpenHashMap<Holder<Enchantment>> enchantments`（**单一字段**，没有 `showInTooltip`）

- `enchantments`：`Holder<Enchantment>` → 等级的映射（不可变视图由 `Collections.unmodifiable*` 提供）
- **没有 `showInTooltip` 字段**：悬浮提示显示逻辑由 `addToTooltip` 方法 + `EnchantmentTags#TOOLTIP_ORDER` tag 统一控制，不在组件值中存储

**与旧版 NBT 的对应**：
- 旧版：`{Enchantments: [{id: "minecraft:sharpness", lvl: 5s}, ...]}`（列表格式）
- 新版：`{"components": {"minecraft:enchantments": {"minecraft:sharpness": 5, ...}}}`（Map 格式，更紧凑）

**数据驱动配置示例（JSON）**：
```json
{
  "components": {
    "minecraft:enchantments": {
      "minecraft:sharpness": 5,
      "minecraft:unbreaking": 3
    }
  }
}
```

---

## 3. STORED_ENCHANTMENTS — 存储附魔（附魔书）

### 3.1 组件注册

```java
public static final DataComponentType<ItemEnchantments> STORED_ENCHANTMENTS = register(
    "stored_enchantments",
    b -> b.persistent(ItemEnchantments.CODEC)
          .networkSynchronized(ItemEnchantments.STREAM_CODEC)
          .cacheEncoding()
);
```

### 3.2 设计目的

`STORED_ENCHANTMENTS` 是**附魔书**专用的组件：

- **ENCHANTMENTS** 组件 → **直接生效**的附魔（在任何物品上都影响游戏逻辑）
- **STORED_ENCHANTMENTS** 组件 → **仅在铁砧中可"转移"**的附魔（在附魔书上显示，但附魔书本身不受这些附魔影响）

### 3.3 典型使用

**附魔书的创建（原版 EnchantedBookItem 核心逻辑）**：
```java
public class EnchantedBookItem extends Item {
    public Component getName(ItemStack stack) {
        if (stack.has(DataComponents.STORED_ENCHANTMENTS)) {
            // 显示为 "附魔书 (锋利 V)"
            return Component.translatable(this.getDescriptionId() + ".desc",
                getEnchantmentName(stack.get(DataComponents.STORED_ENCHANTMENTS)));
        }
        return super.getName(stack);
    }

    // 原版可通过 ItemEnchantments.Mutable 修改，也可通过 Codec 反序列化构造
    public static ItemStack createForEnchantment(EnchantmentInstance ench) {
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        // 构造一个只有 {ench: level} 的 Map，由 CODEC 解析为 ItemEnchantments
        Map<Holder<Enchantment>, Integer> map = new java.util.HashMap<>();
        map.put(ench.enchantment, ench.level);
        ItemEnchantments.CODEC
            .parse(com.mojang.serialization.JsonOps.INSTANCE, mapToJson(map))
            .result()
            .ifPresent(ie -> book.set(DataComponents.STORED_ENCHANTMENTS, ie));
        return book;
    }
}
```

**铁砧中附魔书的转移（简化示意）**：
```java
if (rightStack.is(Items.ENCHANTED_BOOK) &&
    rightStack.has(DataComponents.STORED_ENCHANTMENTS)) {

    ItemEnchantments bookEnchants = rightStack.get(DataComponents.STORED_ENCHANTMENTS);
    Object2IntOpenHashMap<Holder<Enchantment>> swordMap = new Object2IntOpenHashMap<>();

    for (Object2IntMap.Entry<Holder<Enchantment>> entry :
         leftStack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).entrySet()) {
        swordMap.put(entry.getKey(), entry.getIntValue());
    }

    for (Object2IntMap.Entry<Holder<Enchantment>> entry : bookEnchants.entrySet()) {
        Holder<Enchantment> ench = entry.getKey();
        int level = entry.getIntValue();
        if (ench.value().canEnchant(leftStack)) {
            swordMap.put(ench, Math.max(swordMap.getInt(ench), level));
        }
    }
    // 通过 CODEC 重新构造后写入
    ItemEnchantments.CODEC.parse(JsonOps.INSTANCE, mapToJson(swordMap)).result()
        .ifPresent(ie -> output.set(DataComponents.ENCHANTMENTS, ie));
}
```

### 3.4 注意事项

- 附魔书上的 `STORED_ENCHANTMENTS` **不会**使附魔书本身获得这些附魔的效果（一本"锋利 V"的附魔书不会变成有攻击伤害加成的武器）
- 在其他普通物品上设置 `STORED_ENCHANTMENTS` **没有意义**，原版只有附魔书会使用这个组件
- `STORED_ENCHANTMENTS` 与 `ENCHANTMENTS` 的**值类型完全相同**，都是 `ItemEnchantments`

### 3.5 持久化格式（NBT）

`STORED_ENCHANTMENTS` 使用与 `ENCHANTMENTS` 完全相同的 `ItemEnchantments.CODEC`，NBT 格式也相同，只是组件 ID 不同。

```nbt
{
  "components": {
    "minecraft:stored_enchantments": {
      "minecraft:sharpness": 5,
      "minecraft:protection": 4
    }
  }
}
```

| 字段 | 类型 | 含义 |
|-----|------|------|
| `minecraft:stored_enchantments.<enchant_id>` | `Int` | 存储的附魔等级（≥ 1） |

**与旧版 NBT 的对应**：
- 旧版（附魔书）：`{StoredEnchantments: [{id: "minecraft:sharpness", lvl: 5s}, ...]}`
- 新版：`{"components": {"minecraft:stored_enchantments": {"minecraft:sharpness": 5, ...}}}`

**数据驱动配置示例**：
```json
{
  "components": {
    "minecraft:stored_enchantments": {
      "minecraft:silk_touch": 1
    }
  }
}
```

---

## 4. REPAIR_COST — 铁砧修复惩罚系数

### 4.1 组件注册

```java
public static final DataComponentType<Integer> REPAIR_COST = register(
    "repair_cost",
    b -> b.persistent(ExtraCodecs.NON_NEGATIVE_INT)
          .networkSynchronized(ByteBufCodecs.VAR_INT)
);
```

### 4.2 参数详解

| 项目 | 说明 |
|-----|------|
| **组件 ID** | `minecraft:repair_cost` |
| **值类型** | `Integer` |
| **取值范围** | [0, +∞)，由 `ExtraCodecs.NON_NEGATIVE_INT` 约束 |
| **默认值** | `0`（在 `COMMON_ITEM_COMPONENTS` 中设置） |
| **磁盘 Codec** | 普通整数 |
| **功能** | 每次在铁砧上操作物品后翻倍（→ 2× → 4× → 8×...），防止无限重命名/附魔 |

### 4.3 原版铁砧惩罚机制

```java
// AnvilMenu.java 中计算铁砧惩罚：
int getRepairCost(ItemStack stack) {
    return stack.getOrDefault(DataComponents.REPAIR_COST, 0);
}

// 操作完成后增加惩罚
void applyRepairCostPenalty(ItemStack stack) {
    int base = stack.getOrDefault(DataComponents.REPAIR_COST, 0);
    stack.set(DataComponents.REPAIR_COST, base * 2 + 1);
    // 第一次操作: 0 → 1
    // 第二次操作: 1 → 3
    // 第三次操作: 3 → 7
    // 第四次操作: 7 → 15
    // ...指数增长
}
```

### 4.4 代码示例

**查询当前惩罚**：
```java
int anvilPenalty = stack.getOrDefault(DataComponents.REPAIR_COST, 0);
if (anvilPenalty >= 40) {
    // 显示 "过于昂贵！"（40 是原版显示"过于昂贵"的阈值）
}
```

**清除惩罚（作弊/管理）**：
```java
stack.set(DataComponents.REPAIR_COST, 0);  // 重置为全新状态
```

### 4.5 持久化格式（NBT）

`REPAIR_COST` 组件以**单一整数**存储在 `components` 标签下，表示铁砧操作惩罚的基准值。

```nbt
{
  "components": {
    "minecraft:repair_cost": 7
  }
}
```

| 字段 | 类型 | 含义 | 约束 |
|-----|------|------|------|
| `minecraft:repair_cost` | `Int` | 铁砧惩罚系数 | ≥ 0（由 `ExtraCodecs.NON_NEGATIVE_INT` 约束） |

**典型惩罚值**：
- `0`：全新物品（未在铁砧上操作过）
- `1`：经历过 1 次铁砧操作
- `3`：经历过 2 次操作（1×2+1=3）
- `7`：经历过 3 次操作（3×2+1=7）
- `15`：经历过 4 次操作
- `≥ 40`：物品栏显示"过于昂贵"（生存模式无法再操作）

**与旧版 NBT 的对应**：
- 旧版：`{RepairCost: 7}`（直接是根标签）
- 新版：`{"components": {"minecraft:repair_cost": 7}}`
- 语义与数值完全一致

**数据驱动配置示例**：
```json
{
  "components": {
    "minecraft:repair_cost": 0
  }
}
```

---

## 5. TOOL — 工具属性（挖掘速度与规则）

### 5.1 组件注册

```java
public static final DataComponentType<Tool> TOOL = register(
    "tool",
    b -> b.persistent(Tool.CODEC)
          .networkSynchronized(Tool.STREAM_CODEC)
          .cacheEncoding()
);
```

### 5.2 Tool 值类型详解

**源码**：[Tool.java](minecraft-sources/net/minecraft/world/item/component/Tool.java)（record）

```java
public record Tool(
    List<Tool.Rule> rules,                  // 针对不同方块的挖掘规则列表
    float defaultMiningSpeed,               // 默认挖掘速度（未命中任何 rule 时使用）
    int damagePerBlock,                     // 每破坏一个方块消耗的耐久（通常为 1）
    boolean canDestroyBlocksInCreative      // 在创造模式中能否破坏方块（通常为 true）
) {
    // --- 内部记录：Tool.Rule（一条规则）---
    public record Rule(
        HolderSet<Block> blocks,    // 此规则适用的方块集合（例如 "all ores"、"all wood"）
        Optional<Float> speed,      // 若 present，使用此速度覆盖 defaultMiningSpeed
        Optional<Boolean> correctForDrops  // 若 present，决定"是否正确工具（掉落资源）"
    ) {
        // 便捷工厂方法
        public static Rule minesAndDrops(HolderSet<Block> blocks, float speed) {
            return new Rule(blocks, Optional.of(speed), Optional.of(true));
        }
        public static Rule deniesDrops(HolderSet<Block> blocks) {
            return new Rule(blocks, Optional.empty(), Optional.of(false));
        }
        public static Rule overrideSpeed(HolderSet<Block> blocks, float speed) {
            return new Rule(blocks, Optional.of(speed), Optional.empty());
        }
    }
    
    // --- 计算实际挖掘速度 ---
    public float getMiningSpeed(BlockState state) {
        for (Rule rule : this.rules) {
            if (rule.speed.isPresent() && state.is(rule.blocks)) {
                return rule.speed.get();  // 命中规则 → 使用规则速度
            }
        }
        return this.defaultMiningSpeed;  // 未命中 → 默认速度
    }
    
    // --- 检查是否为正确工具（能获得资源掉落）---
    public boolean isCorrectForDrops(BlockState state) {
        for (Rule rule : this.rules) {
            if (rule.correctForDrops.isPresent() && state.is(rule.blocks)) {
                return rule.correctForDrops.get();
            }
        }
        return false;  // 没有任何规则明确说是"正确工具"
    }
}
```

### 5.3 Codec 结构

```java
public static final Codec<Tool> CODEC = RecordCodecBuilder.create(
    i -> i.group(
        Tool.Rule.CODEC.listOf()
            .fieldOf("rules").forGetter(Tool::rules),
        Codec.FLOAT.optionalFieldOf("default_mining_speed", 1.0F)
            .forGetter(Tool::defaultMiningSpeed),
        ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("damage_per_block", 1)
            .forGetter(Tool::damagePerBlock),
        Codec.BOOL.optionalFieldOf("can_destroy_blocks_in_creative", true)
            .forGetter(Tool::canDestroyBlocksInCreative)
    ).apply(i, Tool::new)
);
```

### 5.4 参数详解表

| 字段 | 类型 | 默认值（Codec 层面） | 说明 |
|-----|------|---------------------|------|
| `rules` | `List<Tool.Rule>` | 空列表 | 按顺序检查的规则链，第一个命中的规则生效 |
| `defaultMiningSpeed` | `float` | `1.0F` | 未命中任何规则时的挖掘速度（与空手相同） |
| `damagePerBlock` | `int` | `1` | 每破坏一个方块消耗多少点耐久 |
| `canDestroyBlocksInCreative` | `boolean` | `true` | 创造模式下能否破坏方块（剑/弓等设为 false） |

**每个 Tool.Rule 包含**：
| 字段 | 类型 | 说明 |
|-----|------|------|
| `blocks` | `HolderSet<Block>` | 规则匹配的方块集合，可通过方块标签定义 |
| `speed` | `Optional<Float>` | 若 present，匹配时使用此挖掘速度 |
| `correctForDrops` | `Optional<Boolean>` | 若 present，匹配时决定是否为"正确工具" |

### 5.5 原版典型配置

**钻石镐**：
```java
new Tool(
    List.of(
        // 规则 1：对所有"镐类正确工具"方块（矿石、石头、金属等）→ 速度 8.0，正确工具
        Tool.Rule.minesAndDrops(BlockTags.MINEABLE_WITH_PICKAXE, 8.0F)
    ),
    1.0F,    // 默认速度 = 空手速度
    1,       // 每破坏 1 块消耗 1 耐久
    true     // 创造模式可破坏方块
)
```

**金镐**（比钻石镐速度更快但耐久更低）：
```java
new Tool(
    List.of(Tool.Rule.minesAndDrops(BlockTags.MINEABLE_WITH_PICKAXE, 12.0F)),
    1.0F,
    1,
    true
)
```

**剑**（剑的挖掘规则 —— 可以挖掘蜘蛛网、西瓜）：
```java
new Tool(
    List.of(
        Tool.Rule.overrideSpeed(BlockTags.SWORD_EFFICIENT, 1.5F),  // 蜘蛛网等速度 1.5x
        Tool.Rule.minesAndDrops(BlockTags.WEB, 15.0F)               // 蜘蛛网用剑最快（正确工具 + 15x）
    ),
    1.0F,
    0,        // 剑破坏方块不消耗耐久！（除非是蜘蛛网）
    false     // 创造模式下剑不会破坏方块（避免误操作）
)
```

**剪刀**：
```java
new Tool(
    List.of(
        Tool.Rule.minesAndDrops(BlockTags.LEAVES, 15.0F),  // 树叶最快
        Tool.Rule.overrideSpeed(BlockTags.CLUSTER_MAX_HARVESTABLES, 5.0F), // 装饰方块
        Tool.Rule.minesAndDrops(BlockTags.WOOL, 5.0F)       // 羊毛正确工具
    ),
    1.0F,
    1,
    true
)
```

### 5.6 代码示例

**定义自定义工具**：
```java
// 一把"超级镐" —— 对所有矿石速度 50x，且永不消耗耐久
Tool superPickaxe = new Tool(
    List.of(
        Tool.Rule.minesAndDrops(BlockTags.MINEABLE_WITH_PICKAXE, 50.0F),
        Tool.Rule.minesAndDrops(BlockTags.MINEABLE_WITH_SHOVEL, 30.0F), // 也能快速挖土
        Tool.Rule.minesAndDrops(BlockTags.MINEABLE_WITH_AXE, 30.0F)     // 也能快速砍木
    ),
    2.0F,   // 默认速度比空手快
    0,      // 不消耗耐久（相当于工具耐久不变）
    true
);

// 设置到物品
public static final Item SUPER_PICKAXE = new Item(new Item.Properties()
    .component(DataComponents.MAX_DAMAGE, 10000)
    .component(DataComponents.TOOL, superPickaxe)
);
```

**在游戏逻辑中使用 Tool**：
```java
// PlayerInteractionManager.java 中的挖掘逻辑
float getMiningSpeed(Player player, BlockState state) {
    ItemStack mainHand = player.getMainHandItem();
    Tool tool = mainHand.get(DataComponents.TOOL);
    
    if (tool == null) {
        // 没有 TOOL 组件 → 使用空手速度
        return state.getDestroySpeed(player.level(), player.blockPosition());
    }
    
    float speed = tool.getMiningSpeed(state);
    // 附魔额外加成（效率）
    ItemEnchantments enchants = mainHand.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
    int efficiency = enchants.getLevel(Enchantments.EFFICIENCY);
    if (efficiency > 0) {
        speed += (efficiency * efficiency + 1);
    }
    return speed;
}
```

**检查是否为正确工具**：
```java
boolean isCorrectTool(ItemStack stack, BlockState state) {
    Tool tool = stack.get(DataComponents.TOOL);
    if (tool == null) return false;
    return tool.isCorrectForDrops(state);
}
```

### 5.7 持久化格式（NBT）

`TOOL` 组件是一个复杂的 **record**，由 `RecordCodecBuilder` 序列化。其结构包含嵌套的 `rules` 列表：

```nbt
{
  "components": {
    "minecraft:tool": {
      "rules": [
        {
          "blocks": "#minecraft:mineable_with_pickaxe",
          "speed": 8.0,
          "correct_for_drops": true
        }
      ],
      "default_mining_speed": 1.0,
      "damage_per_block": 1,
      "can_destroy_blocks_in_creative": true
    }
  }
}
```

| 顶层字段 | 类型 | 默认值 | 说明 |
|---------|------|--------|------|
| `rules` | `List<Compound>` | `[]` | 挖掘规则列表（按顺序检查，第一个命中生效） |
| `default_mining_speed` | `Float` | `1.0` | 未命中任何规则时的默认挖掘速度 |
| `damage_per_block` | `Int` | `1` | 每破坏一个方块消耗的耐久（≥ 0） |
| `can_destroy_blocks_in_creative` | `Boolean` | `true` | 创造模式下是否能破坏方块 |

**每个 rule 的字段**：
| 字段 | 类型 | 是否必需 | 说明 |
|-----|------|---------|------|
| `blocks` | `String`（方块标签或方块 ID） | 是 | 以 `#` 开头表示标签，否则为方块 ID |
| `speed` | `Float` | 否 | 命中时的挖掘速度（未设置则不覆盖默认速度） |
| `correct_for_drops` | `Boolean` | 否 | 命中时是否为"正确工具"（决定资源掉落） |

**与旧版 NBT 的对应**：在旧版中，工具的挖掘规则硬编码在 `Item.isCorrectToolForDrops()` 和 `Item.getDestroySpeed()` 方法中，没有对应的 NBT 标签。DataComponent 使这些规则完全**数据驱动**。

**数据驱动配置示例（JSON）**：
```json
{
  "components": {
    "minecraft:tool": {
      "rules": [
        {
          "blocks": "#minecraft:mineable_with_pickaxe",
          "speed": 8.0,
          "correct_for_drops": true
        }
      ],
      "default_mining_speed": 1.0,
      "damage_per_block": 1
    }
  }
}
```

> **重要说明**：原版中 `Tool` 组件实际上是**数据驱动**的（通过 `data/minecraft/items/...` 的 JSON 配置文件），而非在 Java 代码中硬编码。这意味着你可以通过资源包完全重新定义工具属性。

---

## 6. WEAPON — 武器属性（攻击伤害与格挡）

### 6.1 组件注册

```java
public static final DataComponentType<Weapon> WEAPON = register(
    "weapon",
    b -> b.persistent(Weapon.CODEC)
          .networkSynchronized(Weapon.STREAM_CODEC)
          .cacheEncoding()
);
```

### 6.2 Weapon 值类型详解

**源码**：[Weapon.java](minecraft-sources/net/minecraft/world/item/component/Weapon.java)（record）

```java
public record Weapon(
    int itemDamagePerAttack,         // 每次攻击的基础伤害（1 = 0.5 心）
    float disableBlockingForSeconds  // 斧头能打破盾牌的时间（秒）
) {
    public static final float AXE_DISABLES_BLOCKING_FOR_SECONDS = 5.0F;
    
    public static final Codec<Weapon> CODEC = RecordCodecBuilder.create(
        i -> i.group(
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("item_damage_per_attack", 1)
                .forGetter(Weapon::itemDamagePerAttack),
            ExtraCodecs.NON_NEGATIVE_FLOAT.optionalFieldOf("disable_blocking_for_seconds", 0.0F)
                .forGetter(Weapon::disableBlockingForSeconds)
        ).apply(i, Weapon::new)
    );
    
    // 便捷构造器
    public Weapon(int damagePerAttack) {
        this(damagePerAttack, 0.0F);
    }
}
```

### 6.3 参数详解

| 字段 | 类型 | Codec 默认值 | 说明 |
|-----|------|-------------|------|
| `itemDamagePerAttack` | `int` | `1` | 每次攻击的**基础伤害**。原版公式：`最终伤害 = 基础攻击 + 属性修饰 + 附魔 + 暴击` |
| `disableBlockingForSeconds` | `float` | `0.0F` | 攻击持盾玩家时，使对方盾牌失效的时间。斧头设置为 `5.0F`（5 秒） |

**注意**：`itemDamagePerAttack` 只是"基础攻击"的一部分。最终玩家攻击力 = `玩家基础攻击(1)` + `ATTRIBUTE_MODIFIERS 的 attack_damage 加成` + `附魔(锋利、亡灵杀手等)`。`WEAPON.itemDamagePerAttack` 在原版中主要用于**非玩家实体持有的武器**。

### 6.4 原版典型配置

| 物品 | itemDamagePerAttack | disableBlockingForSeconds | 说明 |
|-----|---------------------|--------------------------|------|
| 木剑 | 4 | 0 | 基础近战武器 |
| 石剑 | 5 | 0 | |
| 铁剑 | 6 | 0 | |
| 钻石剑 | 7 | 0 | |
| 下界合金剑 | 8 | 0 | |
| 三叉戟 | 8 | 0 | 近战伤害与下界合金剑相当 |
| 木斧 | 7 | 5.0 | **斧头可以打破盾牌** |
| 铁斧 | 9 | 5.0 | |
| 钻石斧 | 9 | 5.0 | |
| 下界合金斧 | 10 | 5.0 | |

### 6.5 代码示例

**定义自定义武器**：
```java
// 一把强力战斧 —— 20 点基础伤害（10 心），10 秒破盾
Weapon battleAxe = new Weapon(20, 10.0F);

public static final Item BATTLE_AXE = new AxeItem(
    Tier.NETHERITE,
    new Item.Properties()
        .component(DataComponents.WEAPON, battleAxe)
        .component(DataComponents.MAX_STACK_SIZE, 1)
        .component(DataComponents.MAX_DAMAGE, 2500)
);
```

**战斗逻辑中的武器使用**：
```java
// 在 LivingEntity#doHurtTarget 中
boolean performAttack(LivingEntity attacker, Entity target) {
    ItemStack weapon = attacker.getMainHandItem();
    Weapon weaponData = weapon.get(DataComponents.WEAPON);
    
    if (weaponData != null && target instanceof Player targetPlayer && targetPlayer.isBlocking()) {
        // 破盾逻辑
        float disableTime = weaponData.disableBlockingForSeconds();
        if (disableTime > 0) {
            targetPlayer.disableShield(disableTime);
        }
    }
    
    // 计算伤害...
    int damage = weaponData == null ? 1 : weaponData.itemDamagePerAttack();
    return target.hurt(DamageSource.mobAttack(attacker), damage);
}
```

### 6.6 持久化格式（NBT）

`WEAPON` 组件是一个轻量级 **record**，只包含两个字段：

```nbt
{
  "components": {
    "minecraft:weapon": {
      "item_damage_per_attack": 7,
      "disable_blocking_for_seconds": 0.0
    }
  }
}
```

| 字段 | 类型 | Codec 默认值 | 说明 |
|-----|------|-------------|------|
| `item_damage_per_attack` | `Int` | `1` | 每次攻击的基础伤害（≥ 0） |
| `disable_blocking_for_seconds` | `Float` | `0.0` | 破盾时间（秒，≥ 0.0）；斧头通常为 5.0 |

**数据驱动配置示例**：
```json
{
  "components": {
    "minecraft:weapon": {
      "item_damage_per_attack": 10,
      "disable_blocking_for_seconds": 5.0
    }
  }
}
```

**与旧版 NBT 的对应**：旧版武器伤害完全由 `Tier` 定义并硬编码在 `Item` 类中（`SwordItem`、`AxeItem` 等），没有动态 NBT 标签。`WEAPON` 组件使单个物品实例的伤害可被动态修改。

---

## 7. ITEM_ATTRIBUTE_MODIFIERS — 实体属性修饰器

### 7.1 组件注册

```java
public static final DataComponentType<ItemAttributeModifiers> ATTRIBUTE_MODIFIERS = register(
    "attribute_modifiers",
    b -> b.persistent(ItemAttributeModifiers.CODEC)
          .networkSynchronized(ItemAttributeModifiers.STREAM_CODEC)
          .cacheEncoding()
);
```

### 7.2 ItemAttributeModifiers 值类型详解

**源码**：[ItemAttributeModifiers.java](minecraft-sources/net/minecraft/world/item/component/ItemAttributeModifiers.java)

```java
public record ItemAttributeModifiers(List<Entry> modifiers) {
    
    public static final ItemAttributeModifiers EMPTY = new ItemAttributeModifiers(List.of());
    
    // --- Entry：一个修饰条目 ---
    public record Entry(
        Holder<Attribute> attribute,           // 修饰的属性（如 ATTACK_DAMAGE）
        AttributeModifier modifier,            // 修饰器（名称、数值、运算方式）
        EquipmentSlotGroup slot,               // 生效的装备槽位组
        Display display                        // 在物品提示中如何显示
    ) {
        public static final Codec<Entry> CODEC = RecordCodecBuilder.create(
            i -> i.group(
                Attribute.CODEC.fieldOf("type").forGetter(Entry::attribute),
                AttributeModifier.MAP_CODEC.forGetter(Entry::modifier),
                EquipmentSlotGroup.CODEC.optionalFieldOf("slot", EquipmentSlotGroup.ANY)
                    .forGetter(Entry::slot),
                ItemAttributeModifiers.Display.CODEC
                    .optionalFieldOf("display", ItemAttributeModifiers.Display.Default.INSTANCE)
                    .forGetter(Entry::display)
            ).apply(i, Entry::new)
        );
    }
    
    // --- Display：悬浮提示显示策略 ---
    public interface Display {
        // 默认 —— 显示标准格式的属性修饰
        record Default() implements Display { ... }
        // 隐藏 —— 不在悬浮提示中显示
        record Hidden() implements Display { ... }
        // 覆盖 —— 显示自定义的 Component 文本
        record OverrideText(Component component) implements Display { ... }
    }
    
    // --- Builder 模式（推荐使用）---
    public static Builder builder() { return new Builder(); }
    
    public static class Builder {
        private final ImmutableList.Builder<Entry> entries = ImmutableList.builder();
        
        public Builder add(Holder<Attribute> attribute, AttributeModifier modifier,
                          EquipmentSlotGroup slot) {
            this.entries.add(new Entry(attribute, modifier, slot, Display.attributeModifiers()));
            return this;
        }
        
        public ItemAttributeModifiers build() {
            return new ItemAttributeModifiers(this.entries.build());
        }
    }
    
    // --- 遍历特定槽位的修饰器 ---
    public void forEach(EquipmentSlotGroup slot, BiConsumer<Holder<Attribute>, AttributeModifier> consumer) {
        for (Entry entry : this.modifiers) {
            if (entry.slot.equals(slot)) consumer.accept(entry.attribute, entry.modifier);
        }
    }
    
    // --- 在特定槽位计算最终属性值 ---
    public double compute(Holder<Attribute> attribute, double baseValue, EquipmentSlot slot) {
        double value = baseValue;
        for (Entry entry : this.modifiers) {
            if (entry.slot.test(slot) && entry.attribute == attribute) {
                double amount = entry.modifier.amount();
                // ADD_VALUE: value += amount
                // ADD_MULTIPLIED_BASE: value += amount * baseValue
                // ADD_MULTIPLIED_TOTAL: value += amount * value
                value = switch (entry.modifier.operation()) {
                    case ADD_VALUE -> value + amount;
                    case ADD_MULTIPLIED_BASE -> value + amount * baseValue;
                    case ADD_MULTIPLIED_TOTAL -> value + amount * value;
                };
            }
        }
        return value;
    }
}
```

### 7.3 AttributeModifier 运算方式

| Operation | 公式 | 典型用途 |
|-----------|------|---------|
| `ADD_VALUE` | `final = base + amount` | 固定数值加成（`+3 攻击力`） |
| `ADD_MULTIPLIED_BASE` | `final = base + amount × base` | 基础百分比加成（`+10% 速度`） |
| `ADD_MULTIPLIED_TOTAL` | `final = final + amount × final` | 总数值百分比加成（累积加成） |

**执行顺序**：先应用所有 `ADD_VALUE` → 再应用所有 `ADD_MULTIPLIED_BASE` → 最后应用所有 `ADD_MULTIPLIED_TOTAL`。

### 7.4 原版典型配置

**钻石剑**（手持时生效）：
```java
ItemAttributeModifiers.builder()
    .add(
        Attributes.ATTACK_DAMAGE,
        new AttributeModifier(
            Item.BASE_ATTACK_DAMAGE_ID,  // 标准 ID，玩家基础攻击力会叠加
            7.0,                         // +7 攻击伤害
            AttributeModifier.Operation.ADD_VALUE
        ),
        EquipmentSlotGroup.MAINHAND       // 仅主手生效
    )
    .add(
        Attributes.ATTACK_SPEED,
        new AttributeModifier(
            Item.BASE_ATTACK_SPEED_ID,
            -2.4,                        // 玩家基础速度 4.0 → 实际 1.6
            AttributeModifier.Operation.ADD_VALUE
        ),
        EquipmentSlotGroup.MAINHAND
    )
    .build();
```

**钻石胸甲**（穿戴时生效）：
```java
ItemAttributeModifiers.builder()
    .add(Attributes.ARMOR,
         new AttributeModifier(ARMOR_MODIFIER_ID, 8.0, ADD_VALUE),
         EquipmentSlotGroup.CHEST)
    .add(Attributes.ARMOR_TOUGHNESS,
         new AttributeModifier(ARMOR_TOUGHNESS_MODIFIER_ID, 2.0, ADD_VALUE),
         EquipmentSlotGroup.CHEST)
    .add(Attributes.KNOCKBACK_RESISTANCE,
         new AttributeModifier(KNOCKBACK_RESISTANCE_MODIFIER_ID, 0.1, ADD_MULTIPLIED_TOTAL),
         EquipmentSlotGroup.CHEST)
    .build();
```

**靴子（速度修饰示例）**：
```java
ItemAttributeModifiers.builder()
    .add(Attributes.MOVEMENT_SPEED,
         new AttributeModifier(
             new Identifier("minecraft", "boots_speed"),
             0.01,
             AttributeModifier.Operation.ADD_MULTIPLIED_BASE  // +1% 基础速度
         ),
         EquipmentSlotGroup.FEET)
    .build();
```

### 7.5 代码示例

**动态给物品添加属性修饰**：
```java
ItemStack ring = new ItemStack(Items.NETHERITE_INGOT);
ItemAttributeModifiers.Builder b = ItemAttributeModifiers.builder();

// 放在主手或副手时都增加 20% 攻击力
b.add(Attributes.ATTACK_DAMAGE,
      new AttributeModifier(
          new Identifier("mymod", "ring_power"),
          0.2,
          AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
      EquipmentSlotGroup.HAND);  // HAND = MAINHAND + OFFHAND

// 放在任何装备槽都 +1 护甲
b.add(Attributes.ARMOR,
      new AttributeModifier(new Identifier("mymod", "ring_armor"),
          1.0, AttributeModifier.Operation.ADD_VALUE),
      EquipmentSlotGroup.ANY);

ring.set(DataComponents.ATTRIBUTE_MODIFIERS, b.build());
```

**获取物品对玩家的实际攻击力**：
```java
double getEffectiveAttackDamage(Player player, ItemStack stack) {
    double base = player.getAttributeBaseValue(Attributes.ATTACK_DAMAGE);  // 1.0
    
    ItemAttributeModifiers modifiers =
        stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
    
    // 计算主手时的 ATTACK_DAMAGE
    return modifiers.compute(Attributes.ATTACK_DAMAGE, base, EquipmentSlot.MAINHAND);
}
```

**在实体装备物品时应用属性**：
```java
// LivingEntity.java 中穿戴物品时
void applyItemAttributes(ItemStack stack, EquipmentSlot slot) {
    ItemAttributeModifiers modifiers =
        stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
    
    modifiers.forEach(slot, (attr, modifier) -> {
        AttributeInstance instance = this.getAttribute(attr);
        if (instance != null) {
            instance.addTransientModifier(modifier);  // 添加临时修饰器
        }
    });
}
```

### 7.6 持久化格式（NBT）

`ITEM_ATTRIBUTE_MODIFIERS` 组件以 **修饰器列表**（`List<ItemAttributeModifiers.Entry>`）形式存储。每个条目（entry）描述一个属性修饰器，包含修饰的属性、数值、运算方式、生效槽位等信息。

```nbt
{
  "components": {
    "minecraft:attribute_modifiers": [
      {
        "type": "minecraft:attack_damage",
        "amount": 7.0,
        "operation": "add_value",
        "slot": "mainhand",
        "id": "minecraft:base_attack_damage"
      },
      {
        "type": "minecraft:attack_speed",
        "amount": -2.4,
        "operation": "add_value",
        "slot": "mainhand",
        "id": "minecraft:base_attack_speed"
      }
    ]
  }
}
```

| 字段（每个 entry） | 类型 | 默认值 | 说明 |
|-------------------|------|--------|------|
| `type` | `String` | **必需** | 修饰的属性（Attribute）的注册表 ID |
| `amount` | `Double` | **必需** | 修饰的数值 |
| `operation` | `String` | `add_value` | 运算方式：`add_value`、`add_multiplied_base`、`add_multiplied_total` |
| `slot` | `String` | `any` | 生效的装备槽位组（`mainhand`、`offhand`、`hand`、`feet`、`legs`、`chest`、`head`、`body`、`armor`、`any`） |
| `id` | `String` | 自动生成（UUID） | 修饰器的唯一 Identifier（可省略，若省略则由 UUID 代替） |

**AttributeModifier 的完整结构（内部 compound）**：
```
AttributeModifier {
  id: UUID (128-bit, 可选)
  amount: Double
  operation: String (enum)
}
```

**与旧版 NBT 的对应**：
- 旧版：`{AttributeModifiers: [{AttributeName: "generic.attack_damage", Amount: 7.0d, Operation: 0, UUIDMost: ..., UUIDLeast: ..., Slot: "mainhand"}]}`
- 新版（组件中）：`{"type": "minecraft:attack_damage", "amount": 7.0, "operation": "add_value", "slot": "mainhand", "id": "minecraft:base_attack_damage"}`
- 旧版用整数表示 operation（0=ADD_VALUE, 1=ADD_MULTIPLIED_BASE, 2=ADD_MULTIPLIED_TOTAL）
- 新版用字符串枚举表示 operation，更易读

**数据驱动配置示例（JSON）**：
```json
{
  "components": {
    "minecraft:attribute_modifiers": [
      {
        "type": "minecraft:attack_damage",
        "amount": 7.0,
        "operation": "add_value",
        "slot": "mainhand",
        "id": "minecraft:base_attack_damage"
      }
    ]
  }
}
```

### 7.7 注意事项

1. **ID 唯一性**：每个 `AttributeModifier` 都有唯一的 `Identifier id`。两个相同 ID 的修饰器在同一实体上会互相覆盖（后加载的覆盖先加载的）
2. **槽位分组**：`EquipmentSlotGroup` 有 `MAINHAND`, `OFFHAND`, `HAND`, `FEET`, `LEGS`, `CHEST`, `HEAD`, `BODY`, `ARMOR`, `ANY`。使用组可以一次设置多个槽位
3. **默认显示行为**：原版物品通常使用 `Display.Default`，会在悬浮提示中显示绿色/红色的数值变化。可以用 `Display.Hidden` 隐藏某些"内部"修饰
4. **与附魔的区别**：`ATTRIBUTE_MODIFIERS` 是"物品本身的属性"，附魔是"叠加的临时效果"。两者可以同时生效

---

## 8. 附魔/工具/武器组件综合示例

### 8.1 创建一把"完全自定义"的武器

```java
// 目标：创建一把同时具有 TOOL、WEAPON、ATTRIBUTE_MODIFIERS 的武器
//       既能挖矿又能攻击，还能破盾

// 1. 工具属性
Tool hybridTool = new Tool(
    List.of(
        Tool.Rule.minesAndDrops(BlockTags.MINEABLE_WITH_PICKAXE, 6.0F),
        Tool.Rule.minesAndDrops(BlockTags.MINEABLE_WITH_AXE, 6.0F)
    ),
    1.0F,
    1,
    true
);

// 2. 武器属性
Weapon hybridWeapon = new Weapon(6, 3.0F);  // 6 点伤害 + 3 秒破盾

// 3. 属性修饰器
ItemAttributeModifiers hybridModifiers = ItemAttributeModifiers.builder()
    .add(Attributes.ATTACK_DAMAGE,
         new AttributeModifier(
             new Identifier("mymod", "hybrid_damage"),
             5.0, AttributeModifier.Operation.ADD_VALUE),
         EquipmentSlotGroup.MAINHAND)
    .add(Attributes.ATTACK_SPEED,
         new AttributeModifier(
             new Identifier("mymod", "hybrid_speed"),
             -2.0, AttributeModifier.Operation.ADD_VALUE),
         EquipmentSlotGroup.MAINHAND)
    .add(Attributes.MOVEMENT_SPEED,
         new AttributeModifier(
             new Identifier("mymod", "hybrid_move"),
             0.05, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
         EquipmentSlotGroup.ANY)  // 只要在物品栏就加 5% 速度
    .build();

// 4. 组装
public static final Item HYBRID_TOOL = new Item(new Item.Properties()
    .component(DataComponents.MAX_STACK_SIZE, 1)
    .component(DataComponents.MAX_DAMAGE, 1500)
    .component(DataComponents.TOOL, hybridTool)
    .component(DataComponents.WEAPON, hybridWeapon)
    .component(DataComponents.ATTRIBUTE_MODIFIERS, hybridModifiers)
    .component(DataComponents.RARITY, Rarity.RARE)
);
```

### 8.2 原版钻石剑的完整组件配置（概念模型）

```
Item.DIAMOND_SWORD 的原型组件包括：
├─ MAX_STACK_SIZE = 1            (来自 COMMON_ITEM_COMPONENTS 被覆盖)
├─ MAX_DAMAGE = 1561
├─ DAMAGE = null                 (不在原型中设置，实例动态设置)
├─ TOOL = Tool([WEB→15.0/SWORD_EFFICIENT→1.5], 1.0, 0, false)
├─ WEAPON = Weapon(7, 0.0)
├─ RARITY = COMMON               (来自 COMMON_ITEM_COMPONENTS)
├─ ENCHANTMENTS = EMPTY          (来自 COMMON_ITEM_COMPONENTS)
├─ REPAIR_COST = 0               (来自 COMMON_ITEM_COMPONENTS)
├─ ATTRIBUTE_MODIFIERS = [ATTACK_DAMAGE +7 MAINHAND, ATTACK_SPEED -2.4 MAINHAND]
└─ ... (其他通用组件如 LORE=EMPTY, TOOLTIP_STYLE=DEFAULT, etc.)
```
