# DataComponent 数据组件系统 — Part 02：基础属性与堆叠耐久组件

> **适用版本**: NeoForge 26.1.x / Minecraft 1.21.x  
> **参考源码位置**:  
> - 主要：[DataComponents.java](minecraft-sources/net/minecraft/core/component/DataComponents.java)、[DataComponentType.java](minecraft-sources/net/minecraft/core/component/DataComponentType.java)、[PatchedDataComponentMap.java](minecraft-sources/net/minecraft/core/component/PatchedDataComponentMap.java)  
> - 相关：[Rarity.java](minecraft-sources/net/minecraft/world/item/Rarity.java)、[Unit.java](minecraft-sources/net/minecraft/util/Unit.java)、[ItemStack.java](minecraft-sources/net/minecraft/world/item/ItemStack.java)  
> - **🔷 NeoForge** 扩展将在相应章节明确标注

---

## 目录

1. [组件概览](#1-组件概览)
2. [MAX_STACK_SIZE — 最大堆叠数](#2-max_stack_size--最大堆叠数)
3. [MAX_DAMAGE — 最大耐久值](#3-max_damage--最大耐久值)
4. [DAMAGE — 当前耐久损失](#4-damage--当前耐久损失)
5. [RARITY — 稀有度](#5-rarity--稀有度)
6. [标志位组件：UNBREAKABLE / FIRE_RESISTANT / CREATIVE_SLOT_LOCK](#6-标志位组件)
7. [与旧 NBT 系统的对应关系](#7-与旧-nbt-系统的对应关系)

---

## 1. 组件概览

本章节聚焦于所有物品最基础的**静态属性**组件。这些组件定义了物品的**堆叠能力**、**耐久机制**、**稀有度分类**和**标志位属性**。它们是 **DataComponents.COMMON_ITEM_COMPONENTS**（所有物品共享的基础原型）的核心组成部分。

| 组件 | 值类型 | 单位 | 默认值（基础原型） | 持久化 | 网络同步 | 源码位置 |
|-----|--------|------|-------------------|--------|---------|---------|
| `MAX_STACK_SIZE` | `Integer` | 个 | 64 | ✅ | ✅ | [DataComponents.java:109-111](minecraft-sources/net/minecraft/core/component/DataComponents.java#L109-L111) |
| `MAX_DAMAGE` | `Integer` | 次使用 | null（非耐久物品不设置） | ✅ | ✅ | [DataComponents.java:112-114](minecraft-sources/net/minecraft/core/component/DataComponents.java#L112-L114) |
| `DAMAGE` | `Integer` | 次损失 | —（在 ItemStack 实例中动态设置） | ✅ | ✅ | [DataComponents.java:115-117](minecraft-sources/net/minecraft/core/component/DataComponents.java#L115-L117) |
| `RARITY` | `Rarity` (枚举) | — | `Rarity.COMMON` | ✅ | ✅ | [DataComponents.java:140](minecraft-sources/net/minecraft/core/component/DataComponents.java#L140-L140) |
| `UNBREAKABLE` | `Unit` (标志位) | — | null（不设置 = 可损坏） | ✅ | ✅ | [DataComponents.java:118](minecraft-sources/net/minecraft/core/component/DataComponents.java#L118-L118) |
| `CREATIVE_SLOT_LOCK` | `Unit` | — | null | ❌（仅网络同步） | ✅ | [DataComponents.java:162](minecraft-sources/net/minecraft/core/component/DataComponents.java#L162-L162) |

> ⚠️ 上表**未列出 `FIRE_RESISTANT`** —— 该名称在原版 `DataComponents` 中**不作为组件存在**。"防火"功能由 `Item#isFireResistant()`（方法，非组件）或 `DataComponents.DAMAGE_RESISTANT`（对特定伤害类型免疫）提供。参见上方的黄色警告框。

---

## 2. MAX_STACK_SIZE — 最大堆叠数

### 2.1 组件注册

在 [DataComponents.java](minecraft-sources/net/minecraft/core/component/DataComponents.java) 中的定义：

```java
public static final DataComponentType<Integer> MAX_STACK_SIZE = register(
    "max_stack_size",
    b -> b.persistent(ExtraCodecs.intRange(1, 99))
          .networkSynchronized(ByteBufCodecs.VAR_INT)
);
```

### 2.2 参数详解

| 项目 | 说明 |
|-----|------|
| **组件 ID** | `minecraft:max_stack_size` |
| **值类型** | `Integer` |
| **取值范围** | [1, 99]，由 `ExtraCodecs.intRange(1, 99)` 强制约束 |
| **磁盘 Codec** | `ExtraCodecs.intRange(1, 99)` — 带范围校验的整数 Codec |
| **网络 Codec** | `ByteBufCodecs.VAR_INT` — VarInt 编码，带宽友好 |
| **默认值（COMMON_ITEM_COMPONENTS）** | `64` |
| **缓存编码** | 否（此值几乎不变，使用简单类型即可） |
| **ignoreSwapAnimation** | 否 |

### 2.3 核心作用与功能特性

1. **物品堆叠上限**：决定同物品在一个物品栏格子中最多可堆叠的数量
2. **决定"可堆叠物品"的划分**：
   - `MAX_STACK_SIZE > 1` 的物品 → 归类为**可堆叠物品**
   - `MAX_STACK_SIZE = 1` 的物品 → **不可堆叠物品**（工具、武器、盔甲等）
3. **影响 `ItemStack.isStackable()` 的返回值**
4. **在铁砧、酿造台等容器中的堆叠检查**
5. **命令 `/give` 和 `/item` 中的数量上限约束**

### 2.4 典型配置

| 物品类别 | 常见 MAX_STACK_SIZE 值 | 示例 |
|---------|----------------------|------|
| 大多数方块/资源 | 64 | 圆石、泥土、红石粉 |
| 鸡蛋、雪球、末影珍珠 | 16 | 雪球、末影之眼、蜂蜜瓶 |
| 桶（液态物品容器） | 1 | 水桶、熔岩桶、牛奶桶 |
| 工具/武器/盔甲 | 1 | 钻石剑、铁镐、胸甲 |
| 附魔书 | 1 | 任何附魔书 |
| 船/矿车 | 1 | 橡木船、动力矿车 |

### 2.5 代码示例

**在 Item.Properties 中设置（影响物品原型）**：
```java
public static final Item CUSTOM_INGOT = new Item(new Item.Properties()
    .component(DataComponents.MAX_STACK_SIZE, 16)  // 自定义堆叠上限
);
```

**动态修改 ItemStack（影响实例 patch）**：
```java
ItemStack stack = new ItemStack(Items.IRON_INGOT, 32);
stack.set(DataComponents.MAX_STACK_SIZE, 1);   // 让这堆铁锭不可堆叠
// 此时 patch = { MAX_STACK_SIZE → Optional.of(1) }
// 原型默认是 64，因此"设为 1"就是差异
```

**检查堆叠上限**：
```java
int maxSize = stack.getOrDefault(DataComponents.MAX_STACK_SIZE, 1);
int currentCount = stack.getCount();
int remaining = Math.max(0, maxSize - currentCount);
```

### 2.6 持久化格式（NBT）

`MAX_STACK_SIZE` 组件在磁盘上以整数形式存储在 `components` 标签下。由于在 `COMMON_ITEM_COMPONENTS` 中默认值为 `64`，绝大多数物品实际上**不会存储此组件**（只有显式设置了非默认值时才会出现在 patch 中）。

```nbt
{
  "components": {
    "minecraft:max_stack_size": 16
  }
}
```

| 字段 | 类型 | 含义 | 约束 |
|-----|------|------|------|
| `minecraft:max_stack_size` | `Int` | 单格最大堆叠数 | 1 ≤ value ≤ 99 |

**与旧版 NBT 的对应**：旧版 `Count` 是物品实例的数量（标签名为 `Count`，字节类型），而 `max_stack_size` 是**物品原型**的堆叠上限。旧版没有对应项 — 在 1.21 之前，堆叠上限由 Item 类的 `maxStackSize` 字段硬编码。

**数据驱动配置示例（JSON）**：
```json
{
  "components": {
    "minecraft:max_stack_size": 1
  }
}
```

### 2.7 注意事项

- `MAX_STACK_SIZE` 的最小值硬编码为 **1**，设置为 0 或负数会抛出 `JsonParseException`
- 在 `COMMON_ITEM_COMPONENTS` 中默认值为 **64**，因此绝大多数物品不需要显式设置
- **设置为 1 不影响 `damage` 组件**：不可堆叠的物品不一定有耐久（如盾牌有耐久，胡萝卜钓竿有耐久）

---

## 3. MAX_DAMAGE — 最大耐久值

### 3.1 组件注册

```java
public static final DataComponentType<Integer> MAX_DAMAGE = register(
    "max_damage",
    b -> b.persistent(ExtraCodecs.POSITIVE_INT)  // [1, +∞)
          .networkSynchronized(ByteBufCodecs.VAR_INT)
);
```

### 3.2 参数详解

| 项目 | 说明 |
|-----|------|
| **组件 ID** | `minecraft:max_damage` |
| **值类型** | `Integer` |
| **取值范围** | [1, +∞)，由 `ExtraCodecs.POSITIVE_INT` 约束 |
| **磁盘 Codec** | `ExtraCodecs.POSITIVE_INT` |
| **网络 Codec** | `ByteBufCodecs.VAR_INT` |
| **默认值** | **null**（不在 `COMMON_ITEM_COMPONENTS` 中设置） |
| **cacheEncoding** | 否 |
| **ignoreSwapAnimation** | 否 |

### 3.3 核心作用与功能特性

1. **定义物品的"总可用次数"**：一把钻石剑的 `MAX_DAMAGE = 1561` 表示它可以承受 1561 次使用后被损坏
2. **决定物品是否为"耐久物品"**：`stack.has(MAX_DAMAGE)` 返回 `true` 的物品会显示耐久条
3. **计算剩余耐久百分比**：
   ```java
   int maxDamage = stack.getOrDefault(DataComponents.MAX_DAMAGE, 0);
   int currentDamage = stack.getOrDefault(DataComponents.DAMAGE, 0);
   float remainingRatio = 1.0F - (float) currentDamage / (float) maxDamage;
   ```
4. **与 `UNBREAKABLE` 组件交互**：若物品具有 `UNBREAKABLE`，即使设置了 `MAX_DAMAGE`，其耐久也不会减少

### 3.4 典型配置（原版物品示例）

| 物品 | MAX_DAMAGE | 计算依据 |
|-----|------------|---------|
| 木镐 | 59 | 木质工具基础耐久 |
| 石镐 | 131 | 石质工具基础耐久 |
| 铁镐 | 250 | 铁质工具基础耐久 |
| 金镐 | 32 | 金质工具基础耐久（金质更脆弱） |
| 钻石镐 | 1561 | 钻石工具基础耐久 |
| 下界合金镐 | 2031 | 钻石 × 1.3 升级系数 |
| 弓 | 384 | 弓的基础耐久 |
| 钓鱼竿 | 64 | 钓鱼竿基础耐久 |
| 鞘翅 | 432 | 鞘翅基础耐久 |

### 3.5 代码示例

**设置耐久物品**：
```java
// 方式 A：使用 Item.Properties 的便捷方法（内部设置 MAX_DAMAGE）
public static final Item CUSTOM_PICKAXE = new PickaxeItem(
    Tier.IRON,
    new Item.Properties()
        .durability(500)  // 内部: .component(DataComponents.MAX_DAMAGE, 500)
);

// 方式 B：直接设置组件
public static final Item MY_ITEM = new Item(new Item.Properties()
    .component(DataComponents.MAX_DAMAGE, 1000)
    .component(DataComponents.DAMAGE, 0)       // 初始 damage=0（可选，不设置时默认为 0）
);
```

**修复物品**：
```java
// 减少 DAMAGE = 增加耐久
int currentDamage = stack.getOrDefault(DataComponents.DAMAGE, 0);
if (currentDamage > 0) {
    stack.set(DataComponents.DAMAGE, Math.max(0, currentDamage - 100));
    // 修复了 100 点耐久
}
```

**完全损坏物品**：
```java
int maxDamage = stack.getOrDefault(DataComponents.MAX_DAMAGE, 0);
if (maxDamage > 0) {
    stack.set(DataComponents.DAMAGE, maxDamage);  // 耐久归零 = 物品被破坏
    // 注：实际游戏中还需要触发破坏动画、移除物品等逻辑
}
```

### 3.6 持久化格式（NBT）

`MAX_DAMAGE` 组件以整数形式存储在 `components` 标签下，表示物品最大耐久值。它是物品**原型**的一部分（通常在 Item 定义中静态设置），因此在多数已保存的物品实例中**不常出现**（除非被动态修改）。

```nbt
{
  "components": {
    "minecraft:max_damage": 1561
  }
}
```

| 字段 | 类型 | 含义 | 约束 |
|-----|------|------|------|
| `minecraft:max_damage` | `Int` | 物品最大耐久值 | value ≥ 1（由 `ExtraCodecs.POSITIVE_INT` 约束） |

**与旧版 NBT 的对应**：
- 旧版无显式对应标签（`MaxDamage` 非标准 NBT 字段）
- 等效于旧版 `Item.maxDamage` 字段（Java 代码中的静态属性）
- 在 1.21 之前，可通过命令 `{Damage:0}` 的"未损坏状态"反推耐久机制，但上限硬编码在物品类中

**数据驱动配置示例（JSON）**：
```json
{
  "components": {
    "minecraft:max_damage": 250
  }
}
```

### 3.7 注意事项

- `MAX_DAMAGE` 本身不检查 `DAMAGE` 的值范围，**需要调用方自行保证 `DAMAGE ≤ MAX_DAMAGE`**
- 原版在物品被创建时会**自动设置 `DAMAGE=0`** 吗？**不会**！`DAMAGE` 是一个独立的动态组件。如果未显式设置 `DAMAGE`，其默认值依赖于查询时的 `getOrDefault(..., 0)`。
- 原版游戏逻辑通常用 **`DamageableItem` 子类**来处理耐久物品的损耗逻辑，它会在使用时自动递增 `DAMAGE`

---

## 4. DAMAGE — 当前耐久损失

### 4.1 组件注册

```java
public static final DataComponentType<Integer> DAMAGE = register(
    "damage",
    b -> b.persistent(ExtraCodecs.NON_NEGATIVE_INT)
          .ignoreSwapAnimation()                    // 关键：忽略交换动画
          .networkSynchronized(ByteBufCodecs.VAR_INT)
);
```

### 4.2 参数详解

| 项目 | 说明 |
|-----|------|
| **组件 ID** | `minecraft:damage` |
| **值类型** | `Integer` |
| **取值范围** | [0, +∞)，由 `ExtraCodecs.NON_NEGATIVE_INT` 约束 |
| **磁盘 Codec** | `ExtraCodecs.NON_NEGATIVE_INT` |
| **网络 Codec** | `ByteBufCodecs.VAR_INT` |
| **默认值** | **null**（不在原型中设置，查询时用 `getOrDefault(..., 0)`） |
| **cacheEncoding** | 否（频繁变化，不适合缓存） |
| **ignoreSwapAnimation** | **true** —— 关键特性 |

### 4.3 核心作用与功能特性

1. **记录当前耐久损失量**：`DAMAGE=0` 表示全新物品，`DAMAGE=MAX_DAMAGE` 表示即将毁坏
2. **动态属性**：随着物品的使用（挖矿、攻击、使用）而递增
3. **`ignoreSwapAnimation = true` 的意义**：
   - 当物品在物品栏槽位之间交换时（如按 1-9 切换快捷栏），若只有 `DAMAGE` 组件的值不同，**不会播放切换动画**
   - 防止"相同武器但耐久不同"在切换时产生不必要的视觉闪烁
   - 仅影响客户端渲染，不影响游戏逻辑

### 4.4 与 MAX_DAMAGE 的配合

```
剩余耐久 = MAX_DAMAGE - DAMAGE
耐久百分比 = (MAX_DAMAGE - DAMAGE) / MAX_DAMAGE × 100%
```

### 4.5 代码示例

**原版工具使用时的耐久损耗逻辑** — 源码位于 [ItemStack.java](minecraft-sources/net/minecraft/world/item/ItemStack.java)

```java
// 在 ItemStack 的 hurtAndBreak / hurt 方法中:
public <T extends LivingEntity> void hurtAndBreak(int amount, T entity, Consumer<T> onBroken) {
    if (!entity.level().isClientSide && entity instanceof Player) {
        Integer maxDamage = this.get(DataComponents.MAX_DAMAGE);
        if (maxDamage == null) return;  // 没有耐久上限，跳过

        // UNBREAKABLE 组件检查
        if (this.has(DataComponents.UNBREAKABLE)) return;

        int currentDamage = this.getOrDefault(DataComponents.DAMAGE, 0);
        int newDamage = currentDamage + amount;

        if (newDamage >= maxDamage) {
            // 物品毁坏
            this.shrink(1);
            onBroken.accept(entity);
        } else {
            this.set(DataComponents.DAMAGE, newDamage);
        }
    }
}
```

> 🔷 **NeoForge 说明**：在实际源码中，`hurtAndBreak` 方法会额外触发 `ItemStackEvent.ToolDamage` 事件（NeoForge 扩展），允许模组修改或拦截耐久损耗。

**给物品增加/减少耐久**：
```java
// 增加 5 点耐久损失（模拟使用 5 次）
int current = stack.getOrDefault(DataComponents.DAMAGE, 0);
int max = stack.getOrDefault(DataComponents.MAX_DAMAGE, 0);
stack.set(DataComponents.DAMAGE, Math.min(current + 5, max));

// 修复 50 点耐久
int repaired = Math.max(0, stack.getOrDefault(DataComponents.DAMAGE, 0) - 50);
stack.set(DataComponents.DAMAGE, repaired);
```

**查询剩余耐久百分比（UI 显示）**：
```java
public static float getDurabilityRatio(ItemStack stack) {
    Integer maxDamage = stack.get(DataComponents.MAX_DAMAGE);
    if (maxDamage == null || maxDamage == 0) return 1.0F;
    int damage = stack.getOrDefault(DataComponents.DAMAGE, 0);
    return 1.0F - (float) damage / (float) maxDamage;
}
```

### 4.6 持久化格式（NBT）

```nbt
{
  "components": {
    "minecraft:damage": 127
  }
}
```

### 4.7 注意事项

- **`DAMAGE` 是相对于"全新状态"的损失量**，不是剩余量
- 原版物品创建时 `DAMAGE` 组件**不在原型中设置**（`COMMON_ITEM_COMPONENTS` 不包含它）
- **查询时必须使用 `getOrDefault(DAMAGE, 0)`** 以处理"未设置 = 零损失"的语义
- **切勿**将 `DAMAGE` 设置为大于 `MAX_DAMAGE` 的值，这会导致：
  - 物品耐久条显示异常（红色满格但物品不消失）
  - 可能引发 `hurtAndBreak` 的边界条件问题
- 由于 `ignoreSwapAnimation=true`，**仅修改 `DAMAGE` 不会触发物品栏的切换动画**（这是预期行为）

---

## 5. RARITY — 稀有度

### 5.1 组件注册

```java
public static final DataComponentType<Rarity> RARITY = register(
    "rarity",
    b -> b.persistent(Rarity.CODEC)
          .networkSynchronized(Rarity.STREAM_CODEC)
);
```

### 5.2 Rarity 枚举详解

[Rarity.java](minecraft-sources/net/minecraft/world/item/Rarity.java) 中定义了一个包含 4 个等级的简单枚举：

```java
public enum Rarity implements StringRepresentable {
    COMMON(Style.EMPTY.withColor(ChatFormatting.WHITE)),           // 白色 - 普通
    UNCOMMON(Style.EMPTY.withColor(ChatFormatting.YELLOW)),        // 黄色 - 稀有
    RARE(Style.EMPTY.withColor(ChatFormatting.AQUA)),              // 青色 - 精良
    EPIC(Style.EMPTY.withColor(ChatFormatting.LIGHT_PURPLE));      // 品红 - 史诗

    private final Style style;
    Rarity(Style style) { this.style = style; }
    public Style getStyle() { return this.style; }

    public static final Codec<Rarity> CODEC = StringRepresentable.fromEnum(Rarity::values);
    public static final StreamCodec<ByteBuf, Rarity> STREAM_CODEC =
        ByteBufCodecs.stringEnumeration(Rarity::values);
}
```

### 5.3 参数详解

| 项目 | 说明 |
|-----|------|
| **组件 ID** | `minecraft:rarity` |
| **值类型** | `Rarity` 枚举 |
| **可选值** | `COMMON`, `UNCOMMON`, `RARE`, `EPIC` |
| **磁盘 Codec** | 字符串形式：`"common"`, `"uncommon"`, `"rare"`, `"epic"` |
| **网络 Codec** | `ByteBufCodecs.stringEnumeration`（字符串枚举） |
| **默认值（COMMON_ITEM_COMPONENTS）** | `Rarity.COMMON` |
| **cacheEncoding** | 否 |

### 5.4 核心作用与功能特性

1. **物品名称的颜色**：物品在物品栏、悬浮提示、命令输出中的文本颜色由 `Rarity.style` 决定
2. **附魔时的稀有度影响**：附魔书会显示其附魔的稀有度颜色
3. **原版典型配置**：
   - 大多数普通物品 → `COMMON`（白色）
   - 药水、命名牌 → `UNCOMMON`（黄色）
   - 唱片、附魔书、鞍 → `RARE`（青色）
   - 龙蛋、信标、不死图腾 → `EPIC`（品红）
4. **模组扩展**：NeoForge 通过 `Rarity.valueOf()` 动态注册新的稀有度（例如 `MYTHIC`, `LEGENDARY`）

### 5.5 代码示例

**设置物品稀有度**：
```java
public static final Item LEGENDARY_SWORD = new SwordItem(
    Tier.DIAMOND,
    new Item.Properties()
        .component(DataComponents.RARITY, Rarity.EPIC)  // 品红色名称
        .component(DataComponents.MAX_STACK_SIZE, 1)
        .component(DataComponents.MAX_DAMAGE, 2000)
);
```

**获取物品显示颜色**：
```java
Rarity rarity = stack.getOrDefault(DataComponents.RARITY, Rarity.COMMON);
ChatFormatting color = rarity.getStyle().getColor();
```

**动态改变稀有度（用于特殊物品）**：
```java
// 给这把铁镐一个特殊的稀有度（例如 Boss 掉落）
ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
pickaxe.set(DataComponents.RARITY, Rarity.EPIC);
```

### 5.6 持久化格式（NBT）

`RARITY` 组件以字符串形式存储在 `components` 标签下。由于 `Rarity` 实现了 `StringRepresentable`，Codec 通过字符串名称序列化。

```nbt
{
  "components": {
    "minecraft:rarity": "epic"
  }
}
```

| 字段 | 类型 | 含义 | 可选值 |
|-----|------|------|--------|
| `minecraft:rarity` | `String` | 物品稀有度 | `common`（默认）, `uncommon`, `rare`, `epic` |

**序列化机制**：`StringRepresentable.fromEnum(Rarity::values)` —— 通过 `Enum.name().toLowerCase(Locale.ROOT)` 转换为小写字符串。

**与旧版 NBT 的对应**：在旧版中没有 `rarity` 标签，稀有度完全由 `Item.rarity` 字段硬编码；在 1.21 之后，可通过组件对单个物品实例动态设置。

**数据驱动配置示例（JSON）**：
```json
{
  "components": {
    "minecraft:rarity": "rare"
  }
}
```

### 5.7 注意事项

- 原版只有 4 种稀有度，**模组可以扩展更多**（通过 `StringRepresentable` 的 `fromEnum` 机制）
- 当 `RARITY` 组件未设置时，查询方法应使用 `Rarity.COMMON` 作为 fallback
- **稀有度不影响游戏逻辑**（不影响耐久、伤害、堆叠等），**仅影响视觉呈现**

---

## 6. 标志位组件：UNBREAKABLE / CREATIVE_SLOT_LOCK

> ⚠️ 关于"FIRE_RESISTANT"：该名称在原版 `DataComponents` 中**并未作为组件注册**（在 [DataComponents.java](file:///F:/git/Maple%20MC%20Tutorial/docs/minecraft-sources/net/minecraft/core/component/DataComponents.java) 全文 grep 无匹配）。物品"防火"的原版实现路径是：
> - 物品掉落物（`ItemEntity`）的 `fireImmune()` 方法硬编码检查 `net.minecraft.world.item.Item#isFireResistant()`
> - 或 `DataComponents.DAMAGE_RESISTANT`（`HolderSet<DamageType>`，用于"对特定伤害类型免疫"，见 Part 06）
>
> **请不要在模组中引用 `DataComponents.FIRE_RESISTANT`**（该常量不存在）。

标志位组件使用 **`Unit` 类型** —— 一种"存在即 true，不存在即 false"的轻量级布尔表示。源码位于 [Unit.java](minecraft-sources/net/minecraft/util/Unit.java)：

```java
// Unit 是一个无数据的单例值
public final class Unit {
    public static final Unit INSTANCE = new Unit();
    public static final Codec<Unit> CODEC = Codec.unit(INSTANCE);
    public static final StreamCodec<ByteBuf, Unit> STREAM_CODEC =
        StreamCodec.unit(INSTANCE);
}
```

### 6.1 UNBREAKABLE — 不可破坏（无限耐久）

**注册**：
```java
public static final DataComponentType<Unit> UNBREAKABLE = register(
    "unbreakable",
    b -> b.persistent(Unit.CODEC)
          .networkSynchronized(Unit.STREAM_CODEC)
);
```

**参数与功能**：

| 项目 | 说明 |
|-----|------|
| **组件 ID** | `minecraft:unbreakable` |
| **值类型** | `Unit`（标志位） |
| **磁盘 Codec** | `Codec.unit(Unit.INSTANCE)` —— 编码为 JSON 中的 `"unbreakable": {}` |
| **网络 Codec** | `StreamCodec.unit(Unit.INSTANCE)` —— 只需要一个标志位就能同步 |
| **默认值** | null（不存在 = 可破坏） |
| **效果** | 物品在使用时**不会减少耐久** |

**原版检查逻辑**：
```java
// 在 ItemStack.hurtAndBreak() 中
if (this.has(DataComponents.UNBREAKABLE)) {
    return;  // 不可破坏物品，直接跳过耐久损耗
}
```

**代码示例**：
```java
// 创建一把永不损坏的钻石剑
ItemStack indestructibleSword = new ItemStack(Items.DIAMOND_SWORD);
indestructibleSword.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);

// 检查是否不可破坏
if (stack.has(DataComponents.UNBREAKABLE)) {
    // 显示特殊图标或提示
}
```

**NBT 格式**：
```nbt
{ "components": { "minecraft:unbreakable": {} } }
```

---

### 6.2 CREATIVE_SLOT_LOCK — 创造模式槽位锁定

**原版注册**（来自 [DataComponents.java:162](file:///F:/git/Maple%20MC%20Tutorial/docs/minecraft-sources/net/minecraft/core/component/DataComponents.java#L162-L162)）：
```java
public static final DataComponentType<Unit> CREATIVE_SLOT_LOCK = register(
    "creative_slot_lock",
    b -> b.networkSynchronized(Unit.STREAM_CODEC)
    // ⚠️ 注意：原版**没有** .persistent(Unit.CODEC)！
);
```

**功能特性**：
1. **在创造模式物品栏中锁定到特定槽位**：
   - 主要用于"屏障"（`Barrier`）、"命令方块"（`CommandBlockItem`）、"调试棒"（`DebugStickItem`）
   - 防止玩家通过创造模式菜单重复获取此类物品
2. **原版应用**：屏障、命令方块、调试棒等"管理员工具"默认具有此组件
3. **效果**：这些物品在创造模式物品栏中不可被重复拖出（需要通过 `/give` 获得额外数量）

**典型使用**：
```java
public BarrierItem(Item.Properties properties) {
    super(properties.component(DataComponents.CREATIVE_SLOT_LOCK, Unit.INSTANCE));
}
```

**⚠️ 重要性质 — 运行时（瞬态）组件**：
由于注册中**仅有 `networkSynchronized()` 而无 `persistent()`**：
- 此组件**不会被写入磁盘 NBT** —— 物品保存/加载时不持久化
- 它**仅在网络同步**时生效，用于客户端显示逻辑
- 因此它是一个"运行时组件"，必须在物品原型（Item 类）中显式设置

**在数据驱动 JSON 中尝试写入此组件将被忽略**：
```json
{
  "components": {
    "minecraft:creative_slot_lock": {}  // ❌ 无持久化 Codec，无法从 JSON 反序列化
  }
}
```

---

## 7. 与旧 NBT 系统的对应关系

| 旧 NBT 标签 | 新 DataComponent | 迁移说明 |
|-----------|-----------------|---------|
| `{Damage: 127}` | `DataComponents.DAMAGE` | 直接替换，值语义相同 |
| `{Unbreakable: 1b}` | `DataComponents.UNBREAKABLE` | `1b` → `Unit.INSTANCE` |
| `{CanPlaceOn: {...}}` | 独立组件 `CAN_PLACE_ON` | 见 Part 8 |
| `{display.Name: "xxx"}` | `DataComponents.CUSTOM_NAME` | 见 Part 4 |
| `{Enchantments: [...]}` | `DataComponents.ENCHANTMENTS` | 见 Part 3 |
| `Item.maxStackSize`（Java 字段） | `DataComponents.MAX_STACK_SIZE` | 从静态字段迁移为组件 |
| `Item.maxDamage`（Java 字段） | `DataComponents.MAX_DAMAGE` | 从静态字段迁移为组件 |
| `Item.rarity`（Java 字段） | `DataComponents.RARITY` | 从静态字段迁移为组件 |

### 7.1 迁移最佳实践

**旧代码（1.20 之前）**：
```java
ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
sword.setDamageValue(50);           // 设置损失 50 耐久
sword.getItem().getMaxDamage();      // 获取最大耐久
sword.getItem().getRarity(sword);    // 获取稀有度
```

**新代码（1.21+）**：
```java
ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
sword.set(DataComponents.DAMAGE, 50);
int max = sword.getOrDefault(DataComponents.MAX_DAMAGE, 0);
Rarity rarity = sword.getOrDefault(DataComponents.RARITY, Rarity.COMMON);
```

### 7.2 Item 原型与 ItemStack 实例的区别

| 操作 | 在 Item（原型）上设置 | 在 ItemStack（实例）上设置 |
|-----|----------------------|-------------------------|
| `MAX_STACK_SIZE = 16` | 所有此物品的实例都堆叠 16 | 仅这一个 ItemStack 堆叠 16 |
| `MAX_DAMAGE = 500` | 所有此物品默认有 500 耐久 | 仅这一个 ItemStack 有 500 耐久 |
| `DAMAGE = 0` | **无意义**（实例 patch 中会覆盖） | 这一把物品是全新的 |
| `UNBREAKABLE` | 所有此类物品都不可破坏 | 仅这一个 ItemStack 不可破坏 |
| `RARITY = EPIC` | 所有此类物品显示为紫色 | 仅这一个 ItemStack 显示为紫色 |

> **核心原则**：与物品"本质属性"相关的设置应放在原型上（通过 `Item.Properties`），与物品"实例状态"相关的设置应放在实例上（通过 `ItemStack.set()`）。
