# DataComponent 数据组件系统 — Part 04：显示、名称与提示组件

> **适用版本**: NeoForge 26.1.x / Minecraft 1.21.x  
> **参考源码位置**:  
> - 组件注册：[DataComponents.java](minecraft-sources/net/minecraft/core/component/DataComponents.java)  
> - 值类型：[ItemLore.java](minecraft-sources/net/minecraft/world/item/component/ItemLore.java)、[TooltipDisplay.java](minecraft-sources/net/minecraft/world/item/component/TooltipDisplay.java)、[CustomModelData.java](minecraft-sources/net/minecraft/world/item/component/CustomModelData.java)  
> - 注意：`ItemName.java`、`ItemModelData.java` 在原版中**不存在**（ITEM_NAME 的值类型是 `Component`，ITEM_MODEL 的值类型是 `Identifier`）。

---

## 目录

1. [概述](#1-概述)
2. [ITEM_NAME — 物品名称](#2-item_name--物品名称)
3. [CUSTOM_NAME — 自定义名称（铁砧命名）](#3-custom_name--自定义名称铁砧命名)
4. [ITEM_LORE — 悬浮提示附加文本](#4-item_lore--悬浮提示附加文本)
5. [ITEM_MODEL / CUSTOM_MODEL_DATA — 自定义模型标记](#5-item_model--custom_model_data--自定义模型标记)
6. [TOOLTIP_STYLE — 悬浮提示样式](#6-tooltip_style--悬浮提示样式)
7. [TOOLTIP_DISPLAY — 悬浮提示显示模式](#7-tooltip_display--悬浮提示显示模式)
8. [ENCHANTMENT_GLINT_OVERRIDE — 附魔光效覆盖](#8-enchantment_glint_override--附魔光效覆盖)
9. [综合示例：打造一个"神器"物品](#9-综合示例打造一个神器物品)

---

## 1. 概述

本章节介绍与**物品的视觉呈现**和**玩家交互信息**相关的组件。这些组件不影响游戏逻辑（战斗/挖掘/属性），但影响玩家看到的文本、模型和悬浮提示。

| 组件 | 值类型 | 默认值 | 功能 | 源码位置 |
|-----|--------|--------|------|---------|
| `ITEM_NAME` | `Component` | 物品本地化名称（不可直接修改） | 基础名称 | [DataComponents.java:131](minecraft-sources/net/minecraft/core/component/DataComponents.java#L131-L131) |
| `CUSTOM_NAME` | `Component` | null | 铁砧命名/重命名物品的自定义名称 | [DataComponents.java:122](minecraft-sources/net/minecraft/core/component/DataComponents.java#L122-L122) |
| `LORE`（常量名 = `LORE`，不是 `ITEM_LORE`） | `ItemLore` | `ItemLore.EMPTY` | 悬浮提示中显示的附加描述文本 | [DataComponents.java:137](minecraft-sources/net/minecraft/core/component/DataComponents.java#L137-L137) |
| `ITEM_MODEL` | `Identifier` | null | 自定义物品模型（资源包模型变体） | [DataComponents.java:134](minecraft-sources/net/minecraft/core/component/DataComponents.java#L134-L134) |
| `CUSTOM_MODEL_DATA` | `CustomModelData`（**record，不是 `Integer`**） | null | 自定义模型数据（旧版 `CustomModelData` NBT 的新结构化形式） | [DataComponents.java:153](minecraft-sources/net/minecraft/core/component/DataComponents.java#L153-L153) |
| `TOOLTIP_STYLE` | `Identifier`（**不是 `TooltipStyle` record**，指向数据文件） | null | 指向一个 `tooltip_style` 类型的 JSON 资源 | [DataComponents.java:199](minecraft-sources/net/minecraft/core/component/DataComponents.java#L199-L199) |
| `TOOLTIP_DISPLAY` | `TooltipDisplay` | `DEFAULT` | 哪些组件需要在提示中显示 | [DataComponents.java:156](minecraft-sources/net/minecraft/core/component/DataComponents.java#L156-L156) |
| `ENCHANTMENT_GLINT_OVERRIDE` | `Boolean` | null | 是否强制显示/隐藏附魔光效 | [DataComponents.java:163](minecraft-sources/net/minecraft/core/component/DataComponents.java#L163-L163) |

---

## 2. ITEM_NAME — 物品名称

### 2.1 组件注册

```java
public static final DataComponentType<Component> ITEM_NAME = register(
    "item_name",
    b -> b.persistent(ComponentSerialization.CODEC)
          .networkSynchronized(ComponentSerialization.STREAM_CODEC)
          .cacheEncoding()
);
```

### 2.2 值类型

`net.minecraft.network.chat.Component`（聊天组件文本系统）：
- `Component.literal("文字")` → 固定文字
- `Component.translatable("key", ...args)` → 可翻译文本
- `Component.empty()` → 空文本

### 2.3 功能特性

1. **只读的"基础名称"**：在原版物品中，`ITEM_NAME` 是物品"自身的名称"（即 `item.minecraft.diamond_sword`）
2. **显示优先级**：当物品同时有 `CUSTOM_NAME` 时，`CUSTOM_NAME` 会显示；否则使用 `ITEM_NAME`
3. **不支持运行时修改**：修改 `ITEM_NAME` 通常是模组扩展行为（例如修改一把钻石剑的基础名称为"神之剑"）

### 2.4 代码示例

**获取物品显示名称**：
```java
Component getName(ItemStack stack) {
    Component customName = stack.get(DataComponents.CUSTOM_NAME);
    if (customName != null) return customName;
    
    Component itemName = stack.getOrDefault(DataComponents.ITEM_NAME,
        Component.translatable(stack.getItem().getDescriptionId()));
    return itemName;
}
```

**强制显示基础名称**（忽略重命名）：
```java
Component baseName = stack.get(DataComponents.ITEM_NAME);
if (baseName == null) {
    // 没有设置 ITEM_NAME，使用 Item 的默认本地化名称
    baseName = Component.translatable(stack.getItem().getDescriptionId(stack));
}
```

### 2.5 持久化格式（NBT）

> **重要说明**：在原版中，`ITEM_NAME` 组件实际上是在物品构建时**动态计算**的（从 `Item.getDescriptionId(stack)`），它**不会被持久化到 NBT 中**。这是一种"动态组件"的特殊用法。虽然注册时声明了 `persistent(ComponentSerialization.CODEC)`，但原版物品原型不会显式保存它到磁盘。

**模组开发者**可以通过数据驱动的方式为物品设置自定义的 `ITEM_NAME`（此时会持久化）：

```nbt
{
  "components": {
    "minecraft:item_name": {
      "text": "传说之剑",
      "italic": true,
      "color": "gold"
    }
  }
}
```

| 字段 | 类型 | 说明 |
|-----|------|------|
| `minecraft:item_name` | `Compound`（JSON 文本格式） | 物品基础名称（`Component` 类型） |
| `.text` | `String` | 文本内容 |
| `.italic` / `.color` / `.bold` 等 | `Boolean` / `String` | 标准 Minecraft 文本样式字段 |

**数据驱动配置示例（JSON）**：
```json
{
  "components": {
    "minecraft:item_name": {
      "text": "传说之剑",
      "color": "gold"
    }
  }
}
```

---

## 3. CUSTOM_NAME — 自定义名称（铁砧命名）

### 3.1 组件注册

```java
public static final DataComponentType<Component> CUSTOM_NAME = register(
    "custom_name",
    b -> b.persistent(ComponentSerialization.CODEC)
          .networkSynchronized(ComponentSerialization.STREAM_CODEC)
          .cacheEncoding()
);
```

### 3.2 功能特性

1. **铁砧命名**：玩家在铁砧中输入文字时，这个文字被保存到 `CUSTOM_NAME`
2. **优先显示**：物品在物品栏、对话、聊天中显示 `CUSTOM_NAME`（如果存在）
3. **斜体样式**：原版会给 `CUSTOM_NAME` 添加斜体样式
4. **影响铁砧惩罚**：重命名物品会触发 `REPAIR_COST` 的惩罚计算

### 3.3 代码示例

**使用铁砧命名物品**：
```java
// 在 AnvilMenu.java 中
void setCustomName(ItemStack stack, String newName) {
    if (newName == null || newName.isEmpty()) {
        stack.remove(DataComponents.CUSTOM_NAME);  // 清除名称
    } else {
        Component customName = Component.literal(newName)
            .withStyle(ChatFormatting.ITALIC);  // 原版添加斜体
        stack.set(DataComponents.CUSTOM_NAME, customName);
    }
}
```

**通过命令设置**（`/give` 命令的 data 参数）：
```json
{
  "components": {
    "minecraft:custom_name": "{\"text\":\"屠龙者\",\"italic\":true,\"color\":\"red\"}"
  }
}
```

**运行时查询**：
```java
Component custom = stack.get(DataComponents.CUSTOM_NAME);
if (custom != null) {
    // 显示自定义名称
    player.sendSystemMessage(Component.literal("此物品名为: ").append(custom));
}
```

### 3.4 持久化格式（NBT）

`CUSTOM_NAME` 组件使用 Minecraft 的标准 **JSON 文本格式**（即 `ComponentSerialization.CODEC`）存储。这是游戏中最常见的富文本序列化方案。

```nbt
{
  "components": {
    "minecraft:custom_name": {
      "text": "屠龙者",
      "italic": true,
      "color": "red"
    }
  }
}
```

| 字段 | 类型 | 说明 |
|-----|------|------|
| `minecraft:custom_name` | `Compound`（JSON 文本） | 物品自定义名称（`Component` 类型） |
| `.text` | `String` | 基础文本内容 |
| `.italic` / `.color` / `.bold` | `Boolean` / `String` | 文本样式字段 |
| `.extra` | `List` | 附加文本部分（用于复杂的多段格式文本） |
| `.clickEvent` / `.hoverEvent` | `Compound` | 交互事件（可选） |

**与旧版 NBT 的对应**：
- 旧版：`{display: {Name: "{\"text\":\"屠龙者\",\"italic\":true}"}}`
- 新版：`{"components": {"minecraft:custom_name": {"text": "屠龙者", "italic": true, "color": "red"}}}`
- 格式从「字符串形式的 JSON」升级为「原生 compound」，更易读且支持更好的命令操作

**数据驱动配置示例**：
```json
{
  "components": {
    "minecraft:custom_name": {
      "text": "屠龙者",
      "italic": true,
      "color": "red"
    }
  }
}
```

---

## 4. LORE — 悬浮提示附加文本（常量名 `LORE`，不是 `ITEM_LORE`）

### 4.1 组件注册

```java
public static final DataComponentType<ItemLore> LORE = register(
    "lore",
    b -> b.persistent(ItemLore.CODEC)
          .networkSynchronized(ItemLore.STREAM_CODEC)
          .cacheEncoding()
);
```

### 4.2 ItemLore 值类型

```java
public record ItemLore(List<Component> lines) {
    
    public static final ItemLore EMPTY = new ItemLore(List.of());
    
    public static final Codec<ItemLore> CODEC = ComponentSerialization.CODEC
        .listOf()
        .xmap(ItemLore::new, ItemLore::lines);
}
```

### 4.3 功能特性

1. **悬浮提示的附加描述**：在物品的所有常规信息后显示（在附魔、属性、耐久等之后）
2. **每行都是独立的 Component**：支持颜色、格式、点击事件、悬停事件
3. **原版用法**：
   - 知识书的配方提示
   - 唱片的曲目描述
   - 生物桶的生物名称
4. **模组用法**：物品背景故事、任务提示、稀有度说明

### 4.4 代码示例

**添加多行描述**：
```java
ItemStack legendarySword = new ItemStack(Items.DIAMOND_SWORD);

List<Component> loreLines = List.of(
    Component.literal("传说中的武器").withStyle(ChatFormatting.GOLD),
    Component.literal("由上古巨龙之牙锻造").withStyle(ChatFormatting.DARK_PURPLE),
    Component.literal(""),  // 空行
    Component.literal("需要等级 30").withStyle(ChatFormatting.RED),
    Component.literal("点击右键以觉醒").withStyle(ChatFormatting.AQUA, ChatFormatting.ITALIC)
);

legendarySword.set(DataComponents.LORE, new ItemLore(loreLines));
```

**使用便捷方法**（从原版源码）：
```java
// 在 Item 类
public void appendHoverText(ItemStack stack, Item.TooltipContext context,
                           List<Component> tooltip, TooltipFlag flag) {
    ItemLore lore = stack.get(DataComponents.LORE);
    if (lore != null) {
        for (Component line : lore.lines()) {
            tooltip.add(line);
        }
    }
}
```

**动态添加/替换 LORE**：
```java
// 在已有的基础上添加新行
stack.update(DataComponents.LORE, ItemLore.EMPTY, current -> {
    List<Component> newLines = new ArrayList<>(current.lines());
    newLines.add(Component.literal("[已绑定]").withStyle(ChatFormatting.RED));
    return new ItemLore(newLines);
});
```

### 4.5 持久化格式（NBT）

`LORE` 组件使用 `ItemLore.CODEC` 序列化，本质上是一个 **`Component` 列表**（`List<Component>`），每行一个文本都是独立的 JSON 文本 compound。

```nbt
{
  "components": {
    "minecraft:lore": [
      "{\"text\":\"传说中的武器\",\"color\":\"gold\"}",
      "{\"text\":\"由上古巨龙之牙锻造\",\"color\":\"dark_purple\"}",
      "{\"text\":\"\"}",
      "{\"text\":\"点击右键以觉醒\",\"color\":\"aqua\",\"italic\":true}"
    ]
  }
}
```

| 字段 | 类型 | 说明 |
|-----|------|------|
| `minecraft:lore` | `List<String>` | 悬浮提示文本行列表（每行一个 JSON 文本字符串） |

> 注意：虽然 Codec 内部将每个 Component 序列化为一个字符串形式的 JSON 文本（序列化字符串），而不是直接的 compound。这是 `ItemLore.CODEC = ComponentSerialization.CODEC.listOf().xmap(...)` 的结果。

**与旧版 NBT 的对应**：
- 旧版：`{display: {Lore: ["{\"text\":\"...\", \"color\":\"gold\"}", ...]}`
- 新版：`{"components": {"minecraft:lore": [...]}}`
- 格式相同，只是位置从 `display.Lore` 移到了 `components.minecraft:lore`

**数据驱动配置示例（JSON）**：
```json
{
  "components": {
    "minecraft:lore": [
      {"text": "第一行", "color": "gold"},
      {"text": "第二行", "color": "gray"}
    ]
  }
}
```

---

## 5. ITEM_MODEL / CUSTOM_MODEL_DATA — 自定义模型标记

### 5.1 ITEM_MODEL 组件

**原版注册**（来自 [DataComponents.java:134](minecraft-sources/net/minecraft/core/component/DataComponents.java#L134-L134)）：
```java
public static final DataComponentType<Identifier> ITEM_MODEL = register(
    "item_model",
    b -> b.persistent(Identifier.CODEC)
          .networkSynchronized(Identifier.STREAM_CODEC)
          .cacheEncoding()
);
```

**功能**：
- 指定此物品使用的自定义**物品模型 Identifier**（例如 `"mymod:special_sword"`）
- 覆盖默认的 `item/minecraft/diamond_sword.json` 模型
- 主要用于**资源包**定制

### 5.2 CUSTOM_MODEL_DATA 组件（⚠️ 值类型不是 `Integer`，而是 `CustomModelData` record）

> ⚠️ **重要修正**：文档旧版声称 `CUSTOM_MODEL_DATA` 值类型是 `Integer`，这是 **1.20.4 之前**的旧实现。
>
> **自 1.21 起**，`DataComponents.CUSTOM_MODEL_DATA` 注册为 `DataComponentType<CustomModelData>`，其中：
>
> ```java
> // 来自 net.minecraft.world.item.component.CustomModelData.java
> public record CustomModelData(
>     List<Float> floats,
>     List<Boolean> flags,
>     List<String> strings,
>     List<Integer> colors
> ) {
>     public static final CustomModelData DEFAULT = new CustomModelData(List.of(), List.of(), List.of(), List.of());
> }
> ```
>
> 原版注册（[DataComponents.java:153](minecraft-sources/net/minecraft/core/component/DataComponents.java#L153-L153)）：
> ```java
> public static final DataComponentType<CustomModelData> CUSTOM_MODEL_DATA = register(
>     "custom_model_data",
>     b -> b.persistent(CustomModelData.CODEC)
>           .networkSynchronized(CustomModelData.STREAM_CODEC)
>           .cacheEncoding()
> );
> ```

**功能**：
- 结构化的自定义模型数据，支持 4 种列表：浮点值、布尔标志、字符串键、颜色整数
- 旧版单整数标记 `custom_model_data: 5` 依然兼容（会被映射为 `floats[0]=5.0f`）
- 在资源包模型 JSON 中可通过 `overrides` 引用 `custom_model_data.floats[i]`、`custom_model_data.flags[i]` 等谓词

### 5.3 代码示例

**使用 ITEM_MODEL**：
```java
ItemStack customWeapon = new ItemStack(Items.DIAMOND_SWORD);
customWeapon.set(DataComponents.ITEM_MODEL,
    Identifier.of("mymod", "custom_weapon/glowing_blade"));
// 客户端会加载 assets/mymod/models/item/custom_weapon/glowing_blade.json
```

**使用 CUSTOM_MODEL_DATA（1.21 新语义）**：
```java
ItemStack stack = new ItemStack(Items.LEATHER_CHESTPLATE);

// 单整数兼容用法（最常见）
stack.set(DataComponents.CUSTOM_MODEL_DATA,
    new CustomModelData(List.of(5f), List.of(), List.of(), List.of()));

// 完整结构用法（高级资源包）
stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(
    List.of(1.0f, 2.5f),                   // floats
    List.of(true, false),                  // flags
    List.of("tier1", "enchanted"),         // strings
    List.of(0xFFAA00, 0x00AAFF)            // colors
));
```

**两者区别**：
| 特性 | ITEM_MODEL | CUSTOM_MODEL_DATA |
|-----|-----------|-------------------|
| 值类型 | `Identifier` | `CustomModelData`（4 列表 record） |
| 精确性 | 直接指定模型路径 | 需在模型 JSON 中配置 `overrides`，可引用 `floats[i]` / `flags[i]` / `strings[i]` / `colors[i]` |
| 1.21 推荐 | ✅ 新模组优先使用 | ⚠️ 保留给高级/动态的资源包变体 |

### 5.4 持久化格式（NBT）

`ITEM_MODEL` 组件使用 `Identifier.CODEC` 序列化为字符串形式的命名空间 ID；
`CUSTOM_MODEL_DATA` 组件使用 `CustomModelData.CODEC` 序列化为 **包含 4 个列表的 compound**。

```nbt
{
  "components": {
    "minecraft:item_model": "mymod:custom_weapon/glowing_blade",
    "minecraft:custom_model_data": {
      "floats": [1.0f, 2.5f],
      "flags": [true, false],
      "strings": ["tier1", "enchanted"],
      "colors": [16754080, 43699]   // 0xFFAA00, 0x00AAFF
    }
  }
}
```

| 字段 | 类型 | 说明 |
|-----|------|------|
| `minecraft:item_model` | `String` | 物品模型 Identifier（`namespace:path` 格式） |
| `minecraft:custom_model_data.floats` | `List<Float>` | 浮点数列表 |
| `minecraft:custom_model_data.flags` | `List<Boolean>` | 布尔标志列表 |
| `minecraft:custom_model_data.strings` | `List<String>` | 字符串键列表 |
| `minecraft:custom_model_data.colors` | `List<Int>` | ARGB 颜色整数列表 |

**与旧版 NBT 的对应**：
- 旧版（1.20 及之前）：`{CustomModelData: 5}`（仅支持单整数标记）
- 新版（1.21）：`{"components": {"minecraft:custom_model_data": {"floats": [5.0f]}}}`

**数据驱动配置示例（JSON）**：
```json
{
  "components": {
    "minecraft:item_model": "mymod:glowing_blade",
    "minecraft:custom_model_data": {
      "floats": [1.0, 2.5],
      "flags": [true, false],
      "strings": ["tier1"],
      "colors": [16754080]
    }
  }
}
```

---

## 6. TOOLTIP_STYLE — 悬浮提示样式（⚠️ 值类型是 `Identifier`，不是 `TooltipStyle` record）

### 6.1 组件注册

**原版注册**（[DataComponents.java:199](minecraft-sources/net/minecraft/core/component/DataComponents.java#L199-L199)）：
```java
// ⚠️ 注意：这里是 Identifier，不是 TooltipStyle！
public static final DataComponentType<Identifier> TOOLTIP_STYLE = register(
    "tooltip_style",
    b -> b.persistent(Identifier.CODEC)
          .networkSynchronized(Identifier.STREAM_CODEC)
          .cacheEncoding()
);
```

这个 Identifier 指向一个 **`minecraft:tooltip_style` 类型的 JSON 数据文件**（`assets/<namespace>/tooltip_style/<path>.json`）。每个 `tooltip_style` 文件内部才保存 `{ background_color, border_color_start, border_color_end }` 等颜色字段（注意：原版 tooltip_style 数据实际只有这 3 个字段，没有 `title_color` / `text_color`），由数据资源加载器解析。

### 6.2 TooltipStyle 数据文件结构（⚠️ 概念性描述，不是独立的 Java 类文件）

> ⚠️ 说明：原版源码中**不存在** `TooltipStyle.java` 这个独立文件。`tooltip_style` 是一个 **`Registry` 类型**（即资源包数据类型），其 JSON 结构直接由 `TooltipStyleManager` / `TooltipStyleLoader` 解析。下面是对该 JSON 数据字段的概念性描述（用于理解 tooltip_style JSON 的结构）：

```json
// assets/<namespace>/tooltip_style/<path>.json 的内容结构示例
{
  "background_color": -267386864,   // 0xF0100010，默认深灰色半透明背景
  "border_color_start": 1347420159, // 0x505000FF，蓝紫色渐变起始
  "border_color_end": 67109119      // 0x0400FFFF（实际默认值示例）
}
```

**字段说明**：
| 字段 | 类型 | 默认值（原版 DEFAULT 样式） | 含义 |
|-----|------|----------------------------|------|
| `background_color` | `Int`（ARGB，可为负数） | `-267386864` (0xF0100010) | 悬浮提示背景色 |
| `border_color_start` | `Int` | `1347420159` (0x505000FF) | 渐变边框的起始颜色 |
| `border_color_end` | `Int` | `67109119` (0x0400FFFF) | 渐变边框的结束颜色 |

### 6.3 颜色格式

颜色使用 **ARGB 整数**（0xAARRGGBB）：
- `0xF0100010` = 透明度 F0 + R 10 + G 00 + B 10 = 深灰色半透明背景
- `0x505000FF` = 50% 透明度 + 蓝紫色边框起点

### 6.4 代码示例（⚠️ 必须用 Identifier 指向 tooltip_style 数据文件）

**步骤 1：** 创建数据文件 `assets/<namespace>/tooltip_style/quest.json`：
```json
{
  "background_color": 4026531840,     // 0xF0300000
  "border_color_start": 4289335296,   // 0xFFAA0000
  "border_color_end": 4284925952      // 0xFF660000
}
```

**步骤 2：** 在物品上设置组件（值是 Identifier，不是 TooltipStyle record！）：
```java
ItemStack questItem = new ItemStack(Items.COMPASS);
questItem.set(DataComponents.TOOLTIP_STYLE, Identifier.of("mymod", "quest"));
```

**原版药水的特殊样式**：`PotionItem` 通过给药水写入 `DataComponents.TOOLTIP_STYLE = Identifier.of("minecraft", "potion")` 来区分不同药水的悬浮提示颜色；具体颜色保存在 `assets/minecraft/tooltip_style/potion.json`。

### 6.5 持久化格式（NBT）

`TOOLTIP_STYLE` 组件存储为 **Identifier 字符串**。颜色字段在被引用的 `tooltip_style` JSON 数据文件内部，不存储在物品组件上。

```nbt
{
  "components": {
    "minecraft:tooltip_style": "mymod:quest"
  }
}
```

| 字段 | 类型 | 说明 |
|-----|------|------|
| `minecraft:tooltip_style` | `String` | Identifier 字符串，指向 `assets/<namespace>/tooltip_style/<path>.json` |

**被引用的 tooltip_style JSON 数据文件字段：**
| 字段 | 类型 | 默认值（原版 `DEFAULT`） | 说明 |
|-----|------|-------------------|------|
| `background_color` | `Int` | `0xF0100010`（十进制 -267386864） | 悬浮提示背景色（ARGB 整数） |
| `border_color_start` | `Int` | `0x505000FF` | 边框渐变起始颜色 |
| `border_color_end` | `Int` | `0x28007F` | 边框渐变结束颜色 |

**颜色格式说明**：使用 **有符号 32 位 ARGB 整数**（`0xAARRGGBB`）。在 JSON 中表示为十进制整数（正数或负数）。

**数据驱动配置示例**：
```json
{
  "components": {
    "minecraft:tooltip_style": "minecraft:potion"
  }
}
```

---

## 7. TOOLTIP_DISPLAY — 悬浮提示显示模式

### 7.1 组件注册

```java
public static final DataComponentType<TooltipDisplay> TOOLTIP_DISPLAY = register(
    "tooltip_display",
    b -> b.persistent(TooltipDisplay.CODEC)
          .networkSynchronized(TooltipDisplay.STREAM_CODEC)
          .cacheEncoding()
);
```

### 7.2 TooltipDisplay 值类型

```java
public record TooltipDisplay(Set<TooltipDisplayMode> hidden) {
    
    public static final TooltipDisplay DEFAULT = new TooltipDisplay(Set.of());
    // DEFAULT 表示不隐藏任何东西
    
    public static final Codec<TooltipDisplay> CODEC = ...;
}

// 可隐藏的悬浮提示元素
public enum TooltipDisplayMode implements StringRepresentable {
    ENCHANTMENTS,    // 隐藏附魔列表
    MODIFIERS,       // 隐藏属性修饰器
    DYE_COLOR,       // 隐藏染色颜色
    UNBREAKABLE,     // 隐藏"无限耐久"标签
    CAN_PLACE,       // 隐藏可放置方块列表
    CAN_BREAK,       // 隐藏可破坏方块列表
    ADDITIONAL,      // 隐藏附加信息
    NAME;            // 隐藏物品名称
    
    // 也可以用 hide_all 隐藏全部
    public static final TooltipDisplay HIDE_ALL = new TooltipDisplay(
        Set.copyOf(Arrays.asList(values())));
}
```

### 7.3 功能特性

- **选择性隐藏悬浮提示元素**：可以隐藏不需要的信息行
- **原版应用**：刷怪蛋隐藏名称、命令方块隐藏特定信息、"伪装物品" 隐藏附魔
- **模组应用**：剧情物品只显示名称，不显示技术细节

### 7.4 代码示例

**创建"纯净显示"的物品**（只有名称和描述）：
```java
TooltipDisplay cleanDisplay = new TooltipDisplay(Set.of(
    TooltipDisplayMode.ENCHANTMENTS,
    TooltipDisplayMode.MODIFIERS,
    TooltipDisplayMode.UNBREAKABLE
));

ItemStack mysteryItem = new ItemStack(Items.NETHER_STAR);
mysteryItem.set(DataComponents.CUSTOM_NAME,
    Component.literal("神秘之星").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC));
mysteryItem.set(DataComponents.LORE, new ItemLore(List.of(
    Component.literal("它散发着古老的气息").withStyle(ChatFormatting.GRAY)
)));
mysteryItem.set(DataComponents.ENCHANTMENTS,
    new ItemEnchantments(Map.of(Enchantments.POWER, 5), false));  // 有附魔但不显示
mysteryItem.set(DataComponents.TOOLTIP_DISPLAY, cleanDisplay);
```

**完全隐藏悬浮提示**（极端情况）：
```java
hiddenItem.set(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.HIDE_ALL);
```

### 7.5 持久化格式（NBT）

`TOOLTIP_DISPLAY` 组件存储一个 `Set<TooltipDisplayMode>`，序列化为字符串枚举列表。

```nbt
{
  "components": {
    "minecraft:tooltip_display": {
      "hidden": ["enchantments", "modifiers", "unbreakable"]
    }
  }
}
```

| 字段 | 类型 | 可选值 | 说明 |
|-----|------|--------|------|
| `hidden` | `List<String>` | `enchantments`, `modifiers`, `dye_color`, `unbreakable`, `can_place`, `can_break`, `additional`, `name` | 要隐藏的悬浮提示元素 |

**可用的枚举值**（`TooltipDisplayMode`）：
| 枚举值 | 效果 |
|-------|------|
| `enchantments` | 隐藏附魔列表 |
| `modifiers` | 隐藏属性修饰器（攻击伤害、速度等） |
| `dye_color` | 隐藏染色颜色说明 |
| `unbreakable` | 隐藏"无限耐久"标签 |
| `can_place` | 隐藏可放置方块列表（冒险模式） |
| `can_break` | 隐藏可破坏方块列表（冒险模式） |
| `additional` | 隐藏附加信息行 |
| `name` | 隐藏物品名称 |

**与旧版 NBT 的对应**：
- 旧版：`{HideFlags: N}`（位掩码：1=隐藏附魔、2=隐藏属性、4=隐藏耐久、8=隐藏药水效果）
- 新版：使用显式字符串列表，更易读且可扩展

**数据驱动配置示例**：
```json
{
  "components": {
    "minecraft:tooltip_display": {
      "hidden": ["enchantments", "modifiers"]
    }
  }
}
```

---

## 8. ENCHANTMENT_GLINT_OVERRIDE — 附魔光效覆盖

### 8.1 组件注册

```java
public static final DataComponentType<Boolean> ENCHANTMENT_GLINT_OVERRIDE = register(
    "enchantment_glint_override",
    b -> b.persistent(Codec.BOOL)
          .networkSynchronized(ByteBufCodecs.BOOL)
          .cacheEncoding()
);
```

### 8.2 功能特性

三态布尔值：
| 值 | 效果 |
|---|------|
| `null`（不设置） | 默认行为 —— 有附魔就显示光效，没有就不显示 |
| `true` | **强制显示**光效（即使物品没有附魔） |
| `false` | **强制隐藏**光效（即使物品有附魔） |

### 8.3 代码示例

**有附魔但不显示光效**（外观保持干净）：
```java
ItemStack subtleSword = new ItemStack(Items.IRON_SWORD);
ItemEnchantments.Mutable enchants = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
enchants.set(Enchantments.SHARPNESS, 5);
subtleSword.set(DataComponents.ENCHANTMENTS, enchants.toImmutable());
subtleSword.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, false);  // 不显示光效
```

**无附魔但显示光效**（特殊视觉效果）：
```java
ItemStack magicalItem = new ItemStack(Items.GOLD_INGOT);
magicalItem.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);  // 即使没有附魔也发光
```

### 8.4 持久化格式（NBT）

`ENCHANTMENT_GLINT_OVERRIDE` 是一个**三态布尔值**（`Boolean`），由 `Codec.BOOL` 序列化。它有三种有效状态：

```nbt
{
  "components": {
    "minecraft:enchantment_glint_override": true
  }
}
```

| 值 | 含义 |
|----|------|
| `true` | 强制显示附魔光效（即使物品没有附魔） |
| `false` | 强制隐藏附魔光效（即使物品有附魔） |
| `null`（未设置） | 默认行为 —— 有附魔则显示，无附魔则不显示 |

> 注意：此组件是一个**客户端渲染标志**，不影响游戏逻辑。

**与旧版 NBT 的对应**：旧版中没有独立的"光效覆盖"字段，只能通过添加隐形附魔（如 `Enchantments.LUCK` 等级 0）来伪造光效。1.21 提供了显式开关。

**数据驱动配置示例**：
```json
{
  "components": {
    "minecraft:enchantment_glint_override": true
  }
}
```

---

## 9. 综合示例：打造一个"神器"物品

让我们创建一个拥有所有视觉效果的"传说级武器"：

```java
ItemStack createLegendaryWeapon() {
    ItemStack stack = new ItemStack(Items.DIAMOND_SWORD);
    
    // 1. 基础属性
    stack.set(DataComponents.MAX_STACK_SIZE, 1);
    stack.set(DataComponents.MAX_DAMAGE, 3000);
    stack.set(DataComponents.RARITY, Rarity.EPIC);
    
    // 2. 附魔
    ItemEnchantments.Mutable enchants = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
    enchants.set(Enchantments.SHARPNESS, 10);
    enchants.set(Enchantments.FIRE_ASPECT, 3);
    enchants.set(Enchantments.UNBREAKING, 5);
    enchants.set(Enchantments.SWEEPING_EDGE, 5);
    stack.set(DataComponents.ENCHANTMENTS, enchants.toImmutable());
    
    // 3. 名称与样式
    stack.set(DataComponents.CUSTOM_NAME,
        Component.literal("★ 黎明之刃 ★")
            .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
            .withStyle(s -> s.withItalic(false))  // 不使用斜体
    );
    
    // 4. 描述文本
    stack.set(DataComponents.LORE, new ItemLore(List.of(
        Component.literal(""),  // 空行
        Component.literal("当第一缕阳光照亮世界，").withStyle(ChatFormatting.GRAY),
        Component.literal("此剑便已存在。").withStyle(ChatFormatting.GRAY),
        Component.literal(""),
        Component.literal("✦ 击杀时恢复生命值").withStyle(ChatFormatting.RED),
        Component.literal("✦ 对亡灵造成额外伤害").withStyle(ChatFormatting.RED),
        Component.literal(""),
        Component.literal("仅受光明祝福者可使用").withStyle(ChatFormatting.YELLOW, ChatFormatting.ITALIC)
    )));
    
    // 5. 自定义模型
    stack.set(DataComponents.ITEM_MODEL, Identifier.of("legendary", "dawn_blade"));
    // ⚠️ CUSTOM_MODEL_DATA 的值类型是 CustomModelData record，不是 Integer
    stack.set(DataComponents.CUSTOM_MODEL_DATA,
        new CustomModelData(List.of(1001.0F), List.of(), List.of(), List.of()));

    // 6. 自定义悬浮样式（金色主题）
    // ⚠️ TOOLTIP_STYLE 的值类型是 Identifier，指向一个 tooltip_style JSON 数据文件
    //    不能直接 new TooltipStyle()，而是要在资源包中创建数据文件后引用
    //    例如 assets/legendary/tooltip_style/golden.json
    stack.set(DataComponents.TOOLTIP_STYLE, Identifier.of("legendary", "golden"));
    
    // 7. 强化附魔光效（确保显示光效）
    stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
    
    // 8. 不可破坏（但隐藏不可破坏标签以免破坏氛围）
    stack.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
    stack.set(DataComponents.TOOLTIP_DISPLAY,
        new TooltipDisplay(Set.of(TooltipDisplayMode.UNBREAKABLE)));  // 仅隐藏"无限耐久"
    
    // 9. 高修复惩罚（防止滥用）
    stack.set(DataComponents.REPAIR_COST, 50);
    
    return stack;
}
```

**显示效果**：
- 名称：金色粗体 "★ 黎明之刃 ★"（不斜体）
- 悬浮提示：金色背景 + 渐变金色边框
- 第一行显示附魔（锋利 X、火焰附加 III 等）
- 之后显示描述文本（灰色 Italic 故事 + 红色功能描述）
- 不显示"无限耐久"标签
- 物品外观：使用 `legendary:dawn_blade` 模型 + 附魔光效

---

## 10. 显示组件的工作流程图

```
玩家将鼠标悬停在物品上
           ↓
获取 ItemStack 的组件集合
           ↓
┌────────────────────────────────────────┐
│  1. 绘制顶部：NAME                      │
│     └─ 优先 CUSTOM_NAME (有则用)         │
│        └─ 否则 ITEM_NAME (或默认)        │
│                                          │
│  2. 检查 TOOLTIP_DISPLAY.hidden         │
│     └─ 决定哪些元素不显示                │
│                                          │
│  3. 显示附魔 (若 ENCHANTMENTS 非空)       │
│     └─ 除非 TOOLTIP_DISPLAY 隐藏         │
│                                          │
│  4. 显示属性修饰 (若 ATTRIBUTE_MODIFIERS)│
│     └─ 按 Display 策略隐藏/显示/覆盖     │
│                                          │
│  5. 显示耐久 (若 MAX_DAMAGE + DAMAGE)    │
│  6. 显示可放置/可破坏 (冒险模式)          │
│  7. 显示染色颜色 (若 DYED_COLOR)         │
│  8. 显示 UNBREAKABLE 标签                │
│                                          │
│  9. 显示 LORE (若存在) → 总是在最后       │
└────────────────────────────────────────┘
           ↓
应用 TOOLTIP_STYLE 的背景颜色和边框颜色
           ↓
客户端 GUI 渲染完整的 Tooltip 矩形
```

> **设计要点**：每个"显示组件"只负责定义**内容**和**是否显示**，不负责**具体渲染逻辑**。实际绘制由 `ItemStack.getTooltipLines()` 在客户端执行，不同组件按固定顺序叠加显示。这让服务端只需同步"要显示什么"，客户端根据自身偏好渲染（例如可访问性选项可以改变文字大小）。
