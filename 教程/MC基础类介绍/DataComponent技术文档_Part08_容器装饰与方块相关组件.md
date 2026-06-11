# DataComponent 数据组件系统 — Part 08：容器、装饰与方块相关组件

> **适用版本**: NeoForge 26.1.x / Minecraft 1.21.x  
> **参考源码位置**: [ItemContainerContents.java](minecraft-sources/net/minecraft/world/item/component/ItemContainerContents.java)、[CustomData.java](minecraft-sources/net/minecraft/world/item/component/CustomData.java)、[DyedItemColor.java](minecraft-sources/net/minecraft/world/item/component/DyedItemColor.java)、[ArmorTrim.java](minecraft-sources/net/minecraft/world/item/equipment/trim/ArmorTrim.java)、[BannerPatternLayers.java](minecraft-sources/net/minecraft/world/level/block/entity/BannerPatternLayers.java)、[AdventureModePredicate.java](minecraft-sources/net/minecraft/world/item/AdventureModePredicate.java)、[LockCode.java](minecraft-sources/net/minecraft/world/LockCode.java)、[SeededContainerLoot.java](minecraft-sources/net/minecraft/world/item/component/SeededContainerLoot.java)、[DebugStickState.java](minecraft-sources/net/minecraft/world/item/component/DebugStickState.java)、[TypedEntityData.java](minecraft-sources/net/minecraft/world/item/component/TypedEntityData.java)

---

## 目录

1. [概述](#1-概述)
2. [CONTAINER — 物品容器内容（箱子/漏斗/潜影盒）](#2-container--物品容器内容箱子漏斗潜影盒)
3. [CONTAINER_LOOT — 战利品表（宝箱/刷怪箱）](#3-container_loot--战利品表宝箱刷怪箱)
4. [LOCK — 容器锁（铁钥匙）](#4-lock--容器锁铁钥匙)
5. [CAN_PLACE_ON — 可放置方块（冒险模式）](#5-can_place_on--可放置方块冒险模式)
6. [CAN_BREAK — 可破坏方块（冒险模式）](#6-can_break--可破坏方块冒险模式)
7. [DYED_COLOR — 染色颜色（皮革盔甲/羊毛）](#7-dyed_color--染色颜色皮革盔甲羊毛)
8. [TRIM — 盔甲纹饰](#8-trim--盔甲纹饰)
9. [BASE_COLOR — 旗帜基础颜色](#9-base_color--旗帜基础颜色)
10. [BANNER_PATTERNS — 旗帜图案](#10-banner_patterns--旗帜图案)
11. [BLOCK_ENTITY_DATA — 方块实体数据](#11-block_entity_data--方块实体数据)
12. [BLOCK_STATE — 方块状态](#12-block_state--方块状态)
13. [POT_DECORATIONS — 陶罐装饰](#13-pot_decorations--陶罐装饰)
14. [NOTE_BLOCK_SOUND — 音符盒音符（头颅）](#14-note_block_sound--音符盒音符头颅)
15. [RECIPES — 知识之书已解锁配方](#15-recipes--知识之书已解锁配方)
16. [LODESTONE_TRACKER — 磁石指南针](#16-lodestone_tracker--磁石指南针)
17. [DEBUG_STICK_STATE — 调试棒状态](#17-debug_stick_state--调试棒状态)
18. [装饰与方块物品综合示例](#18-装饰与方块物品综合示例)

---

## 1. 概述

本章节介绍与 **方块物品** 和 **装饰物品** 相关的组件。这些组件让"物品放置到世界中"时能携带特定的状态：

- **容器物品**（箱子、潜影盒、漏斗）：保存容器中的物品
- **方块物品**（命令方块、刷怪笼、旗帜、花盆、床、附魔台等）：保存方块实体的 NBT 数据
- **装饰物品**（皮革盔甲、旗帜、陶罐、纹饰盔甲）：保存颜色、图案等视觉数据
- **冒险模式控制**：控制玩家在冒险模式下可以放置/破坏哪些方块

这些组件的共同特点是**物品 <-> 方块实体 之间的双向数据传递**：
- **物品 → 方块**：放置时将组件数据写入方块实体 NBT
- **方块 → 物品**：破坏/拾取时将方块实体 NBT 写入物品组件

| 组件 | 值类型 | 典型物品 | 功能 |
|-----|--------|---------|------|
| `CONTAINER` | `ItemContainerContents` | 箱子、潜影盒、漏斗 | 存储容器内的物品列表 |
| `CONTAINER_LOOT` | `SeededContainerLoot` | 战利品箱、刷怪笼矿车 | 战利品表引用（首次打开时生成内容）|
| `LOCK` | `LockCode` | 上锁的箱子 | 容器锁（需特定钥匙才能打开）|
| `CAN_PLACE_ON` | `AdventureModePredicate` | 所有可放置方块 | 冒险模式下可放置的方块白名单 |
| `CAN_BREAK` | `AdventureModePredicate` | 工具/武器 | 冒险模式下可破坏的方块白名单 |
| `DYED_COLOR` | `DyedItemColor` | 皮革盔甲、玻璃、床 | 基础染色颜色（record，包含 rgb）|
| `TRIM` | `ArmorTrim` | 任意盔甲 | 盔甲纹饰（图案 + 材料）|
| `BASE_COLOR` | `DyeColor` (枚举) | 旗帜 | 旗帜的底色色 |
| `BANNER_PATTERNS` | `BannerPatternLayers` | 旗帜 | 叠加的图案层 |
| `BLOCK_ENTITY_DATA` | `TypedEntityData<BlockEntityType<?>>` | 命令方块、刷怪笼等 | 方块实体类型 + 额外 NBT |
| `BLOCK_STATE` | `BlockStateProperties` | 方块物品 | 方块状态属性覆盖 |
| `POT_DECORATIONS` | `PotDecorations` | 陶罐 | 4 个面的装饰材料 |
| `NOTE_BLOCK_SOUND` | `Identifier` | 头颅 | 放置在音符盒上时播放的声音 |
| `RECIPES` | `List<RecipeHolder>` | 知识之书 | 已解锁的配方列表 |
| `LODESTONE_TRACKER` | `LodestoneTracker` | 指南针 | 磁石坐标 + 维度 |
| `DEBUG_STICK_STATE` | `DebugStickState` | 调试棒 | 调试棒当前选中的方块状态 |

---

## 2. CONTAINER — 物品容器内容（箱子/漏斗/潜影盒）

### 2.1 组件注册

```java
public static final DataComponentType<ItemContainerContents> CONTAINER = register(
    "container",
    b -> b.persistent(ItemContainerContents.CODEC)
          .networkSynchronized(ItemContainerContents.STREAM_CODEC)
          .cacheEncoding()
);
```

### 2.2 ItemContainerContents 值类型

```java
// 存储"容器"物品中已有的物品列表
// 当一个箱子被破坏时，里面的物品会被保存到箱子物品中；再次放置时会被还原
public record ItemContainerContents(List<ItemStack> items) {
    
    public static final ItemContainerContents EMPTY =
        new ItemContainerContents(List.of());
    
    // === Codec（按槽位序列化物品列表）===
    public static final Codec<ItemContainerContents> CODEC =
        ItemStack.OPTIONAL_CODEC  // 可空 ItemStack Codec（空槽 = ItemStack.EMPTY）
            .listOf()
            .xmap(ItemContainerContents::new, ItemContainerContents::items);
    
    // === 工具方法：根据槽位获取 ===
    public @Nullable ItemStack copyItem(int slot) {
        return slot >= 0 && slot < this.items.size() ?
            this.items.get(slot).copy() : null;
    }
    
    // === 遍历槽位（支持跳过空槽）===
    public <T> void nonEmptyItems(BiConsumer<Integer, ItemStack> consumer) {
        for (int i = 0; i < this.items.size(); i++) {
            ItemStack stack = this.items.get(i);
            if (!stack.isEmpty()) consumer.accept(i, stack);
        }
    }
}
```

### 2.3 原版应用场景

**潜影盒**（最典型的容器物品）：
- 潜影盒中放入物品后被破坏 → 物品被保存到 `CONTAINER` 组件
- 再次放置潜影盒 → 物品从 `CONTAINER` 还原到方块实体
- 物品栏中鼠标悬浮 → 显示潜影盒内容的预览界面

**箱子/陷阱箱/漏斗**：
- 带 `SilkTouch`（精准采集）附魔挖掘时 → 保存 `CONTAINER` 内容
- 不带精准采集 → 物品掉落（不写入容器组件）

### 2.4 代码示例

**创建带物品的潜影盒**：
```java
// 方法 A：直接通过 NBT（命令中常用）
ItemStack shulkerBox = new ItemStack(Items.LIME_SHULKER_BOX);

List<ItemStack> contents = List.of(
    new ItemStack(Items.DIAMOND, 32),
    new ItemStack(Items.EMERALD, 16),
    ItemStack.EMPTY,  // 空槽位
    new ItemStack(Items.NETHERITE_SWORD)
);

shulkerBox.set(DataComponents.CONTAINER, new ItemContainerContents(contents));
shulkerBox.set(DataComponents.CUSTOM_NAME,
    Component.literal("宝箱").withStyle(ChatFormatting.GREEN));
```

**原版潜影盒的放置/破坏流程**：
```java
// === 放置时（BlockItem.place）===
public InteractionResult place(BlockPlaceContext context) {
    // ... 正常放置逻辑 ...
    
    // 如果物品有 CONTAINER 组件 → 写入 ShulkerBoxBlockEntity
    ItemStack item = context.getItemInHand();
    ItemContainerContents contents = item.get(DataComponents.CONTAINER);
    
    if (contents != null && context.getLevel() instanceof ServerLevel serverLevel) {
        BlockEntity be = serverLevel.getBlockEntity(context.getClickedPos());
        if (be instanceof ShulkerBoxBlockEntity shulkerBox) {
            // 逐个物品放入容器
            contents.nonEmptyItems((slot, stack) -> {
                shulkerBox.setItem(slot, stack.copy());
            });
        }
    }
    
    return InteractionResult.sidedSuccess(level.isClientSide);
}

// === 破坏时（ShulkerBoxBlock.playerWillDestroy）===
public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
    BlockEntity be = level.getBlockEntity(pos);
    if (be instanceof ShulkerBoxBlockEntity shulkerBox &&
        !level.isClientSide && player.isCreative() &&
        !shulkerBox.isEmpty() && !player.getAbilities().instabuild) {
        
        // 创建掉落物品 + 写入 CONTAINER
        ItemStack drop = new ItemStack(Blocks.LIME_SHULKER_BOX);  // 对应颜色
        drop.set(DataComponents.CONTAINER, shulkerBox.createItemContents());
        drop.set(DataComponents.CUSTOM_NAME, shulkerBox.getDisplayName());
        
        // 阻止内部物品散落（容器被整体保存）
        level.updateNeighbourForOutputSignal(pos, state.getBlock());
    }
    
    super.playerWillDestroy(level, pos, state, player);
}
```

**命令中使用**：
```
# 给一个装有钻石的黑色潜影盒
/give @p minecraft:black_shulker_box[
    container=[
        {slot:0, item:"minecraft:diamond", count:64},
        {slot:1, item:"minecraft:diamond_block", count:4}
    ],
    custom_name='{"text":"钻石盒","italic":false}'
]
```

### 2.5 持久化格式（NBT）

`CONTAINER` 组件使用 `ItemContainerContents.CODEC` 序列化，内部是一个 **物品列表**（`List<ItemStack>`），每个物品按槽位存储。

```nbt
{
  "components": {
    "minecraft:container": [
      {
        "slot": 0,
        "item": {
          "id": "minecraft:diamond",
          "count": 64
        }
      },
      {
        "slot": 1,
        "item": {
          "id": "minecraft:netherite_sword",
          "count": 1,
          "components": {
            "minecraft:enchantments": {
              "minecraft:sharpness": 5
            }
          }
        }
      }
    ]
  }
}
```

| 字段 | 类型 | 说明 |
|-----|------|------|
| `minecraft:container` | `List<Compound>` | 容器物品列表 |
| `.slot` | `Int` | 物品所在槽位编号（从 0 开始） |
| `.item` | `Compound` | 物品本身（标准 ItemStack NBT 格式） |
| `.item.id` | `String` | 物品注册 ID |
| `.item.count` | `Int` | 物品数量 |
| `.item.components` | `Compound` | 物品的 DataComponent 组件（可选，嵌套结构） |

**与旧版 NBT 的对应**：
- 旧版：`{BlockEntityTag: {Items: [{Slot: 0b, id: "minecraft:diamond", Count: 64b}, ...]}}`
- 新版：`{"components": {"minecraft:container": [...]}}`
- 结构基本一致，只是从 `BlockEntityTag.Items` 移到了 `components.minecraft:container`

**数据驱动配置示例**：
```json
{
  "components": {
    "minecraft:container": [
      {
        "slot": 0,
        "item": {
          "id": "minecraft:diamond",
          "count": 64
        }
      }
    ]
  }
}
```

---

## 3. CONTAINER_LOOT — 战利品表（宝箱/刷怪箱）

### 3.1 组件注册

```java
public static final DataComponentType<SeededContainerLoot> CONTAINER_LOOT = register(
    "container_loot",
    b -> b.persistent(SeededContainerLoot.CODEC)
);
```

### 3.2 SeededContainerLoot 值类型

```java
// 引用一个战利品表（loot table）作为容器内容的来源
// 与 CONTAINER 的区别：
//   CONTAINER = 实际存储的物品（固定内容）
//   CONTAINER_LOOT = 战利品表引用（首次打开时随机生成内容）
public record SeededContainerLoot(
    ResourceKey<LootTable> lootTable,  // 战利品表的位置（如 "minecraft:chests/simple_dungeon"）
    long seed                           // 随机种子（相同种子 → 相同内容）
) {
    public static final Codec<SeededContainerLoot> CODEC = RecordCodecBuilder.create(
        i -> i.group(
            LootTable.KEY_CODEC.fieldOf("loot_table").forGetter(SeededContainerLoot::lootTable),
            Codec.LONG.optionalFieldOf("seed", 0L).forGetter(SeededContainerLoot::seed)
        ).apply(i, SeededContainerLoot::new)
    );
}
```

### 3.3 原版应用

**宝箱矿车**：生成时带有 `CONTAINER_LOOT` → 被破坏后掉落宝箱矿车 → 再次放置时根据战利品表生成内容。

**刷怪笼矿车**：类似逻辑，根据 `ENTITY_DATA` 和 `CONTAINER_LOOT` 生成。

### 3.4 代码示例

**创建"地下城宝箱"**：
```java
ItemStack dungeonChest = new ItemStack(Items.CHEST);

// 指向原版地牢战利品表（首次打开时生成内容）
dungeonChest.set(DataComponents.CONTAINER_LOOT,
    new SeededContainerLoot(
        ResourceKey.create(Registries.LOOT_TABLE,
            Identifier.of("minecraft:chests/simple_dungeon")),
        level.getRandom().nextLong()  // 随机种子（每个宝箱内容不同）
    )
);

dungeonChest.set(DataComponents.CUSTOM_NAME,
    Component.literal("地牢宝箱").withStyle(ChatFormatting.DARK_GRAY));
```

**首次打开时填充战利品**：
```java
// ChestBlockEntity.startOpen 或 containerOpeners 变化时：
public void onOpen(Player player) {
    // 1. 如果有 CONTAINER_LOOT → 生成战利品
    SeededContainerLoot loot = this.getComponent(DataComponents.CONTAINER_LOOT);
    if (loot != null) {
        LootTable table = player.level().getServer()
            .reloadableRegistries().getLootTable(loot.lootTable());
        
        // 生成战利品（填充容器槽位）
        LootParams params = new LootParams.Builder((ServerLevel) player.level())
            .withParameter(LootContextParams.ORIGIN,
                Vec3.atCenterOf(this.getBlockPos()))
            .withParameter(LootContextParams.THIS_ENTITY, player)
            .withOptionalParameter(LootContextParams.BLOCK_STATE,
                this.getBlockState())
            .create(LootContextParamSets.CHEST);
        
        table.fill(this, params, loot.seed());
        
        // 生成后移除 CONTAINER_LOOT（避免重复生成）
        this.removeComponent(DataComponents.CONTAINER_LOOT);
        
        // 如果物品也有 CONTAINER → 直接使用固定内容
        ItemContainerContents contents = this.getComponent(DataComponents.CONTAINER);
        if (contents != null) {
            // 已处理...
        }
    }
}
```

### 3.5 持久化格式（NBT）

`CONTAINER_LOOT` 组件使用 `SeededContainerLoot.CODEC` 序列化，存储**战利品表引用**和**随机种子**。首次打开容器时根据 loot_table + seed 生成具体内容。

```nbt
{
  "components": {
    "minecraft:container_loot": {
      "loot_table": "minecraft:chests/simple_dungeon",
      "seed": 1234567890
    }
  }
}
```

| 字段 | 类型 | 默认值 | 说明 |
|-----|------|--------|------|
| `loot_table` | `String` | **必需** | 战利品表的资源位置（Registry Key，如 `minecraft:chests/simple_dungeon`） |
| `seed` | `Long` | `0` | 随机种子（相同种子 → 相同内容；0 = 使用世界随机种子） |

**与旧版 NBT 的对应**：
- 旧版：`{BlockEntityTag: {LootTable: "minecraft:chests/simple_dungeon", LootTableSeed: 1234567890L}}`
- 新版：从 `BlockEntityTag.LootTable` / `LootTableSeed` 移到 `components.minecraft:container_loot`
- 语义完全相同

**数据驱动配置示例**：
```json
{
  "components": {
    "minecraft:container_loot": {
      "loot_table": "minecraft:chests/end_city_treasure",
      "seed": 42
    }
  }
}
```

---

## 4. LOCK — 容器锁（铁钥匙）

### 4.1 组件注册

```java
public static final DataComponentType<LockCode> LOCK = register(
    "lock",
    b -> b.persistent(LockCode.CODEC)
);
```

### 4.2 LockCode 值类型

```java
// 容器的锁：只有当玩家手持一个 CUSTOM_NAME 与 password 相同的物品时才能打开
public record LockCode(String key) {
    public static final LockCode NO_LOCK = new LockCode("");  // 空字符串 = 无锁
    
    public static final Codec<LockCode> CODEC = Codec.STRING
        .xmap(LockCode::new, LockCode::key);
    
    // 检查玩家是否能用当前物品打开此锁
    public boolean unlocksWith(@Nullable ItemStack keyItem) {
        if (this.key.isEmpty()) return true;  // 无锁 → 任何人可打开
        if (keyItem == null || keyItem.isEmpty()) return false;
        
        // 玩家手持物品的 CUSTOM_NAME 必须与 key 完全匹配
        Component name = keyItem.get(DataComponents.CUSTOM_NAME);
        return name != null && this.key.equals(name.getString());
    }
}
```

### 4.3 原版应用

**上锁的箱子**：使用命令/数据包生成带锁的箱子，只有持有正确命名的"钥匙"才能打开。

**命令示例**：
```
# 给一个带锁的箱子（需要命名为"秘银钥匙"的物品才能打开）
/give @p minecraft:chest[
    lock="秘银钥匙",
    custom_name='{"text":"神秘宝箱","color":"gold","italic":false}'
]

# 给一把钥匙（需要命名为"秘银钥匙"）
/give @p minecraft:iron_ingot[
    custom_name='{"text":"秘银钥匙","color":"blue","italic":false}'
]
```

### 4.4 代码示例

**原版开箱检查逻辑**：
```java
// 在 BaseContainerBlockEntity.canOpen 中：
public boolean canOpen(Player player) {
    LockCode lock = this.getComponent(DataComponents.LOCK);
    
    // 检查主手物品
    if (lock != null && !lock.unlocksWith(player.getMainHandItem())) {
        // 检查副手物品
        if (!lock.unlocksWith(player.getOffhandItem())) {
            // 无法打开 → 显示消息
            player.displayClientMessage(
                Component.translatable("container.isLocked", this.getDisplayName()),
                true);
            return false;
        }
    }
    return true;
}
```

**通过命令方块设置锁**：
```java
// 在数据包/命令方块中使用
/data modify block <x> <y> <z> lock
    set value {LockKey:"我的钥匙"}
```

### 4.5 持久化格式（NBT）

`LOCK` 组件使用 `LockCode.CODEC` 序列化，内部是一个**简单字符串**（钥匙名）。

```nbt
{
  "components": {
    "minecraft:lock": "秘银钥匙"
  }
}
```

| 字段 | 类型 | 默认值 | 说明 |
|-----|------|--------|------|
| `minecraft:lock` | `String` | `""`（空字符串 = 无锁）| 钥匙名称；玩家手持物品的 CUSTOM_NAME 必须与此完全匹配才能打开容器 |

**与旧版 NBT 的对应**：
- 旧版：`{BlockEntityTag: {Lock: "秘银钥匙"}}`
- 新版：`{"components": {"minecraft:lock": "秘银钥匙"}}`
- 语义完全相同，位置从 `BlockEntityTag.Lock` 移到 `components.minecraft:lock`

**数据驱动配置示例**：
```json
{
  "components": {
    "minecraft:lock": "管理员钥匙",
    "minecraft:custom_name": {
      "text": "神秘宝箱",
      "color": "gold",
      "italic": false
    }
  }
}
```

---

## 5. CAN_PLACE_ON — 可放置方块（冒险模式）

### 5.1 组件注册

```java
public static final DataComponentType<AdventureModePredicate> CAN_PLACE_ON = register(
    "can_place_on",
    b -> b.persistent(AdventureModePredicate.CODEC)
          .networkSynchronized(AdventureModePredicate.STREAM_CODEC)
);
```

### 5.2 AdventureModePredicate 值类型

```java
// 冒险模式下的白名单/黑名单
// 用于：
//   CAN_PLACE_ON — 物品可以放置在哪些方块上
//   CAN_BREAK    — 工具可以破坏哪些方块
public record AdventureModePredicate(List<BlockPredicate> predicates, boolean showInTooltip) {
    
    // 内部的单个谓词（可以按方块或方块标签匹配）
    public record BlockPredicate(Optional<TagKey<Block>> tag,
                                 Optional<Holder<Block>> block) {
        // 检查给定方块是否匹配此谓词
        boolean test(BlockState state) {
            return tag.map(t -> state.is(t)).orElse(true) &&
                   block.map(b -> state.is(b)).orElse(true);
        }
    }
    
    public static final Codec<AdventureModePredicate> CODEC = ...;
    
    // 检查整体是否允许放置/破坏此方块
    public boolean test(BlockState state) {
        for (BlockPredicate predicate : this.predicates) {
            if (predicate.test(state)) return true;
        }
        return false;  // 任何谓词都不匹配 → 不允许
    }
}
```

### 5.3 原版应用

**冒险地图制作**：地图制作者使用 `CAN_PLACE_ON` 和 `CAN_BREAK` 来控制玩家在冒险模式下的交互能力。

### 5.4 命令示例

```
# 给一个只能放在钻石块和绿宝石块上的红石火把
/give @p minecraft:redstone_torch[
    can_place_on={
        predicates:[
            {blocks:"minecraft:diamond_block"},
            {blocks:"minecraft:emerald_block"}
        ],
        show_in_tooltip:true
    }
]
```

**代码示例**：
```java
// 放置检查逻辑（在 BlockItem 中）
public InteractionResult place(BlockPlaceContext context) {
    // 冒险模式检查
    if (context.getPlayer() != null &&
        context.getPlayer().gameMode.getGameModeForPlayer() == GameMode.ADVENTURE) {
        
        AdventureModePredicate canPlace = context.getItemInHand()
            .get(DataComponents.CAN_PLACE_ON);
        
        if (canPlace != null) {
            BlockState targetState = context.getLevel()
                .getBlockState(context.getClickedPos().relative(context.getClickedFace()));
            
            if (!canPlace.test(targetState)) {
                return InteractionResult.FAIL;  // 不允许放置
            }
        }
    }
    
    // ... 正常放置逻辑 ...
}
```

### 5.5 持久化格式（NBT）

`CAN_PLACE_ON` 和 `CAN_BREAK` 都使用 `AdventureModePredicate.CODEC` 序列化，存储方块谓词列表。

```nbt
{
  "components": {
    "minecraft:can_place_on": {
      "predicates": [
        {"blocks": "minecraft:diamond_block"},
        {"blocks": "minecraft:emerald_block"},
        {"tag": "minecraft:logs"}
      ],
      "show_in_tooltip": true
    }
  }
}
```

| 字段 | 类型 | 默认值 | 说明 |
|-----|------|--------|------|
| `predicates` | `List<Compound>` | **必需** | 方块谓词列表（匹配任一即可）|
| `predicates[].blocks` | `String` | — | 匹配的方块 ID（或多值：`["stone", "cobblestone"]`）|
| `predicates[].tag` | `String` | — | 匹配的方块标签（如 `minecraft:logs`）|
| `show_in_tooltip` | `Boolean` | `true` | 是否在物品悬浮提示中显示 |

**与旧版 NBT 的对应**：
- 旧版：`{CanPlaceOn: ["#minecraft:logs", "minecraft:diamond_block"]}`（字符串列表）
- 旧版：`{CanDestroy: ["minecraft:stone", "minecraft:cobblestone"]}`
- 新版：使用结构化的 `predicates` 对象数组，功能相同但更灵活

**数据驱动配置示例**：
```json
{
  "components": {
    "minecraft:can_place_on": {
      "predicates": [
        {"blocks": "minecraft:diamond_block"},
        {"tag": "minecraft:logs"}
      ],
      "show_in_tooltip": true
    }
  }
}
```

---

## 6. CAN_BREAK — 可破坏方块（冒险模式）

### 6.1 组件注册

```java
public static final DataComponentType<AdventureModePredicate> CAN_BREAK = register(
    "can_break",
    b -> b.persistent(AdventureModePredicate.CODEC)
          .networkSynchronized(AdventureModePredicate.STREAM_CODEC)
);
```

### 6.2 功能特性

- **与 `CAN_PLACE_ON` 使用完全相同的值类型**（`AdventureModePredicate`）
- **控制玩家在冒险模式下能用此工具破坏哪些方块**
- 默认情况下，冒险模式玩家**不能破坏任何方块**（需要显式设置 `CAN_BREAK`）

### 6.3 命令示例

```
# 给一把只能挖石头和圆石的铁镐
/give @p minecraft:iron_pickaxe[
    can_break={
        predicates:[
            {tag:"minecraft:mineable/stone"},
            {blocks:"minecraft:stone"},
            {blocks:"minecraft:cobblestone"}
        ],
        show_in_tooltip:true
    },
    custom_name='{"text":"石匠之镐","color":"stone_gray","italic":false}'
]
```

### 6.4 代码示例

**破坏检查**：
```java
// 在 PlayerInteractionManager 中检查
public boolean canUseGameMasterBlocks() {
    // ...
    if (this.gameMode == GameMode.ADVENTURE) {
        // 需要 CAN_BREAK 才能破坏
        AdventureModePredicate canBreak =
            this.player.getMainHandItem().get(DataComponents.CAN_BREAK);
        if (canBreak == null || !canBreak.test(targetState)) {
            return false;
        }
    }
    return true;
}
```

### 6.5 持久化格式（NBT）

`CAN_BREAK` 与 `CAN_PLACE_ON` 使用相同的 `AdventureModePredicate.CODEC`，格式完全一致。

```nbt
{
  "components": {
    "minecraft:can_break": {
      "predicates": [
        {"tag": "minecraft:mineable/pickaxe"},
        {"blocks": "minecraft:stone"}
      ],
      "show_in_tooltip": true
    }
  }
}
```

| 字段 | 类型 | 默认值 | 说明 |
|-----|------|--------|------|
| `predicates` | `List<Compound>` | **必需** | 可破坏方块的谓词列表 |
| `show_in_tooltip` | `Boolean` | `true` | 是否在物品悬浮提示中显示 |

**数据驱动配置示例**：
```json
{
  "components": {
    "minecraft:can_break": {
      "predicates": [
        {"tag": "minecraft:mineable/pickaxe"},
        {"blocks": ["minecraft:stone", "minecraft:cobblestone"]}
      ]
    }
  }
}
```

---

## 7. DYED_COLOR — 染色颜色（皮革盔甲/羊毛）

> 原版实现见 [DyedItemColor.java](minecraft-sources/net/minecraft/world/item/component/DyedItemColor.java)。
> 组件注册见 [DataComponents.java:222](minecraft-sources/net/minecraft/core/component/DataComponents.java#L222-L224)：
> `public static final DataComponentType<DyedItemColor> DYED_COLOR = register("dyed_color", b -> b.persistent(DyedItemColor.CODEC).networkSynchronized(DyedItemColor.STREAM_CODEC).cacheEncoding())`。
> ⚠️ **常见错误**：文档中常把值类型写成 `Integer` / `int`，并添上不存在的 `show_in_tooltip` 字段。原版是 record `DyedItemColor(int rgb)`。

### 7.1 组件注册

```java
// 来自 DataComponents.java
public static final DataComponentType<DyedItemColor> DYED_COLOR = register(
    "dyed_color",
    b -> b.persistent(DyedItemColor.CODEC)
          .networkSynchronized(DyedItemColor.STREAM_CODEC)
          .cacheEncoding()
);
```

### 7.2 DyedItemColor 值类型

```java
// 来自 DyedItemColor.java
public record DyedItemColor(int rgb) implements TooltipProvider {
    public static final Codec<DyedItemColor> CODEC =
        ExtraCodecs.RGB_COLOR_CODEC.xmap(DyedItemColor::new, DyedItemColor::rgb);
    public static final StreamCodec<ByteBuf, DyedItemColor> STREAM_CODEC =
        StreamCodec.composite(ByteBufCodecs.INT, DyedItemColor::rgb, DyedItemColor::new);

    // 皮革的本色（棕褐色）；当组件不存在时，渲染器会回落到这个值
    public static final int LEATHER_COLOR = -6265536;   // 0xFFA06540（ARGB 带 alpha=255）

    // 染色混合：多个染料混合得到加权平均颜色
    public static DyedItemColor applyDyes(@Nullable DyedItemColor currentDye, List<DyeColor> dyes) { ... }

    // 把颜色写入 ItemStack 的便利方法
    public static ItemStack applyDyes(ItemStack stack, List<DyeColor> dyes) { ... }

    // 悬浮提示：普通模式显示 "染色"（灰色斜体），advanced 模式显示 "#RRGGBB"
    @Override
    public void addToTooltip(Item.TooltipContext ctx, Consumer<Component> consumer,
                             TooltipFlag flag, DataComponentGetter components) {
        if (flag.isAdvanced()) {
            consumer.accept(Component.translatable("item.color",
                String.format(Locale.ROOT, "#%06X", this.rgb)).withStyle(ChatFormatting.GRAY));
        } else {
            consumer.accept(Component.translatable("item.dyed")
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }
    }
}
```

### 7.3 功能特性

- **只存一个 RGB 颜色整数**（低 24 位有效；原版用 `ARGB.color(0, r, g, b)` 构造，即最高 8 位为 0）
- 用于：皮革盔甲、染料涂过的陶片、旗帜/陶罐的图案颜色等
- **默认值**：皮革类物品的默认色 `0xA06540`（即 `LEATHER_COLOR` 的 RGB 部分）——由渲染器在 `getOrDefault` 时提供
- 可在炼药锅中清洗（移除 `DYED_COLOR` 组件 → 回到默认颜色）

### 7.4 代码示例

**创建彩色皮革盔甲套装**：
```java
// 红色皮革胸甲（组件接受 DyedItemColor，不能直接传 int）
ItemStack redChestplate = new ItemStack(Items.LEATHER_CHESTPLATE);
redChestplate.set(DataComponents.DYED_COLOR, new DyedItemColor(0xFF0000));
redChestplate.set(DataComponents.CUSTOM_NAME,
    Component.literal("烈焰守护者").withStyle(ChatFormatting.RED));

// 蓝色皮革头盔
ItemStack blueHelmet = new ItemStack(Items.LEATHER_HELMET);
blueHelmet.set(DataComponents.DYED_COLOR, new DyedItemColor(0x00AAFF));

// 绿色皮革护腿
ItemStack greenLeggings = new ItemStack(Items.LEATHER_LEGGINGS);
greenLeggings.set(DataComponents.DYED_COLOR, new DyedItemColor(0x55FF55));

// 多种染料混色
ItemStack mixedBoots = new ItemStack(Items.LEATHER_BOOTS);
mixedBoots.set(DataComponents.DYED_COLOR,
    DyedItemColor.applyDyes(null, List.of(DyeColor.RED, DyeColor.BLUE))); // 紫色
```

**在命令中使用**：
```
# 给一件金色皮革胸甲（1.21 新语法）
/give @p minecraft:leather_chestplate[
    dyed_color={rgb:16766720},
    custom_name='{"text":"金甲","color":"gold","italic":false}'
]
# 16766720 = 0xFFD700（金色）
```

### 7.5 持久化格式（NBT / JSON）

**Codec**：`DyedItemColor.CODEC`（即 `ExtraCodecs.RGB_COLOR_CODEC`）

```nbt
{
  "components": {
    "minecraft:dyed_color": { "rgb": 16711680 }    // 红色（0xFF0000）
  }
}
```

| 字段 | 类型 | 说明 |
|-----|------|------|
| `rgb` | `Int` | 24 位 RGB 颜色整数（0 = 黑色，0xFFFFFF = 白色，0xFF0000 = 红色） |

⚠️ 注意：原版 codec 只有一个字段 `rgb`，**没有** `show_in_tooltip` 字段（文档中常出现此错误）。是否显示提示由 `addToTooltip` 方法与 `TooltipFlag` 决定。

**常见颜色参考**：
| 颜色 | RGB 值 | 十六进制 |
|-----|--------|---------|
| 红色 | 16711680 | `0xFF0000` |
| 绿色 | 65280 | `0x00FF00` |
| 蓝色 | 255 | `0x0000FF` |
| 白色 | 16777215 | `0xFFFFFF` |
| 金色 | 16766720 | `0xFFD700` |

**与旧版 NBT 的对应**：
- 旧版：`{display: {color: 16711680}}`
- 新版：`{"components": {"minecraft:dyed_color": {"rgb": 16711680}}}`

**数据驱动配置示例**：
```json
{
  "components": {
    "minecraft:dyed_color": { "rgb": 16711680 }
  }
}
```

---

## 8. TRIM — 盔甲纹饰

### 8.1 组件注册

```java
public static final DataComponentType<ArmorTrim> TRIM = register(
    "trim",
    b -> b.persistent(ArmorTrim.CODEC)
          .networkSynchronized(ArmorTrim.STREAM_CODEC)
          .cacheEncoding()
);
```

### 8.2 ArmorTrim 值类型

```java
// 盔甲纹饰（在锻造台上用纹饰模板 + 材料应用）
public record ArmorTrim(
    Holder<TrimMaterial> material,   // 材料（决定颜色：金锭、铁锭、钻石等）
    Holder<TrimPattern> pattern,     // 图案（海岸、沙丘、眼睛、哨兵等）
    boolean showInTooltip             // 是否在悬浮提示中显示
) {
    // === 原版纹饰材料（10 种）===
    // minecraft:amethyst   (紫水晶)
    // minecraft:copper     (铜)
    // minecraft:diamond    (钻石)
    // minecraft:emerald    (绿宝石)
    // minecraft:gold       (金)
    // minecraft:iron       (铁)
    // minecraft:lapis      (青金石)
    // minecraft:netherite  (下界合金)
    // minecraft:quartz     (石英)
    // minecraft:redstone   (红石)
    
    // === 原版纹饰图案（11 种）===
    // minecraft:coast      (海岸)
    // minecraft:dune       (沙丘)
    // minecraft:eye        (眼睛)
    // minecraft:host       (宿主)
    // minecraft:raiser     (提升者)
    // minecraft:rib        (肋骨)
    // minecraft:sentry     (哨兵)
    // minecraft:shaper     (塑造者)
    // minecraft:silence    (沉默)
    // minecraft:snout      (猪鼻)
    // minecraft:spire      (尖塔)
    // minecraft:tide       (潮汐)
    // minecraft:vex        (恼鬼)
    // minecraft:ward       (守卫)
    // minecraft:wayfinder  (寻路者)
    // minecraft:wild       (荒野)
    
    public static final Codec<ArmorTrim> CODEC = RecordCodecBuilder.create(
        i -> i.group(
            TrimMaterial.CODEC.fieldOf("material").forGetter(ArmorTrim::material),
            TrimPattern.CODEC.fieldOf("pattern").forGetter(ArmorTrim::pattern),
            Codec.BOOL.optionalFieldOf("show_in_tooltip", true)
                .forGetter(ArmorTrim::showInTooltip)
        ).apply(i, ArmorTrim::new)
    );
}
```

### 8.3 代码示例

**创建带钻石纹饰的下界合金盔甲**：
```java
ItemStack trimmedHelmet = new ItemStack(Items.NETHERITE_HELMET);

// 钻石材料 + 哨兵图案
trimmedHelmet.set(DataComponents.TRIM, new ArmorTrim(
    BuiltInRegistries.TRIM_MATERIAL.getHolder(
        new ResourceKey<>(Registries.TRIM_MATERIAL,
            Identifier.of("minecraft:diamond"))).get(),
    BuiltInRegistries.TRIM_PATTERN.getHolder(
        new ResourceKey<>(Registries.TRIM_PATTERN,
            Identifier.of("minecraft:sentry"))).get(),
    true  // 在悬浮提示中显示
));

// 附魔（可选）
ItemEnchantments.Mutable enchants = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
enchants.set(Enchantments.PROTECTION, 4);
enchants.set(Enchantments.UNBREAKING, 3);
trimmedHelmet.set(DataComponents.ENCHANTMENTS, enchants.toImmutable());
```

**在锻造台上应用纹饰（简化版）**：
```java
// SmithingTrimRecipe 实现
public ItemStack assemble(SmithingRecipeInput input) {
    // 检查：基础物品（盔甲）+ 模板（TrimPattern） + 材料（TrimMaterial）
    ItemStack baseItem = input.base();
    ItemStack templateItem = input.template();
    ItemStack materialItem = input.addition();
    
    // 验证材料和模板类型...
    
    // 生成带纹饰的盔甲
    ItemStack result = baseItem.copy();
    result.set(DataComponents.TRIM, new ArmorTrim(
        getTrimMaterial(materialItem),
        getTrimPattern(templateItem),
        true
    ));
    return result;
}
```

**命令中使用**：
```
# 给一件带"海岸"纹饰（绿宝石材料）的钻石胸甲
/give @p minecraft:diamond_chestplate[
    trim={
        material:"minecraft:emerald",
        pattern:"minecraft:coast"
    },
    enchantments={minecraft:protection:4}
]
```

### 8.5 持久化格式（NBT）

`TRIM` 组件使用 `ArmorTrim.CODEC` 序列化，包含纹饰材料、图案和显示开关。材料与图案通过**注册表引用**存储。

```nbt
{
  "components": {
    "minecraft:trim": {
      "material": "minecraft:emerald",
      "pattern": "minecraft:coast",
      "show_in_tooltip": true
    }
  }
}
```

| 字段 | 类型 | 默认值 | 说明 |
|-----|------|--------|------|
| `material` | `String` | **必需** | 纹饰材料的注册表 ID（如 `minecraft:gold`, `minecraft:diamond`） |
| `pattern` | `String` | **必需** | 纹饰图案的注册表 ID（如 `minecraft:coast`, `minecraft:sentry`, `minecraft:dune`） |
| `show_in_tooltip` | `Boolean` | `true` | 是否在悬浮提示中显示纹饰信息 |

**原版纹饰材料（10 种）**：`iron`, `copper`, `gold`, `diamond`, `netherite`, `emerald`, `redstone`, `lapis`, `amethyst`, `quartz`

**原版纹饰图案**：`coast`, `dune`, `eye`, `host`, `raiser`, `rib`, `sentry`, `shaper`, `silence`, `snout`, `spire`, `tide`, `vex`, `ward`, `wayfinder`, `wild`

**与旧版 NBT 的对应**：
- 旧版：`{Trim: {Material: "minecraft:emerald", Pattern: "minecraft:coast"}}`
- 新版：`{"components": {"minecraft:trim": {...}}}`
- 语义完全相同，只是键名从大写改为小写 snake_case

**数据驱动配置示例**：
```json
{
  "components": {
    "minecraft:trim": {
      "material": "minecraft:netherite",
      "pattern": "minecraft:silence",
      "show_in_tooltip": true
    }
  }
}
```

---

## 9. BASE_COLOR — 旗帜基础颜色

### 9.1 组件注册

```java
public static final DataComponentType<DyableColor> BASE_COLOR = register(
    "base_color",
    b -> b.persistent(DyableColor.CODEC)
          .networkSynchronized(DyableColor.STREAM_CODEC)
          .cacheEncoding()
);
```

### 9.2 DyableColor 值类型

```java
// 可染色物品的基础颜色
// 实际上是 DyeColor 枚举 + 对应的 RGB 颜色值
public record DyableColor(DyeColor color) {
    // 16 种原版染料颜色
    // WHITE(16383902), ORANGE(16351261), MAGENTA(13061821), LIGHT_BLUE(3847130),
    // YELLOW(16701501), LIME(8439583), PINK(15961002), GRAY(4673362),
    // LIGHT_GRAY(10329495), CYAN(1481884), PURPLE(8073150), BLUE(2437522),
    // BROWN(5320730), GREEN(3887386), RED(11743532), BLACK(1908001)
    
    public static final Codec<DyableColor> CODEC =
        DyeColor.CODEC.xmap(DyableColor::new, DyableColor::color);
}
```

### 9.3 代码示例

**创建红色旗帜**：
```java
ItemStack redBanner = new ItemStack(Items.RED_BANNER);
redBanner.set(DataComponents.BASE_COLOR, new DyableColor(DyeColor.RED));
```

**与 BANNER_PATTERNS 配合**（见下一节）来创建复杂图案。

### 9.4 持久化格式（NBT）

`BASE_COLOR` 组件使用 `DyableColor.CODEC` 序列化，内部**直接存储 DyeColor 名称字符串**（即染料颜色枚举名）。

```nbt
{
  "components": {
    "minecraft:base_color": "red"
  }
}
```

| 字段 | 类型 | 默认值 | 说明 |
|-----|------|--------|------|
| `minecraft:base_color` | `String` | **必需** | DyeColor 枚举名称（小写） |

**16 种原版染料颜色**：
| 颜色 | 值 | RGB |
|-----|-----|-----|
| 白色 | `white` | 16383902 |
| 橙色 | `orange` | 16351261 |
| 品红 | `magenta` | 13061821 |
| 天蓝 | `light_blue` | 3847130 |
| 黄色 | `yellow` | 16701501 |
| 黄绿 | `lime` | 8439583 |
| 粉红 | `pink` | 15961002 |
| 灰色 | `gray` | 4673362 |
| 浅灰 | `light_gray` | 10329495 |
| 青色 | `cyan` | 1481884 |
| 紫色 | `purple` | 8073150 |
| 蓝色 | `blue` | 2437522 |
| 棕色 | `brown` | 5320730 |
| 绿色 | `green` | 3887386 |
| 红色 | `red` | 11743532 |
| 黑色 | `black` | 1908001 |

**与旧版 NBT 的对应**：
- 旧版：由物品 ID（如 `minecraft:red_banner`）隐式决定底色
- 新版：通过 `minecraft:base_color` 显式定义，与物品 ID 解耦

**数据驱动配置示例**：
```json
{
  "components": {
    "minecraft:base_color": "red"
  }
}
```

---

## 10. BANNER_PATTERNS — 旗帜图案

### 10.1 组件注册

```java
public static final DataComponentType<ItemBannerPatterns> BANNER_PATTERNS = register(
    "banner_patterns",
    b -> b.persistent(ItemBannerPatterns.CODEC)
          .networkSynchronized(ItemBannerPatterns.STREAM_CODEC)
          .cacheEncoding()
);
```

### 10.2 ItemBannerPatterns 值类型

```java
// 旗帜的叠加图案层（最多 6 层 + 底色）
public record ItemBannerPatterns(List<BannerPatternLayer> layers) {
    
    // 单个图案层
    public record BannerPatternLayer(
        BannerPattern pattern,  // 图案类型：底纹、条纹、圆形、渐变色等
        DyeColor color          // 此层的颜色
    ) {
        // 原版图案类型（约 20 种）：
        // BASE, SQUARE_TOP_RIGHT, SQUARE_BOTTOM_LEFT, SQUARE_TOP_LEFT,
        // STRIPE_BOTTOM, STRIPE_TOP, STRIPE_LEFT, STRIPE_RIGHT,
        // STRIPE_CENTER, STRIPE_MIDDLE, STRIPE_DOWNRIGHT, STRIPE_DOWNLEFT,
        // CROSS, STRAIGHT_CROSS, TRIANGLE_BOTTOM, TRIANGLE_TOP,
        // TRIANGLES_BOTTOM, TRIANGLES_TOP, DIAGONAL_LEFT, DIAGONAL_RIGHT_MIRROR,
        // CIRCLE_MIDDLE, RHOMBUS_MIDDLE, HALF_HORIZONTAL, HALF_VERTICAL,
        // HALF_HORIZONTAL_BOTTOM, HALF_VERTICAL_RIGHT, BORDER, CURLY_BORDER,
        // GRADIENT, GRADIENT_UP, CREEPER, SKULL, FLOWER, MOJANG, GLOBE, PIGLIN
    }
    
    public static final Codec<ItemBannerPatterns> CODEC =
        BannerPatternLayer.CODEC.listOf()
            .xmap(ItemBannerPatterns::new, ItemBannerPatterns::layers);
}
```

### 10.3 代码示例

**创建"骷髅旗"（黑底白骨）**：
```java
ItemStack skeletonBanner = new ItemStack(Items.BLACK_BANNER);
skeletonBanner.set(DataComponents.BASE_COLOR, new DyableColor(DyeColor.BLACK));

// 叠加图案（从底向上）
List<ItemBannerPatterns.BannerPatternLayer> layers = List.of(
    // 底层：白色骷髅图案
    new ItemBannerPatterns.BannerPatternLayer(
        BannerPattern.SKULL, DyeColor.WHITE),
    // 叠加：白色条纹
    new ItemBannerPatterns.BannerPatternLayer(
        BannerPattern.STRIPE_MIDDLE, DyeColor.WHITE),
    // 顶边：白色边框
    new ItemBannerPatterns.BannerPatternLayer(
        BannerPattern.BORDER, DyeColor.WHITE)
);

skeletonBanner.set(DataComponents.BANNER_PATTERNS,
    new ItemBannerPatterns(layers));

skeletonBanner.set(DataComponents.CUSTOM_NAME,
    Component.literal("骷髅旗").withStyle(ChatFormatting.WHITE));
```

**旗帜放置/破坏流程**：
```java
// 放置时
public void setPlacedBy(Level level, BlockPos pos, BlockState state,
                        @Nullable LivingEntity placer, ItemStack stack) {
    if (level.getBlockEntity(pos) instanceof BannerBlockEntity banner) {
        // 从物品组件写入方块实体
        DyableColor baseColor = stack.get(DataComponents.BASE_COLOR);
        if (baseColor != null) banner.setBaseColor(baseColor.color());
        
        ItemBannerPatterns patterns = stack.get(DataComponents.BANNER_PATTERNS);
        if (patterns != null) banner.setPatterns(patterns.layers());
    }
}

// 破坏时（拾取物品）
public ItemStack getCloneItemStack(BlockState state, BlockGetter level, BlockPos pos) {
    ItemStack clone = new ItemStack(switch (state.getBlock()) {
        case BLACK_BANNER -> Items.BLACK_BANNER;
        // ... 其他颜色
        default -> Items.WHITE_BANNER;
    });
    
    if (level.getBlockEntity(pos) instanceof BannerBlockEntity banner) {
        // 从方块实体写入物品组件
        clone.set(DataComponents.BASE_COLOR,
            new DyableColor(banner.getBaseColor()));
        clone.set(DataComponents.BANNER_PATTERNS,
            new ItemBannerPatterns(banner.getPatterns()));
    }
    return clone;
}
```

### 10.4 持久化格式（NBT）

`BANNER_PATTERNS` 组件使用 `ItemBannerPatterns.CODEC` 序列化，存储一个图案层列表。

```nbt
{
  "components": {
    "minecraft:banner_patterns": [
      {"pattern": "minecraft:stripe_center", "color": "yellow"},
      {"pattern": "minecraft:cross", "color": "red"},
      {"pattern": "minecraft:border", "color": "black"}
    ]
  }
}
```

| 字段 | 类型 | 默认值 | 说明 |
|-----|------|--------|------|
| `minecraft:banner_patterns[]` | `List<Compound>` | **必需** | 图案层列表（按顺序叠加） |
| `.pattern` | `String` | — | 图案类型的 ID（如 `minecraft:stripe_center`） |
| `.color` | `String` | — | 此层染料颜色名（如 `red`, `blue`, `yellow`） |

**常见图案类型**：`base`, `stripe_bottom`, `stripe_top`, `stripe_left`, `stripe_right`, `stripe_center`, `stripe_middle`, `cross`, `straight_cross`, `triangle_bottom`, `triangle_top`, `triangles_bottom`, `triangles_top`, `circle_middle`, `rhombus_middle`, `half_horizontal`, `half_vertical`, `border`, `curly_border`, `gradient`, `gradient_up`, `creeper`, `skull`, `flower`, `mojang`, `piglin`, `globe`, `flow`, `guster`, `small_globe`

**与旧版 NBT 的对应**：
- 旧版：`{BlockEntityTag: {Patterns: [{Pattern: "cs", Color: 11}, ...]}}`（使用缩写代码 + 颜色 ID 数字）
- 新版：使用完整 ID 字符串 + 颜色枚举名，更易读

**数据驱动配置示例**：
```json
{
  "components": {
    "minecraft:base_color": "red",
    "minecraft:banner_patterns": [
      {"pattern": "minecraft:stripe_center", "color": "yellow"},
      {"pattern": "minecraft:border", "color": "black"}
    ]
  }
}
```

---

## 11. BLOCK_ENTITY_DATA — 方块实体数据

### 11.1 组件注册

```java
public static final DataComponentType<TypedEntityData<BlockEntityType<?>>> BLOCK_ENTITY_DATA = register(
    "block_entity_data",
    b -> b.persistent(TypedEntityData.codec(BuiltInRegistries.BLOCK_ENTITY_TYPE.byNameCodec()))
        .networkSynchronized(TypedEntityData.streamCodec(ByteBufCodecs.registry(Registries.BLOCK_ENTITY_TYPE)))
);
```

### 11.2 功能特性

- **值类型为 `TypedEntityData<BlockEntityType<?>>`**：与 `ENTITY_DATA` 组件使用相同的泛型结构，但参数是 `BlockEntityType` 而非 `EntityType`
- **存储"当物品放置为方块时"应写入方块实体的额外 NBT 数据**
- ⚠️ 文档中常误写为 `CustomData` 值类型——原版实际是 `TypedEntityData<BlockEntityType<?>>`，与 `CUSTOM_DATA` 是不同的组件
- 典型用途：
  - **命令方块**：存储命令、模式、条件状态
  - **刷怪笼**：存储实体类型、生成间隔
  - **告示牌**：存储文本内容（虽然 1.21 中改用专门的 `WRITTEN_CONTENT` 组件）
  - **旗帜**：存储图案数据（虽然有专门的 `BANNER_PATTERNS`）
  - **模组方块**：存储自定义方块实体状态

### 11.3 代码示例

**给命令方块物品预设命令**：
```java
ItemStack cmdBlock = new ItemStack(Items.COMMAND_BLOCK);

// 设置方块实体 NBT（放置后会被写入 CommandBlockEntity）
// 使用 TypedEntityData.of(type, tag) —— type 是 BlockEntityType<?>，tag 是额外数据 CompoundTag
CompoundTag beData = new CompoundTag();
beData.putString("Command", "say Hello from placed block!");
beData.putBoolean("TrackOutput", true);
beData.putInt("SuccessCount", 1);
beData.putString("CustomName",
    Component.literal("我的命令方块")
        .withStyle(ChatFormatting.AQUA).getString());

cmdBlock.set(DataComponents.BLOCK_ENTITY_DATA,
    TypedEntityData.of(BlockEntityType.COMMAND_BLOCK, beData));
cmdBlock.set(DataComponents.CUSTOM_NAME,
    Component.literal("预设命令方块").withStyle(ChatFormatting.AQUA));
```

**原版命令方块的放置流程**：
```java
// 在 CommandBlock 放置逻辑中
public void setPlacedBy(Level level, BlockPos pos, BlockState state,
                        @Nullable LivingEntity placer, ItemStack stack) {
    if (level.isClientSide) return;
    
    // 如果物品有 BLOCK_ENTITY_DATA → 写入 CommandBlockEntity
    TypedEntityData<BlockEntityType<?>> data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
    if (data != null && level.getBlockEntity(pos) instanceof CommandBlockEntity cmd) {
        data.loadInto(cmd);  // 将 NBT 数据写入方块实体
    }
}
```

**刷怪笼（Spawner）**：
```java
ItemStack spawner = new ItemStack(Items.SPAWNER);

CompoundTag spawnerData = new CompoundTag();
spawnerData.putString("SpawnData", "{entity:{id:\"minecraft:zombie\"}}");
spawnerData.putShort("MinSpawnDelay", (short)200);
spawnerData.putShort("MaxSpawnDelay", (short)800);
spawnerData.putShort("SpawnCount", (short)4);
spawnerData.putShort("MaxNearbyEntities", (short)6);

spawner.set(DataComponents.BLOCK_ENTITY_DATA,
    TypedEntityData.of(BlockEntityType.SPAWNER, spawnerData));
spawner.set(DataComponents.CUSTOM_NAME,
    Component.literal("僵尸刷怪笼").withStyle(ChatFormatting.DARK_GREEN));
```

### 11.5 持久化格式（NBT）

`BLOCK_ENTITY_DATA` 组件使用 `TypedEntityData.codec(BuiltInRegistries.BLOCK_ENTITY_TYPE.byNameCodec())` 序列化，存储**方块实体类型 + 额外 NBT Compound 数据**，放置后会合并到方块实体中。

```nbt
{
  "components": {
    "minecraft:block_entity_data": {
      "id": "minecraft:mob_spawner",
      "SpawnData": {
        "entity": {
          "id": "minecraft:zombie"
        }
      },
      "MinSpawnDelay": 200,
      "MaxSpawnDelay": 800,
      "SpawnCount": 4,
      "MaxNearbyEntities": 6
    }
  }
}
```

| 字段 | 类型 | 默认值 | 说明 |
|-----|------|--------|------|
| `minecraft:block_entity_data` | `Compound` | `{}` | 任意键值对的 NBT 数据；放置后会合并到方块实体中 |
| `.id` | `String` | — | 方块实体类型 ID（可省略，由方块类型推断） |

**常见方块实体数据字段示例**：

| 方块实体 | 关键字段 |
|---------|---------|
| **刷怪笼 (Spawner)** | `SpawnData`, `MinSpawnDelay`, `MaxSpawnDelay`, `SpawnCount`, `MaxNearbyEntities`, `RequiredPlayerRange` |
| **命令方块** | `Command`, `SuccessCount`, `powered`, `conditionMet`, `auto` |
| **箱子/容器** | `Items:[{Slot:0b, id:"diamond", Count:1b}]` |
| **告示牌** | `Text1`, `Text2`, `Text3`, `Text4`（JSON 字符串） |
| **旗帜** | `Base`, `Patterns`（由 `BASE_COLOR`/`BANNER_PATTERNS` 替代） |

**与旧版 NBT 的对应**：
- 旧版：`{BlockEntityTag: {...}}`（完整 NBT 结构）
- 新版：`{"components": {"minecraft:block_entity_data": {...}}}`
- 语义基本相同，但在 1.21+ 中应优先使用**专用组件**（如 `BANNER_PATTERNS`、`CONTAINER`），仅将 `BLOCK_ENTITY_DATA` 用作无法通过专用组件表达的"兜底"数据

**数据驱动配置示例**：
```json
{
  "components": {
    "minecraft:block_entity_data": {
      "SpawnData": {
        "entity": {
          "id": "minecraft:skeleton"
        }
      },
      "MinSpawnDelay": 100,
      "MaxSpawnDelay": 400
    }
  }
}
```

---

## 12. BLOCK_STATE — 方块状态

### 12.1 组件注册

```java
public static final DataComponentType<BlockStateProperties> BLOCK_STATE = register(
    "block_state",
    b -> b.persistent(BlockStateProperties.CODEC)
          .networkSynchronized(BlockStateProperties.STREAM_CODEC)
);
```

### 12.2 BlockStateProperties 值类型

```java
// 存储方块的状态属性（如方向、开关状态、年龄等）
// 放置后应用到实际的 BlockState
public record BlockStateProperties(Map<String, String> properties) {
    // 例如：
    // { "facing": "north", "powered": "true", "half": "top" }
    
    public static final Codec<BlockStateProperties> CODEC =
        Codec.unboundedMap(Codec.STRING, Codec.STRING)
            .xmap(BlockStateProperties::new, BlockStateProperties::properties);
}
```

### 12.3 代码示例

**创建一个"朝北的楼梯"**：
```java
ItemStack stair = new ItemStack(Items.OAK_STAIRS);
stair.set(DataComponents.BLOCK_STATE,
    new BlockStateProperties(Map.of(
        "facing", "north",
        "half", "bottom",
        "shape", "straight"
    )));
```

**激活的红石火把**：
```java
ItemStack litTorch = new ItemStack(Items.REDSTONE_TORCH);
litTorch.set(DataComponents.BLOCK_STATE,
    new BlockStateProperties(Map.of("lit", "true")));
```

### 12.4 持久化格式（NBT）

`BLOCK_STATE` 组件使用 `BlockStateProperties.CODEC` 序列化，内部是一个**字符串到字符串的映射**（属性名 → 属性值）。

```nbt
{
  "components": {
    "minecraft:block_state": {
      "lit": "true",
      "facing": "north"
    }
  }
}
```

| 字段 | 类型 | 默认值 | 说明 |
|-----|------|--------|------|
| `minecraft:block_state` | `Compound<String, String>` | `{}` | 方块状态属性名值对，具体属性因方块类型而异 |

**常见方块状态属性示例**：

| 属性 | 可能值 | 适用方块 |
|-----|--------|---------|
| `facing` | `north`, `south`, `east`, `west`, `up`, `down` | 红石火把、楼梯、箱子、床 |
| `lit` | `true`, `false` | 熔炉、红石火把、红石灯 |
| `powered` | `true`, `false` | 拉杆、按钮、压力板 |
| `age` | `0`-`7` | 农作物、仙人掌 |
| `level` | `0`-`8` | 水、熔岩、酿造台 |
| `rotation` | `0`-`15` | 告示牌、骷髅头 |

**与旧版 NBT 的对应**：
- 旧版：无显式对应字段，方块状态由方块放置位置的世界状态决定
- 新版：`BLOCK_STATE` 组件可以在物品上预定义"放置时默认采用哪些状态值"，放置后立即应用

**数据驱动配置示例**：
```json
{
  "components": {
    "minecraft:block_state": {
      "facing": "north",
      "lit": "true"
    }
  }
}
```

---

## 13. POT_DECORATIONS — 陶罐装饰

### 13.1 组件注册

```java
public static final DataComponentType<PotDecorations> POT_DECORATIONS = register(
    "pot_decorations",
    b -> b.persistent(PotDecorations.CODEC)
          .networkSynchronized(PotDecorations.STREAM_CODEC)
);
```

### 13.2 PotDecorations 值类型

```java
// 陶罐 4 个面的装饰图案
// 通过在制作陶罐时放入不同的"陶片"（pottery sherds）来确定图案
public record PotDecorations(
    Holder<Pattern> back,     // 背面（远离玩家的面）
    Holder<Pattern> left,     // 左侧面
    Holder<Pattern> right,    // 右侧面
    Holder<Pattern> front     // 正面（朝向玩家）
) {
    // 原版陶片图案（约 20 种）：
    // ANGLER, ARCHER, ARMS_UP, BLADE, BREWER, BURN, DANGER_PRESENT_LEFT,
    // DANGER_PRESENT_RIGHT, EXPLORER, FRIEND, GUSTER, HEART, HEARTBREAK,
    // HOWL, MINER, MOURNER, PLENTY, PRIZE, ROLLER, SHEAF, SHELTER,
    // SKULL, SNORT
    
    public static final Codec<PotDecorations> CODEC = RecordCodecBuilder.create(
        i -> i.group(
            Pattern.CODEC.fieldOf("back").forGetter(PotDecorations::back),
            Pattern.CODEC.fieldOf("left").forGetter(PotDecorations::left),
            Pattern.CODEC.fieldOf("right").forGetter(PotDecorations::right),
            Pattern.CODEC.fieldOf("front").forGetter(PotDecorations::front)
        ).apply(i, PotDecorations::new)
    );
}
```

### 13.3 代码示例

**创建带特定图案的陶罐**：
```java
// "心脏"陶罐（用于爱情主题）
ItemStack heartPot = new ItemStack(Items.DECORATED_POT);
heartPot.set(DataComponents.POT_DECORATIONS, new PotDecorations(
    // back → 背面
    BuiltInRegistries.DECORATED_POT_PATTERNS.getHolder(
        DecoratedPotPatterns.HEART).get(),
    // left → 左面
    BuiltInRegistries.DECORATED_POT_PATTERNS.getHolder(
        DecoratedPotPatterns.HEART).get(),
    // right → 右面
    BuiltInRegistries.DECORATED_POT_PATTERNS.getHolder(
        DecoratedPotPatterns.HEART).get(),
    // front → 正面
    BuiltInRegistries.DECORATED_POT_PATTERNS.getHolder(
        DecoratedPotPatterns.HEART).get()
));
heartPot.set(DataComponents.CUSTOM_NAME,
    Component.literal("爱心陶罐").withStyle(ChatFormatting.RED));
```

### 13.4 持久化格式（NBT）

`POT_DECORATIONS` 组件使用 `PotDecorations.CODEC` 序列化，存储陶罐四个面的装饰图案（字符串 ID 列表）。

```nbt
{
  "components": {
    "minecraft:pot_decorations": [
      "minecraft:heart",
      "minecraft:arms_up",
      "minecraft:flow",
      "minecraft:guster"
    ]
  }
}
```

| 字段 | 类型 | 默认值 | 说明 |
|-----|------|--------|------|
| `minecraft:pot_decorations[0]` | `String` | `minecraft:blank` | 背面图案 ID |
| `minecraft:pot_decorations[1]` | `String` | `minecraft:blank` | 左侧面图案 ID |
| `minecraft:pot_decorations[2]` | `String` | `minecraft:blank` | 右侧面图案 ID |
| `minecraft:pot_decorations[3]` | `String` | `minecraft:blank` | 正面图案 ID |

**原版陶罐图案（部分）**：`blank`, `angler`, `archer`, `arms_up`, `blade`, `brewer`, `burn`, `danger`, `explorer`, `friend`, `guster`, `heart`, `heartbreak`, `howl`, `miner`, `mourner`, `plenty`, `prize`, `scrape`, `sheaf`, `shelter`, `skull`, `snort`, `star`

**与旧版 NBT 的对应**：
- 旧版：无（陶罐系统在 1.20 引入，后改为组件）
- 新版：通过四个字符串 ID 描述四个面的图案，简洁明了

**数据驱动配置示例**：
```json
{
  "components": {
    "minecraft:pot_decorations": [
      "minecraft:heart",
      "minecraft:heart",
      "minecraft:heart",
      "minecraft:heart"
    ]
  }
}
```

---

## 14. NOTE_BLOCK_SOUND — 音符盒音符（头颅）

> 原版注册见 [DataComponents.java:304](minecraft-sources/net/minecraft/core/component/DataComponents.java#L304-L306)：
> `public static final DataComponentType<Identifier> NOTE_BLOCK_SOUND = register("note_block_sound", b -> b.persistent(Identifier.CODEC).networkSynchronized(ByteBufCodecs.IDENTIFIER).cacheEncoding())`。
> ⚠️ **常见错误**：文档中常把名称错写为 `NOTES_SOUND_EVENT`，类型写成 `Holder<SoundEvent>`；实际上名称是 `NOTE_BLOCK_SOUND`，类型是 `Identifier`（直接存一个命名空间 ID）。

### 14.1 组件注册

```java
// 来自 DataComponents.java
public static final DataComponentType<Identifier> NOTE_BLOCK_SOUND = register(
    "note_block_sound",
    b -> b.persistent(Identifier.CODEC)
          .networkSynchronized(ByteBufCodecs.IDENTIFIER)
          .cacheEncoding()
);
```

### 14.2 功能特性

- **生物头颅放置在音符盒上时**：发出组件中指定的声音（替代普通音符声音）
- 值类型是 `Identifier`（字符串命名空间 ID），**不需要** `Holder<SoundEvent>`
- 原版物品 `Items.CREEPER_HEAD`、`ZOMBIE_HEAD`、`SKELETON_SKULL` 等在 `DataComponentMap` 里自带一个默认的 `NOTE_BLOCK_SOUND`

### 14.3 代码示例

**给一个"苦力怕头颅"设置自定义声音**：
```java
ItemStack creeperHead = new ItemStack(Items.CREEPER_HEAD);

// 直接设置 Identifier 字符串（不是 Holder！）
creeperHead.set(DataComponents.NOTE_BLOCK_SOUND,
    Identifier.ofVanilla("entity.creeper.primed"));
```

**为自定义头颅设置独特的声音**：
```java
ItemStack customHead = new ItemStack(Items.PLAYER_HEAD);
customHead.set(DataComponents.NOTE_BLOCK_SOUND,
    Identifier.of("my_pack", "entity.custom_robot.startup"));
// 数据包中还需提供 assets/my_pack/sounds.json 与 sounds/entity/custom_robot/startup.ogg
```

### 14.4 持久化格式（NBT / JSON）

`NOTE_BLOCK_SOUND` 组件使用 `Identifier.CODEC` 序列化，直接存储一个字符串 ID。

```nbt
{
  "components": {
    "minecraft:note_block_sound": "minecraft:entity.creeper.primed"
  }
}
```

| 字段 | 类型 | 说明 |
|-----|------|------|
| （根值） | `String`（Identifier） | 声音事件的完整 ID（如 `minecraft:entity.zombie.ambient`） |

**原版生物头颅默认声音**：
| 头颅 | 声音 ID |
|-----|---------|
| 苦力怕 | `entity.creeper.primed` |
| 僵尸 | `entity.zombie.ambient` |
| 骷髅 | `entity.skeleton.ambient` |
| 凋灵骷髅 | `entity.wither_skeleton.ambient` |
| 末影人 | `entity.enderman.ambient` |
| 猪灵 | `entity.piglin.ambient` |
| 蜜蜂 | `entity.bee.ambient` |

**与旧版 NBT 的对应**：
- 旧版：硬编码在 `NoteBlock` 的 `getPickUpSound()` 里（根据放在上面的方块判断）
- 新版：通过组件 `note_block_sound` 动态指定，模组作者可随意为新物品绑定任何声音

**数据驱动配置示例**：
```json
{
  "components": {
    "minecraft:note_block_sound": "minecraft:block.note_block.harp"
  }
}
```

---

## 15. RECIPES — 知识之书已解锁配方

> 原版注册见 [DataComponents.java:307](minecraft-sources/net/minecraft/core/component/DataComponents.java#L307-L309)：
> `public static final DataComponentType<List<RecipeHolder>> RECIPES = register("recipes", b -> b.persistent(Codec.list(RecipeHolder.CODEC)).cacheEncoding())`。
> ⚠️ **常见错误**：文档中常把值类型写成 `List<ResourceKey<Recipe<?>>>`，并误加 `networkSynchronized`；原版值类型是 `List<RecipeHolder>`，只有 `persistent` 和 `cacheEncoding`。

### 15.1 组件注册

```java
// 来自 DataComponents.java
public static final DataComponentType<List<RecipeHolder>> RECIPES = register(
    "recipes",
    b -> b.persistent(Codec.list(RecipeHolder.CODEC))
          .cacheEncoding()
);
```

### 15.2 功能特性

- **知识之书（Knowledge Book）** 上的组件
- 右键使用时会解锁书中列出的所有配方
- 使用后物品消失

### 15.3 代码示例

**创建一本"武器配方书"**：
```java
ItemStack weaponBook = new ItemStack(Items.KNOWLEDGE_BOOK);

weaponBook.set(DataComponents.RECIPES, List.of(
    // 各种武器配方
    new ResourceKey<>(Registries.RECIPE, Identifier.of("minecraft:diamond_sword")),
    new ResourceKey<>(Registries.RECIPE, Identifier.of("minecraft:diamond_pickaxe")),
    new ResourceKey<>(Registries.RECIPE, Identifier.of("minecraft:diamond_axe")),
    new ResourceKey<>(Registries.RECIPE, Identifier.of("minecraft:bow")),
    new ResourceKey<>(Registries.RECIPE, Identifier.of("minecraft:crossbow"))
));

weaponBook.set(DataComponents.CUSTOM_NAME,
    Component.literal("武器大师之书").withStyle(ChatFormatting.DARK_AQUA));
weaponBook.set(DataComponents.LORE, new ItemLore(List.of(
        Component.literal("右键以解锁武器配方").withStyle(ChatFormatting.GRAY)
    )
));
```

### 15.4 持久化格式（NBT）

`RECIPES` 组件使用 `Recipe.RECIPE_LIST_CODEC` 序列化，存储一个**配方 ID 字符串列表**。

```nbt
{
  "components": {
    "minecraft:recipes": [
      "minecraft:diamond_sword",
      "minecraft:diamond_pickaxe",
      "minecraft:diamond_axe",
      "minecraft:bow",
      "minecraft:crossbow"
    ]
  }
}
```

| 字段 | 类型 | 默认值 | 说明 |
|-----|------|--------|------|
| `minecraft:recipes[]` | `List<String>` | `[]` | 配方 ID 列表；右键后这些配方会被添加到玩家的配方手册中 |

**与旧版 NBT 的对应**：
- 旧版：`{Recipes: ["minecraft:diamond_sword", ...]}`（类似格式，但在旧版系统中属于物品标签）
- 新版：语义相同，位置移至 `components.minecraft:recipes`

**数据驱动配置示例**：
```json
{
  "components": {
    "minecraft:recipes": [
      "minecraft:diamond_sword",
      "minecraft:diamond_pickaxe",
      "minecraft:shield"
    ]
  }
}
```

---

## 16. LODESTONE_TRACKER — 磁石指南针

### 16.1 组件注册

```java
public static final DataComponentType<LodestoneTracker> LODESTONE_TRACKER = register(
    "lodestone_tracker",
    b -> b.persistent(LodestoneTracker.CODEC)
          .networkSynchronized(LodestoneTracker.STREAM_CODEC)
);
```

### 16.2 LodestoneTracker 值类型

```java
// 指向特定坐标的指南针（磁石指南针）
public record LodestoneTracker(
    Optional<GlobalPos> target,  // 目标坐标（维度 + 方块坐标）
    boolean tracked              // 是否显示为已追踪
) {
    // GlobalPos = DimensionType Key + BlockPos
    // 例如：minecraft:overworld, (100, 64, -200)
    
    public static final Codec<LodestoneTracker> CODEC = RecordCodecBuilder.create(
        i -> i.group(
            GlobalPos.CODEC.optionalFieldOf("target").forGetter(LodestoneTracker::target),
            Codec.BOOL.fieldOf("tracked").forGetter(LodestoneTracker::tracked)
        ).apply(i, LodestoneTracker::new)
    );
}
```

### 16.3 代码示例

**创建指向主世界出生点的指南针**：
```java
ItemStack lodestoneCompass = new ItemStack(Items.COMPASS);

lodestoneCompass.set(DataComponents.LODESTONE_TRACKER,
    new LodestoneTracker(
        Optional.of(GlobalPos.of(
            Level.OVERWORLD,  // 维度
            new BlockPos(100, 64, 200)  // 目标坐标
        )),
        true  // 已追踪（显示为激活状态）
    )
);

lodestoneCompass.set(DataComponents.CUSTOM_NAME,
    Component.literal("回家指南针").withStyle(ChatFormatting.GOLD));
```

**原版磁石交互流程**：
```java
// 玩家用指南针右键磁石后：
public InteractionResult use(BlockState state, Level level, BlockPos pos,
                             Player player, InteractionHand hand, BlockHitResult hit) {
    ItemStack compass = player.getItemInHand(hand);
    if (compass.is(Items.COMPASS)) {
        // 设置指南针目标
        compass.set(DataComponents.LODESTONE_TRACKER,
            new LodestoneTracker(
                Optional.of(GlobalPos.of(level.dimension(), pos)),
                true  // 激活追踪
            )
        );
        // 消耗磁石（可选）
        level.removeBlock(pos, false);
        return InteractionResult.SUCCESS;
    }
    return InteractionResult.PASS;
}
```

### 16.4 持久化格式（NBT）

`LODESTONE_TRACKER` 组件使用 `LodestoneTracker.CODEC` 序列化，包含一个可选的 `GlobalPos` 和布尔值。

```nbt
{
  "components": {
    "minecraft:lodestone_tracker": {
      "target": {
        "dimension": "minecraft:overworld",
        "pos": [100, 64, 200]
      },
      "tracked": true
    }
  }
}
```

| 字段 | 类型 | 默认值 | 说明 |
|-----|------|--------|------|
| `target` | `Compound` | **可选** | 目标磁石位置，缺失表示普通指南针 |
| `target.dimension` | `String` | — | 维度 ID（如 `minecraft:overworld`, `minecraft:the_nether`, `minecraft:the_end`） |
| `target.pos` | `List<Int>[3]` | — | `[x, y, z]` 方块坐标 |
| `tracked` | `Boolean` | `false` | 是否已激活追踪（显示为激活状态） |

**与旧版 NBT 的对应**：
- 旧版：`{LodestoneTracked: 1b, LodestoneDimension: "minecraft:overworld", LodestonePos: {X: 100, Y: 64, Z: 200}}`
- 新版：统一放在 `components.minecraft:lodestone_tracker` 下，结构更清晰

**数据驱动配置示例**：
```json
{
  "components": {
    "minecraft:lodestone_tracker": {
      "target": {
        "dimension": "minecraft:overworld",
        "pos": [0, 64, 0]
      },
      "tracked": true
    }
  }
}
```

---

## 17. DEBUG_STICK_STATE — 调试棒状态

> 原版实现见 [DebugStickState.java](minecraft-sources/net/minecraft/world/item/component/DebugStickState.java)。
> 组件注册见 [DataComponents.java:310](minecraft-sources/net/minecraft/core/component/DataComponents.java#L310-L312)：
> `public static final DataComponentType<DebugStickState> DEBUG_STICK_STATE = register("debug_stick_state", b -> b.persistent(DebugStickState.CODEC).networkSynchronized(DebugStickState.STREAM_CODEC).cacheEncoding())`。

### 17.1 组件注册

```java
// 来自 DataComponents.java
public static final DataComponentType<DebugStickState> DEBUG_STICK_STATE = register(
    "debug_stick_state",
    b -> b.persistent(DebugStickState.CODEC)
          .networkSynchronized(DebugStickState.STREAM_CODEC)
          .cacheEncoding()
);
```

### 17.2 DebugStickState 值类型

```java
// 调试棒（Debug Stick）当前选中的状态属性
// 调试棒用于在创造模式下切换方块状态（如台阶的 half、门的 facing 等）
public record DebugStickState(Map<ResourceKey<Block>, Property<?>> properties) {
    // 存储每种方块当前"选中"的属性名称
    // 例如：对 OAK_STAIRS，当前选中 "facing" 属性 → 下一次右键会改变 facing
    
    public static final Codec<DebugStickState> CODEC = ...;
}
```

### 17.3 代码示例

**使用调试棒**（原版逻辑）：
```java
public InteractionResult useOn(UseOnContext context) {
    Player player = context.getPlayer();
    if (player == null || !player.getAbilities().mayBuild) return InteractionResult.FAIL;
    
    Level level = context.getLevel();
    BlockPos pos = context.getClickedPos();
    BlockState state = level.getBlockState(pos);
    
    // 读取/更新调试棒状态
    ItemStack stack = context.getItemInHand();
    DebugStickState stickState = stack.getOrDefault(DataComponents.DEBUG_STICK_STATE,
        new DebugStickState(Map.of()));
    
    // 获取此方块当前选中的属性（或取第一个属性）
    Property<?> selectedProperty = stickState.properties().getOrDefault(
        state.getBlock().builtInRegistryHolder().key(),
        state.getProperties().iterator().next()
    );
    
    // 左键 + 交互 → 切换选中的属性
    // 右键 → 在选中属性上切换值
    
    return InteractionResult.SUCCESS;
}
```

### 17.4 持久化格式（NBT）

`DEBUG_STICK_STATE` 组件使用 `DebugStickState.CODEC` 序列化，存储方块 ID 到属性名的映射。

```nbt
{
  "components": {
    "minecraft:debug_stick_state": {
      "minecraft:oak_stairs": "facing",
      "minecraft:oak_door": "half",
      "minecraft:lever": "powered"
    }
  }
}
```

| 字段 | 类型 | 默认值 | 说明 |
|-----|------|--------|------|
| `minecraft:debug_stick_state` | `Compound<String, String>` | `{}` | 方块 ID 到属性名映射；键 = 当前选中的属性名

**键**：方块的注册表 ID（如 `minecraft:oak_stairs`）
**值**：当前选中的状态属性名（如 `facing`, `half`, `powered`）

**与旧版 NBT 的对应**：
- 旧版：无正式对应（调试棒在 1.13 引入，1.21 前使用自定义 NBT Tag 存储
- 新版：通过组件系统更规范地存储

**数据驱动配置示例**：
```json
{
  "components": {
    "minecraft:debug_stick_state": {
      "minecraft:oak_stairs": "facing",
      "minecraft:oak_door": "half"
    }
  }
}
```

---

## 18. 装饰与方块物品综合示例

### 18.1 "豪华套装" — 带完整自定义的装饰方块

```java
// === 1. 带物品的潜影盒 + 锁 ===
ItemStack createLockedMagicBox() {
    ItemStack box = new ItemStack(Items.PURPLE_SHULKER_BOX);
    
    // 放入物品（CONTAINER）
    List<ItemStack> contents = new ArrayList<>();
    contents.add(new ItemStack(Items.DIAMOND, 16));
    contents.add(new ItemStack(Items.EMERALD, 16));
    contents.add(ItemStack.EMPTY);
    contents.add(new ItemStack(Items.NETHER_STAR));
    
    // 带附魔的物品
    ItemStack enchantedSword = new ItemStack(Items.NETHERITE_SWORD);
    ItemEnchantments.Mutable swordEnchants = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
    swordEnchants.set(Enchantments.SHARPNESS, 5);
    swordEnchants.set(Enchantments.LOOTING, 3);
    enchantedSword.set(DataComponents.ENCHANTMENTS, swordEnchants.toImmutable());
    contents.add(enchantedSword);
    
    box.set(DataComponents.CONTAINER, new ItemContainerContents(contents));
    
    // 设置锁（需要特定钥匙）
    box.set(DataComponents.LOCK, new LockCode("魔法钥匙"));
    
    // 名称
    box.set(DataComponents.CUSTOM_NAME,
        Component.literal("★ 神秘宝箱 ★")
            .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD)
            .withStyle(s -> s.withItalic(false)));
    
    // 描述
    box.set(DataComponents.LORE, new ItemLore(List.of(
        Component.literal("需要『魔法钥匙』才能打开")
            .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC)
    )));
    
    return box;
}
```

### 18.2 "已布置好的房间" — 多个装饰方块物品

```java
// === 2. 带文字的告示牌 ===
ItemStack createSign() {
    ItemStack sign = new ItemStack(Items.SPRUCE_SIGN);
    
    // 告示牌文本（1.21 使用专门的文本组件）
    // 简化示例：使用 CUSTOM_DATA 存储额外数据
    CompoundTag signData = new CompoundTag();
    signData.putString("Text1", Component.literal("欢迎来到")
        .withStyle(ChatFormatting.GREEN).getString());
    signData.putString("Text2", Component.literal("地下城")
        .withStyle(ChatFormatting.DARK_RED).getString());
    sign.set(DataComponents.BLOCK_ENTITY_DATA, CustomData.of(signData));
    
    sign.set(DataComponents.CUSTOM_NAME,
        Component.literal("欢迎路标").withStyle(ChatFormatting.GREEN));
    return sign;
}

// === 3. 预设的命令方块 ===
ItemStack createTeleportBlock() {
    ItemStack cmdBlock = new ItemStack(Items.CHAIN_COMMAND_BLOCK);
    
    CompoundTag beData = new CompoundTag();
    beData.putString("Command", "tp @p 100 64 200");
    beData.putBoolean("TrackOutput", false);
    beData.putBoolean("auto", true);
    
    cmdBlock.set(DataComponents.BLOCK_ENTITY_DATA, CustomData.of(beData));
    cmdBlock.set(DataComponents.CUSTOM_NAME,
        Component.literal("传送块").withStyle(ChatFormatting.LIGHT_PURPLE));
    
    return cmdBlock;
}
```

### 18.3 方块/容器组件的工作流程图

```
物品（带组件）
   │
   │  放置方块
   ▼
┌─────────────────────────────────────────┐
│ BlockItem.place()                       │
│                                          │
│ 1. 放置方块到世界                        │
│ 2. 检查物品组件并写入方块实体：           │
│    ├── BLOCK_ENTITY_DATA → load(tag)    │
│    ├── CONTAINER → 填充物品槽位          │
│    ├── LOCK → 设置容器锁                 │
│    ├── BLOCK_STATE → 设置方块状态        │
│    ├── BASE_COLOR + BANNER_PATTERNS      │
│    │   → 设置旗帜图案                    │
│    ├── TRIM → 设置盔甲纹饰（盔甲架）      │
│    └── POT_DECORATIONS → 设置陶罐图案     │
└─────────────────────────────────────────┘
   │
   │  破坏方块（精准采集/特定方块）
   ▼
┌─────────────────────────────────────────┐
│ Block.getCloneItemStack()               │
│                                          │
│ 1. 从方块实体读取数据                    │
│ 2. 写入物品组件（与上面相反的过程）       │
│    ├── BE NBT → BLOCK_ENTITY_DATA        │
│    ├── 容器物品 → CONTAINER              │
│    └── 图案/颜色 → BANNER_PATTERNS 等    │
└─────────────────────────────────────────┘
   │
   ▼
新物品（携带原始方块的完整状态）
```

> **核心要点**：方块物品的组件系统使得"方块 ↔ 物品"的转换完全基于组件数据，不再依赖硬编码的 NBT 标签。这意味着**模组开发者可以为任何方块添加自定义组件**，实现"物品携带方块状态 → 放置 → 再次拾取 → 状态保留"的无缝体验。

---

## 19. 各类组件默认值与原版物品对照表

| 物品 | 默认设置的组件 |
|-----|---------------|
| `CHEST`/`SHULKER_BOX` | `CONTAINER`（放置后才会有） |
| `LEATHER_CHESTPLATE` 等皮革盔甲 | `DYED_COLOR` = `0xA06540`（默认棕色）|
| `WHITE_BANNER` 等旗帜 | `BASE_COLOR` = `WHITE` |
| `COMMAND_BLOCK` | -（需要 `BLOCK_ENTITY_DATA` 才会有命令）|
| `COMPASS` | -（普通指南针不指向特定坐标）|
| `RECOVERY_COMPASS` | `LODESTONE_TRACKER`（指向死亡点）|
| `KNOWLEDGE_BOOK` | `RECIPES`（需要具体配方才会显示）|
| `DEBUG_STICK` | `DEBUG_STICK_STATE`（动态维护）|
| `WRITTEN_BOOK` | `WRITTEN_BOOK_CONTENT` |
| `SPAWN_EGG` | `ENTITY_DATA`（仅在被命名时）|

> **设计建议**：在设计自定义方块物品时，遵循原版的做法——**不要在物品上硬编码默认的方块实体数据**。让玩家通过放置/修改/再拾取的流程来生成带数据的物品。仅在需要"预设内容"（如数据包中的战利品箱、模组中的功能方块）时才在物品上直接设置组件。
