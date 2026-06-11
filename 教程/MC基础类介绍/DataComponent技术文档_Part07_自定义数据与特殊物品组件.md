# DataComponent 数据组件系统 — Part 07：自定义数据、实体数据与特殊物品组件

> **适用版本**: NeoForge 26.1.x / Minecraft 1.21.x  
> **参考源码位置**: [CustomData.java](minecraft-sources/net/minecraft/world/item/component/CustomData.java)、[TypedEntityData.java](minecraft-sources/net/minecraft/world/item/component/TypedEntityData.java)、[PotionContents.java](minecraft-sources/net/minecraft/world/item/alchemy/PotionContents.java)、[JukeboxPlayable.java](minecraft-sources/net/minecraft/world/item/JukeboxPlayable.java)、[Fireworks.java](minecraft-sources/net/minecraft/world/item/component/Fireworks.java)、[MapId.java](minecraft-sources/net/minecraft/world/level/saveddata/maps/MapId.java)、[ChargedProjectiles.java](minecraft-sources/net/minecraft/world/item/component/ChargedProjectiles.java)

---

## 目录

1. [概述](#1-概述)
2. [CUSTOM_DATA — 自定义 NBT 数据](#2-custom_data--自定义-nbt-数据)
3. [ENTITY_DATA — 实体数据（刷怪蛋）](#3-entity_data--实体数据刷怪蛋)
4. [BUCKET_ENTITY_DATA — 桶装生物数据](#4-bucket_entity_data--桶装生物数据)
5. [POTION_CONTENTS — 药水内容](#5-potion_contents--药水内容)
6. [SUSPICIOUS_STEW_EFFECTS — 疑云炖菜效果](#6-suspicious_stew_effects--疑云炖菜效果)
7. [JUKEBOX_PLAYABLE — 唱片（唱片机可播放）](#7-jukebox_playable--唱片唱片机可播放)
8. [INSTRUMENT — 乐器（山羊角等）](#8-instrument--乐器山羊角等)
9. [CHARGED_PROJECTILES — 弩装填的弹药](#9-charged_projectiles--弩装填的弹药)
10. [FIREWORKS — 烟花火箭](#10-fireworks--烟花火箭)
11. [MAP_ID & MAP_COLOR & MAP_DECORATIONS — 地图组件](#11-map_id--map_color--map_decorations--地图组件)
12. [WRITABLE_BOOK_CONTENT & WRITTEN_BOOK_CONTENT — 书本内容](#12-writable_book_content--written_book_content--书本内容)
13. [综合示例：自定义魔法物品](#13-综合示例自定义魔法物品)

---

## 1. 概述

本章节介绍 **"带状态的特殊物品"** 的组件。这些物品不是"工具/武器/食物"这样的简单分类，而是携带了 **动态内容数据**：

- **刷怪蛋**：携带要生成的实体类型和属性
- **药水**：携带具体的药水配方（颜色、效果、持续时间）
- **地图**：携带地图 ID、颜色、标记等动态数据
- **书籍**：携带已写入的文本内容
- **唱片**：携带要播放的音乐事件
- **烟花**：携带烟花配方（颜色、形状、时长）

这些组件的共同特点是**值类型比较复杂**（通常包含 CompoundTag、枚举、列表等），且物品的行为完全由这些内容决定。

| 组件 | 值类型 | 典型物品 | 功能 |
|-----|--------|---------|------|
| `CUSTOM_DATA` | `CustomData` (CompoundTag) | 任意物品 | 模组/数据包自定义任意数据 |
| `ENTITY_DATA` | `TypedEntityData<EntityType<?>>` | 刷怪蛋 | 实体类型 + 额外 NBT |
| `BUCKET_ENTITY_DATA` | `TypedEntityData<EntityType<?>>` | 桶装鱼/蝌蚪/蝾螈 | 实体类型 + 额外 NBT |
| `POTION_CONTENTS` | `PotionContents` | 药水/喷溅药水/滞留药水 | 药水颜色、效果 |
| `SUSPICIOUS_STEW_EFFECTS` | `List<MobEffectInstance>` | 疑云炖菜 | 随机效果列表 |
| `JUKEBOX_PLAYABLE` | `JukeboxPlayable` | 唱片 | 唱片机播放的音乐 |
| `INSTRUMENT` | `Holder<Instrument>` | 山羊角 | 可吹奏的乐器 |
| `CHARGED_PROJECTILES` | `ChargedProjectiles` | 装填中的弩 | 已装填的弹药列表 |
| `FIREWORKS` | `Fireworks` | 烟花火箭 | 烟花配方（颜色、形状、时长）|
| `MAP_ID` | `Integer` | 地图 | 地图的全局 ID |
| `MAP_COLOR` | `Integer` | 地图 | 地图颜色（装饰） |
| `MAP_DECORATIONS` | `MapDecorations` | 地图 | 地图上的标记 |
| `WRITABLE_BOOK_CONTENT` | `List<Component>` | 书与笔 | 正在编辑的书页 |
| `WRITTEN_BOOK_CONTENT` | `WrittenBookContent` | 成书 | 完成的书（标题、作者、页面） |

---

## 2. CUSTOM_DATA — 自定义 NBT 数据

### 2.1 组件注册

```java
public static final DataComponentType<CustomData> CUSTOM_DATA = register(
    "custom_data",
    b -> b.persistent(CustomData.CODEC)
);
```

### 2.2 CustomData 值类型

```java
// 最灵活的组件 — 允许存储任意 NBT CompoundTag
// 相当于旧版物品 NBT 中的 "tag" 字段
public final class CustomData {
    public static final CustomData EMPTY = new CustomData(new CompoundTag());
    
    private final CompoundTag tag;
    
    private CustomData(CompoundTag tag) { this.tag = tag; }
    
    // 创建副本（保证不可变语义）
    public static CustomData of(CompoundTag tag) {
        return new CustomData(tag.copy());
    }
    
    // 检查是否匹配 NBT（命令/筛选用途）
    public boolean matchedBy(CompoundTag expectedTag) {
        return NbtUtils.compareNbt(expectedTag, this.tag, true);
    }
    
    // 更新/修改（返回新的 CustomData，原数据不变）
    public CustomData update(Consumer<CompoundTag> modifier) {
        CompoundTag newTag = this.tag.copy();
        modifier.accept(newTag);
        return new CustomData(newTag);
    }
    
    public boolean isEmpty() { return this.tag.isEmpty(); }
    public CompoundTag copyTag() { return this.tag.copy(); }
    public boolean contains(String key) { return this.tag.contains(key); }
    
    // Codec：与 CompoundTag 完全对应
    public static final Codec<CompoundTag> COMPOUND_TAG_CODEC =
        Codec.withAlternative(CompoundTag.CODEC, TagParser.FLATTENED_CODEC);
    public static final Codec<CustomData> CODEC =
        COMPOUND_TAG_CODEC.xmap(CustomData::new, data -> data.tag);
}
```

### 2.3 功能特性

1. **"通用存储"**：存储任何无法被其他特定组件覆盖的数据
2. **模组友好**：模组开发者不需要注册新的 DataComponentType 就可以存储数据
3. **命令兼容**：`/give @p minecraft:diamond_sword[custom_data={mymod:{power:100}}]` 语法支持
4. **不可变**：`update()` 返回新实例，不修改原数据（与所有其他 DataComponent 一致）

### 2.4 代码示例

**给物品添加自定义数据**：
```java
ItemStack magicWand = new ItemStack(Items.STICK);

// 方法 A：直接构建
CompoundTag customTag = new CompoundTag();
customTag.putString("spell", "fireball");
customTag.putInt("mana_cost", 20);
customTag.putFloat("damage", 8.5F);
magicWand.set(DataComponents.CUSTOM_DATA, CustomData.of(customTag));

// 方法 B：使用 update（在已有基础上追加）
magicWand.update(DataComponents.CUSTOM_DATA, CustomData.EMPTY, existing ->
    existing.update(tag -> {
        tag.putString("owner", player.getName().getString());
        tag.putLong("created_at", level.getGameTime());
    })
);
```

**读取自定义数据**：
```java
CustomData data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
CompoundTag tag = data.copyTag();

if (tag.contains("spell", Tag.TAG_STRING)) {
    String spell = tag.getString("spell");
    int manaCost = tag.getInt("mana_cost");
    float damage = tag.getFloat("damage");
    // 执行法术逻辑...
}
```

**命令中使用**：
```
# 给一个带自定义数据的魔法石
/give @p minecraft:nether_star[
    custom_data={
        spell_type:"meteor",
        level:3,
        owner:"Notch"
    },
    custom_name='{"text":"陨石之核","color":"dark_red","italic":false}'
] 1
```

### 2.5 注意事项

- **`CUSTOM_DATA` 只持久化到磁盘，不同步到客户端**（原版注册中**没有** `networkSynchronized()`）
- 如果需要在客户端也能读取数据，请使用 `CUSTOM_MODEL_DATA` 或注册自己的组件类型
- 滥用 `CUSTOM_DATA` 会导致 NBT 膨胀。对于固定结构的数据，**推荐注册专用的 DataComponentType**

### 2.6 持久化格式（NBT）

**Codec**：`CustomData.CODEC`（`CompoundTag` → `CustomData`）

```nbt
{
  spell_type: "meteor",
  level: 3,
  mana_cost: 25,
  owner: "Notch",
  cool_time: { inner: { tick: 120, active: true } },
  bonus_values: [1.5f, 2.0f, 3.5f]
}
```

| 字段 | 类型 | 默认值 | 说明 |
|-----|------|--------|------|
| （根 Tag） | `CompoundTag` | 空 Tag | 任意结构的 NBT 数据，模组/数据包可自行定义字段名与类型 |

**与旧版 NBT 的对应**：旧版通过 `ItemStack.getTag()`（即 `tag` 字段）存储任意 NBT，所有"附魔书以外的额外数据"都塞在同一个 Compound 里，极易发生字段冲突。新版使用独立的 `CustomData` 组件作为"通用存储区"，并与其他专用组件（如 `POTION_CONTENTS`）解耦。

**数据驱动配置示例**：

```json
{
  "components": {
    "minecraft:custom_data": {
      "spell_type": "meteor",
      "level": 3,
      "owner": "Notch",
      "flags": {
        "is_boss_weapon": true,
        "is_tradable": false
      }
    }
  }
}
```

---

## 3. ENTITY_DATA — 实体数据（刷怪蛋）

> 原版实现：[TypedEntityData.java](minecraft-sources/net/minecraft/world/item/component/TypedEntityData.java)。
> 组件注册见 [DataComponents.java:260](minecraft-sources/net/minecraft/core/component/DataComponents.java#L260-L262)：
> `public static final DataComponentType<TypedEntityData<EntityType<?>>> ENTITY_DATA = register("entity_data", ...)`。
> ⚠️ 文档中常见错误写法 `ItemEntityData`（并不存在此类）。

### 3.1 组件注册

```java
// 来自 DataComponents.java
public static final DataComponentType<TypedEntityData<EntityType<?>>> ENTITY_DATA = register(
    "entity_data",
    b -> b.persistent(TypedEntityData.codec(EntityType.CODEC))
          .networkSynchronized(TypedEntityData.streamCodec(EntityType.STREAM_CODEC))
);
```

### 3.2 TypedEntityData 值类型

```java
// 来自 TypedEntityData.java
// 存储"该物品会生成什么实体（EntityType）+ 该实体有哪些额外 NBT 数据"
// 主要用于：刷怪蛋、刷怪笼激活物品、自定义召唤物
public final class TypedEntityData<IdType> implements TooltipProvider {
    private final IdType type;            // 具体的 EntityType（或 BlockEntityType）
    private final CompoundTag tag;        // 除 id 以外的 NBT；注意：该 tag 不包含 id 字段

    public static <T> TypedEntityData<T> of(T type, CompoundTag data) {
        return new TypedEntityData<>(type, data);
    }

    public IdType type() { return this.type; }

    @Deprecated
    public CompoundTag getUnsafe() { return this.tag; }   // 可读写

    public boolean contains(String name) { return this.tag.contains(name); }

    // —— 将保存的数据加载到一个真实的实体对象上 ——
    // 内部会：saveWithoutId 拿基准 NBT → merge(this.tag) → entity.load → 恢复原本 UUID
    public void loadInto(Entity entity) { ... }
}
```

持久化/网络序列化：
- `TypedEntityData.codec(EntityType.CODEC)` 把 `{id:"minecraft:zombie", ...其他字段}` 整体读写为一个 compound。
- 在保存到 NBT 之前，会在 compound 中额外写入 `id` 字段；加载时会把 `id` 剥离出来作为 `type`，其余 NBT 保留在 `tag` 中。因此不要在自己的 NBT 里手动写入 `id`。

### 3.3 典型应用

**僵尸刷怪蛋**（组件格式）：
```json
{
  "components": {
    "minecraft:entity_data": {
      "id": "minecraft:zombie"
    }
  }
}
```

**带自定义属性的村民**：
```json
{
  "components": {
    "minecraft:entity_data": {
      "id": "minecraft:villager",
      "VillagerData": {
        "type": "minecraft:plains",
        "profession": "minecraft:librarian",
        "level": 5
      },
      "CustomName": "{\"text\":\"传奇书商\",\"color\":\"blue\"}",
      "CustomNameVisible": true
    }
  }
}
```

### 3.4 代码示例

**创建带 NBT 的刷怪蛋**：
```java
ItemStack zombieEgg = new ItemStack(Items.ZOMBIE_SPAWN_EGG);

CompoundTag entityNbt = new CompoundTag();
entityNbt.putString("CustomName",
    Component.literal("狂暴僵尸")
        .withStyle(ChatFormatting.DARK_RED)
        .getString());
entityNbt.putBoolean("CustomNameVisible", true);
entityNbt.putInt("Health", 40);
entityNbt.putBoolean("CanPickUpLoot", true);

zombieEgg.set(
    DataComponents.ENTITY_DATA,
    TypedEntityData.of(EntityType.ZOMBIE, entityNbt)
);
```

**刷怪蛋的使用逻辑（原版 SpawnEggItem）**：
```java
// 读取组件 → 在世界上生成实体 → 把 tag 合并进实体的 NBT
public boolean onItemUseFirst(UseOnContext context) {
    Level level = context.getLevel();
    ItemStack stack = context.getItemInHand();

    TypedEntityData<EntityType<?>> entityData =
        stack.get(DataComponents.ENTITY_DATA);

    if (entityData == null) return false;

    // type() 直接拿到 EntityType，不必再查 Registry
    EntityType<?> type = (EntityType<?>) entityData.type();
    Entity entity = type.create(level);
    if (entity == null) return false;

    // 把 tag 合并到实体上（会保留实体的 UUID）
    entityData.loadInto(entity);

    entity.moveTo(context.getClickedPos().getX() + 0.5,
                   context.getClickedPos().getY() + 1,
                   context.getClickedPos().getZ() + 0.5);
    level.addFreshEntity(entity);
    return true;
}
```

### 3.5 持久化格式（NBT / JSON）

**Codec**：`TypedEntityData.codec(EntityType.CODEC)`

```nbt
{
  id: "minecraft:zombie",                  // 必须；对应 TypedEntityData.type
  CustomName: '{"text":"传奇书商"}',        // 其余字段都进入 TypedEntityData.tag
  CustomNameVisible: true,
  Health: 40,
  CanPickUpLoot: true,
  VillagerData: { type: "minecraft:plains", profession: "minecraft:librarian", level: 5 }
}
```

| 字段 | 类型 | 默认值 | 说明 |
|-----|------|--------|------|
| `id` | `ResourceKey<EntityType>` | 必须 | 要生成的实体类型（会被剥离到 `TypedEntityData.type`） |
| 其它字段 | 任意 NBT | 空 | 实体初始化用的数据（合并进 `TypedEntityData.tag`） |

**与旧版 NBT 的对应**：旧版使用 `EntityTag` compound（`tag.EntityTag`）且内部必须有 `id` 字段来描述类型。新版把"类型 + 其余 NBT"封装为 `TypedEntityData<EntityType<?>>`，`id` 字段仍然出现在根 compound 里（便于命令/数据包读写），但在 Java 对象层面它被剥离成独立的 `type` 成员。

---

## 4. BUCKET_ENTITY_DATA — 桶装生物数据

> 原版注册见 [DataComponents.java:263](minecraft-sources/net/minecraft/core/component/DataComponents.java#L263-L264)：
> `public static final DataComponentType<CustomData> BUCKET_ENTITY_DATA = register("bucket_entity_data", b -> b.persistent(CustomData.CODEC).networkSynchronized(CustomData.STREAM_CODEC))`。
> 值类型为 [CustomData.java](minecraft-sources/net/minecraft/world/item/component/CustomData.java)（只是一个简单的 `CompoundTag` 包装类）。
> ⚠️ **常见错误**：文档中常误写成 `ItemEntityData`（此类不存在）。

### 4.1 组件注册

```java
// 来自 DataComponents.java
public static final DataComponentType<CustomData> BUCKET_ENTITY_DATA = register(
    "bucket_entity_data",
    b -> b.persistent(CustomData.CODEC)
          .networkSynchronized(CustomData.STREAM_CODEC)
);
```

### 4.2 CustomData 值类型

```java
// 来自 CustomData.java
// 只是一个不可变的 CompoundTag 包装：Codec 即 compound tag 的 codec
public final class CustomData {
    private final CompoundTag tag;

    public static CustomData of(CompoundTag tag) { return new CustomData(tag.copy()); }

    public CompoundTag copyTag() { return this.tag.copy(); }

    public CompoundTag getUnsafe() { return this.tag; }   // @Deprecated（直接引用）

    public boolean isEmpty() { return this.tag.isEmpty(); }
}
```

桶物品的实体类型由物品本身决定（例如 `Items.TROPICAL_FISH_BUCKET` 肯定是热带鱼），所以 `BUCKET_ENTITY_DATA` 只负责"这个桶里的实体有哪些特殊 NBT 属性"——**不再需要 `id` 字段**。

### 4.3 典型应用

**桶装热带鱼**（记录花纹/颜色变体）：
```java
// TropicalFishBucketItem.getDefaultInstance() 的概念性等价
ItemStack stack = new ItemStack(Items.TROPICAL_FISH_BUCKET);

CompoundTag fishData = new CompoundTag();
fishData.putInt("Variant", 0b0_0101_0111);   // 组合颜色与花纹
fishData.putString("CustomName",
    Component.literal("漂亮小鱼")
        .withStyle(ChatFormatting.AQUA)
        .getString());

stack.set(DataComponents.BUCKET_ENTITY_DATA, CustomData.of(fishData));
```

**放置桶装生物**（原版 FishBucketItem 的 `emptyContents`）：
```java
public boolean emptyContents(@Nullable Player player, Level level, BlockPos pos,
                              @Nullable BlockHitResult hit, @NotNull ItemStack stack) {
    CustomData bucketData = stack.get(DataComponents.BUCKET_ENTITY_DATA);

    // 1. 在世界上生成对应实体（实体类型由 bucket 物品硬编码决定）
    Entity entity = EntityType.TROPICAL_FISH.create(level);
    if (entity != null && bucketData != null) {
        bucketData.copyTag().getAllKeys().forEach(key ->
            entity.load(bucketData.copyTag())   // 合并 NBT
        );
        entity.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        level.addFreshEntity(entity);
    }

    // 2. 放置水方块（逻辑与原版一致）
    level.setBlock(pos, Blocks.WATER.defaultBlockState(), 3);
    return true;
}
```

### 4.4 持久化格式（NBT / JSON）

**Codec**：`CustomData.CODEC`（即 `CompoundTag.CODEC`）

```nbt
{
  Variant: 12345,                                   // int；热带鱼花纹/颜色
  CustomName: '{"text":"漂亮小鱼","color":"aqua"}'  // 可选
}
```

| 字段 | 类型 | 默认值 | 说明 |
|-----|------|--------|------|
| （无固定字段） | 任意 NBT | 空 | 桶装生物释放时应用给实体的额外数据 |

**与旧版 NBT 的对应**：旧版将桶装生物的 NBT 放在 `tag.BucketedEntityTag` 中。新版直接用 `BUCKET_ENTITY_DATA` 组件保存该 compound；实体类型由物品本身决定，不再依赖 `id` 字段。

---

## 5. POTION_CONTENTS — 药水内容

### 5.1 组件注册

```java
public static final DataComponentType<PotionContents> POTION_CONTENTS = register(
    "potion_contents",
    b -> b.persistent(PotionContents.CODEC)
          .networkSynchronized(PotionContents.STREAM_CODEC)
          .cacheEncoding()
);
```

### 5.2 PotionContents 值类型

```java
// 药水的"内容配方"：颜色 + 基础药水类型 + 自定义效果
public record PotionContents(
    Optional<Holder<Potion>> potion,     // 基础药水类型（如 "minecraft:strength"）
    OptionalInt customColor,              // 自定义颜色（RGB）
    List<MobEffectInstance> customEffects // 额外药水效果
) {
    // === 便捷创建 ===
    public static PotionContents create(Potion potion) {
        return new PotionContents(Optional.of(potion.builtInRegistryHolder()),
            OptionalInt.empty(), List.of());
    }
    public static PotionContents create(MobEffectInstance... effects) {
        return new PotionContents(Optional.empty(), OptionalInt.empty(), List.of(effects));
    }
    
    // === 获取最终显示颜色（考虑 potion + customColor）===
    public int getColor() {
        if (this.customColor.isPresent()) return this.customColor.getAsInt();
        return this.potion.map(Potion::getColor).orElse(-1);
    }
    
    // === 获取所有效果（基础药水效果 + 自定义效果）===
    public List<MobEffectInstance> getAllEffects() {
        List<MobEffectInstance> list = new ArrayList<>();
        this.potion.ifPresent(p -> list.addAll(p.value().getEffects()));
        list.addAll(this.customEffects);
        return list;
    }
    
    // === Codec ===
    public static final Codec<PotionContents> CODEC = RecordCodecBuilder.create(
        i -> i.group(
            Potion.CODEC.optionalFieldOf("potion").forGetter(PotionContents::potion),
            ExtraCodecs.OPTIONAL_INT_CODEC.optionalFieldOf("custom_color", OptionalInt.empty())
                .forGetter(PotionContents::customColor),
            MobEffectInstance.CODEC.listOf().optionalFieldOf("custom_effects", List.of())
                .forGetter(PotionContents::customEffects)
        ).apply(i, PotionContents::new)
    );
}
```

### 5.3 参数详解

| 字段 | 类型 | 说明 | 示例 |
|-----|------|------|------|
| `potion` | `Optional<Holder<Potion>>` | 基础药水类型（注册表引用） | `minecraft:strong_strength` |
| `customColor` | `OptionalInt` | 自定义颜色（RGB，覆盖默认颜色） | `0xFFA500`（橙色） |
| `customEffects` | `List<MobEffectInstance>` | 额外的自定义效果（超出基础药水） | 失明 10 秒 |

### 5.4 原版典型配置

**普通力量药水**：
```json
{
  "components": {
    "minecraft:potion_contents": {
      "potion": "minecraft:strength"
    }
  }
}
// 效果：力量 I (3:00)，颜色 0x932423（红棕色）
```

**强化治疗药水**：
```json
{
  "components": {
    "minecraft:potion_contents": {
      "potion": "minecraft:strong_healing"
    }
  }
}
// 效果：瞬间治疗 II，颜色 0xF82423（鲜红色）
```

**自定义"混沌药水"**：
```json
{
  "components": {
    "minecraft:potion_contents": {
      "custom_color": 16738740,
      "custom_effects": [
        {"id":"minecraft:nausea","duration":600,"amplifier":0},
        {"id":"minecraft:glowing","duration":600,"amplifier":0}
      ]
    }
  }
}
```

### 5.5 代码示例

**创建自定义药水**：
```java
ItemStack chaosPotion = new ItemStack(Items.POTION);

// 方法 A：使用 Builder
PotionContents contents = new PotionContents(
    Optional.of(BuiltInRegistries.POTION.getHolder(new ResourceKey<>(
        Registries.POTION, Identifier.of("minecraft:awkward"))).get()),
    OptionalInt.of(0x8B008B),  // 深紫色
    List.of(
        new MobEffectInstance(MobEffects.CONFUSION, 600, 0),  // 反胃 30 秒
        new MobEffectInstance(MobEffects.GLOWING, 1200, 0),   // 发光 1 分钟
        new MobEffectInstance(MobEffects.LEVITATION, 200, 0)  // 漂浮 10 秒
    )
);
chaosPotion.set(DataComponents.POTION_CONTENTS, contents);
chaosPotion.set(DataComponents.CUSTOM_NAME,
    Component.literal("混沌药水").withStyle(ChatFormatting.DARK_PURPLE));
```

**获取药水效果（饮用时）**：
```java
public void applyEffects(ItemStack stack, LivingEntity entity) {
    PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
    if (contents == null) return;
    
    for (MobEffectInstance effect : contents.getAllEffects()) {
        if (effect.getEffect().value().isInstantenous()) {
            // 瞬间效果（治疗、伤害等）立即执行
            effect.getEffect().value().applyInstantenousEffect(
                null, entity, entity, effect.getAmplifier(), 1.0);
        } else {
            // 持续效果添加到实体
            entity.addEffect(new MobEffectInstance(effect));
        }
    }
}
```

**自定义药水颜色（物品图标颜色）**：
```java
// 在客户端渲染物品时读取：
public int getColor(ItemStack stack, int tintIndex) {
    if (tintIndex == 0) {
        PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
        return contents != null ? contents.getColor() : -1;
    }
    return -1;  // 无色（瓶子本身）
}
```

### 5.6 持久化格式（NBT）

**Codec**：`PotionContents.CODEC`

```nbt
{
  potion: "minecraft:strong_strength",      // 可选；基础药水类型
  custom_color: 16711680,                    // 可选；覆盖默认颜色（RGB int）
  custom_effects: [                          // 可选；额外效果列表
    { id: "minecraft:regeneration", duration: 400, amplifier: 2 },
    { id: "minecraft:glowing", duration: 600, amplifier: 0 }
  ]
}
```

| 字段 | 类型 | 默认值 | 说明 |
|-----|------|--------|------|
| `potion` | `Identifier`（`Holder<Potion>`） | 空 | 基础药水类型（决定默认颜色 + 默认效果） |
| `custom_color` | `int`（RGB） | 空 | 自定义瓶液颜色，覆盖 `potion` 默认颜色 |
| `custom_effects` | `List<MobEffectInstance>` | 空 | 额外叠加的药水效果 |

**与旧版 NBT 的对应**：旧版通过 `Potion` 字符串（如 `"minecraft:strong_strength"`）+ `CustomPotionEffects` List + `CustomPotionColor` int 三个独立标签表示药水内容。新版合并为一个 `PotionContents` record，字段命名更清晰。

**数据驱动配置示例**：

```json
{
  "components": {
    "minecraft:potion_contents": {
      "potion": "minecraft:awkward",
      "custom_color": 16711680,
      "custom_effects": [
        { "id": "minecraft:strength", "duration": 600, "amplifier": 1 },
        { "id": "minecraft:fire_resistance", "duration": 600, "amplifier": 0 }
      ]
    }
  }
}
```

---

## 6. SUSPICIOUS_STEW_EFFECTS — 疑云炖菜效果

### 6.1 组件注册

```java
public static final DataComponentType<SuspiciousStewEffects> SUSPICIOUS_STEW_EFFECTS = register(
    "suspicious_stew_effects",
    b -> b.persistent(SuspiciousStewEffects.CODEC)
          .networkSynchronized(SuspiciousStewEffects.STREAM_CODEC)
          .cacheEncoding()
);
```

### 6.2 值类型

```java
// 疑云炖菜的随机效果列表
// 与 PotionContents.customEffects 类似但独立（因为疑云炖菜是食物，不是药水）
public record SuspiciousStewEffects(List<EffectInstance> effects) {
    
    public record EffectInstance(Holder<MobEffect> effect, int duration) {}
    
    public static final Codec<SuspiciousStewEffects> CODEC = ...;
}
```

### 6.3 原版用法

疑云炖菜的效果**取决于制作时使用的花**：
- 罂粟 → 夜视 (4 秒)
- 矢车菊 → 跳跃提升 (6 秒)
- 绒球葱 → 防火 (4 秒)
- 滨菊 → 生命恢复 (7 秒)
- 铃兰 → 中毒 (12 秒)
- 凋零玫瑰 → 凋零 (8 秒)
- 向日葵 → 生命恢复 (14 秒)
- 兰花 → 饱和 (7 秒)

**制作逻辑**：
```java
public ItemStack assemble(CraftingRecipeInput input) {
    ItemStack stew = new ItemStack(Items.SUSPICIOUS_STEW);
    
    List<SuspiciousStewEffects.EffectInstance> effects = new ArrayList<>();
    
    // 扫描配方中的花，收集效果
    for (int i = 0; i < input.size(); i++) {
        ItemStack item = input.getItem(i);
        if (item.is(Items.SUSPICIOUS_STEW)) continue;
        
        SuspiciousStewEffects flowerEffects =
            item.get(DataComponents.SUSPICIOUS_STEW_EFFECTS);
        if (flowerEffects != null) {
            effects.addAll(flowerEffects.effects());
        }
    }
    
    stew.set(DataComponents.SUSPICIOUS_STEW_EFFECTS,
        new SuspiciousStewEffects(effects));
    stew.set(DataComponents.FOOD, new FoodProperties.Builder()
        .nutrition(6).saturation(7.2F).alwaysEdible().build());
    return stew;
}
```

### 6.4 持久化格式（NBT）

**Codec**：`SuspiciousStewEffects.CODEC`

```nbt
{
  effects: [
    { id: "minecraft:night_vision", duration: 80 },
    { id: "minecraft:jump_boost", duration: 120 }
  ]
}
```

| 字段 | 类型 | 默认值 | 说明 |
|-----|------|--------|------|
| `effects` | `List<SuspiciousStewEffects.EffectInstance>` | 空 | 食用时施加的药水效果；只含 `id` + `duration`，无 `amplifier`（固定为 0） |

**与旧版 NBT 的对应**：旧版疑云炖菜的效果写死在 `SuspiciousStewItem` 的 `finishUsingItem()` 方法中，或通过特殊 `Effects` NBT 列表硬编码。新版使用独立的 `SUSPICIOUS_STEW_EFFECTS` 组件。

**数据驱动配置示例**：

```json
{
  "components": {
    "minecraft:suspicious_stew_effects": {
      "effects": [
        { "id": "minecraft:regeneration", "duration": 140 },
        { "id": "minecraft:fire_resistance", "duration": 80 }
      ]
    }
  }
}
```

---

## 7. JUKEBOX_PLAYABLE — 唱片（唱片机可播放）

### 7.1 组件注册

```java
public static final DataComponentType<JukeboxPlayable> JUKEBOX_PLAYABLE = register(
    "jukebox_playable",
    b -> b.persistent(JukeboxPlayable.CODEC)
          .networkSynchronized(JukeboxPlayable.STREAM_CODEC)
);
```

### 7.2 JukeboxPlayable 值类型

```java
// 标记"可以放入唱片机播放"的物品
public record JukeboxPlayable(Holder<JukeboxSong> song) {
    
    // JukeboxSong 包含：
    // - SoundEvent（音乐事件）
    // - Component 描述（悬浮提示中的歌曲名）
    // - int lengthInSeconds（歌曲时长）
    // - float comparatorOutput（红石比较器输出强度 0-15）
    
    public static final Codec<JukeboxPlayable> CODEC = RecordCodecBuilder.create(
        i -> i.group(
            JukeboxSong.CODEC.fieldOf("song").forGetter(JukeboxPlayable::song)
        ).apply(i, JukeboxPlayable::new)
    );
}
```

### 7.3 原版唱片列表

| 唱片 | 歌曲 | 时长 | 比较器输出 |
|-----|------|------|-----------|
| 音乐唱片 13 | 13 | 2:58 | 1 |
| 音乐唱片 cat | cat | 3:05 | 2 |
| 音乐唱片 blocks | blocks | 5:45 | 3 |
| 音乐唱片 chirp | chirp | 3:07 | 4 |
| 音乐唱片 far | far | 2:54 | 5 |
| 音乐唱片 mall | mall | 3:18 | 6 |
| 音乐唱片 mellohi | mellohi | 1:36 | 7 |
| 音乐唱片 stal | stal | 2:30 | 8 |
| 音乐唱片 strad | strad | 3:08 | 9 |
| 音乐唱片 ward | ward | 4:10 | 10 |
| 音乐唱片 11 | 11 | 1:11 | 11 |
| 音乐唱片 wait | wait | 3:58 | 12 |
| 音乐唱片 otherside | otherside | 3:15 | 13 |
| 音乐唱片 5 | 5 | 2:29 | 14 |
| 音乐唱片 Pigstep | Pigstep | 2:28 | 15 |

### 7.4 代码示例

**创建自定义唱片**：
```java
// 假设已注册自定义 JukeboxSong：
Holder<JukeboxSong> mySong = BuiltInRegistries.JUKEBOX_SONG
    .getOrCreateHolder(new ResourceKey<>(Registries.JUKEBOX_SONG,
        Identifier.of("mymod", "battle_anthem")));

ItemStack customDisc = new ItemStack(Items.MUSIC_DISC_5);
customDisc.set(DataComponents.JUKEBOX_PLAYABLE, new JukeboxPlayable(mySong));
customDisc.set(DataComponents.CUSTOM_NAME,
    Component.literal("战斗之歌").withStyle(ChatFormatting.GOLD));
```

**唱片机逻辑**：
```java
// 在 JukeboxBlockEntity 中：
public void setTheItem(ItemStack stack) {
    this.setSong(stack.get(DataComponents.JUKEBOX_PLAYABLE));
    if (this.song != null) {
        // 开始播放音乐
        this.level.playSound(null, this.getBlockPos(),
            this.song.song().value().sound(),
            SoundSource.RECORDS, 1.0F, 1.0F);
    }
}

public void stopPlaying() {
    this.level.levelEvent(1010, this.getBlockPos(), 0);  // 停止声音事件
}
```

### 7.5 持久化格式（NBT）

**Codec**：`JukeboxPlayable.CODEC`（`JukeboxSong.CODEC.fieldOf("song")`）

```nbt
{
  song: {
    sound_event: "minecraft:music_disc.pigstep",
    description: '{"translate":"music_disc.pigstep"}',
    length_in_seconds: 148,
    comparator_output: 15
  }
}
```

| 字段 | 类型 | 默认值 | 说明 |
|-----|------|--------|------|
| `song.sound_event` | `Identifier`（`Holder<SoundEvent>`） | 必需 | 播放的声音事件 |
| `song.description` | `Component` | 必需 | 歌曲描述（悬浮提示显示） |
| `song.length_in_seconds` | `int` | 必需 | 歌曲时长（秒） |
| `song.comparator_output` | `float`（0-15） | 必需 | 红石比较器输出强度 |

**与旧版 NBT 的对应**：旧版通过硬编码的 `MusicDiscItem` 子类（每个唱片一个类）+ `RecordTag` NBT 存储歌曲引用。新版统一为数据驱动的 `JukeboxPlayable` 组件。

**数据驱动配置示例**：

```json
{
  "components": {
    "minecraft:jukebox_playable": {
      "song": "minecraft:music_disc.pigstep"
    }
  }
}
```

---

## 8. INSTRUMENT — 乐器（山羊角等）

> 原版注册见 [DataComponents.java:271](minecraft-sources/net/minecraft/core/component/DataComponents.java#L271-L273)：
> `public static final DataComponentType<InstrumentComponent> INSTRUMENT = register("instrument", ...)`。
> 值类型为 [InstrumentComponent.java](minecraft-sources/net/minecraft/world/item/component/InstrumentComponent.java)——它只是对 `Holder<Instrument>` 的一层 record 包装，并提供 Tooltip。
> ⚠️ **常见错误**：文档中常把组件值类型直接写成 `Holder<Instrument>`，但原版实际是 `InstrumentComponent`。

### 8.1 组件注册

```java
// 来自 DataComponents.java
public static final DataComponentType<InstrumentComponent> INSTRUMENT = register(
    "instrument",
    b -> b.persistent(InstrumentComponent.CODEC)
          .networkSynchronized(InstrumentComponent.STREAM_CODEC)
          .cacheEncoding()
);
```

### 8.2 InstrumentComponent 值类型

```java
// 来自 InstrumentComponent.java
// 仅保存"此物品使用哪一个 Instrument registry 条目"（registry 条目内部再声明 soundEvent/useDuration/range）
public record InstrumentComponent(Holder<Instrument> instrument) implements TooltipProvider {
    public static final Codec<InstrumentComponent> CODEC =
        Instrument.CODEC.xmap(InstrumentComponent::new, InstrumentComponent::instrument);

    public static final StreamCodec<RegistryFriendlyByteBuf, InstrumentComponent> STREAM_CODEC =
        Instrument.STREAM_CODEC.map(InstrumentComponent::new, InstrumentComponent::instrument);

    // 在物品 tooltip 上显示此 Instrument 的 description Component
    @Override
    public void addToTooltip(Item.TooltipContext ctx,
                             Consumer<Component> consumer, TooltipFlag flag,
                             DataComponentGetter components) {
        consumer.accept(ComponentUtils.mergeStyles(
            this.instrument.value().description(),
            Style.EMPTY.withColor(ChatFormatting.GRAY)));
    }
}
```

`Instrument` 本身是注册表 `Registries.INSTRUMENT` 中的条目（由 JSON 数据包定义），内部字段：
- `use_duration`：float（秒）
- `range`：int（方块）
- `sound_event`：`Holder<SoundEvent>`
- `description`：`Component`

### 8.3 原版山羊角

原版通过数据驱动注册 8 种山羊角音色（均为 `Instrument` 注册表条目）：
- `minecraft:goat_horn`、`minecraft:sing_goat_horn`、`minecraft:seek_goat_horn`、`minecraft:feel_goat_horn`
- `minecraft:admire_goat_horn`、`minecraft:call_goat_horn`、`minecraft:yearn_goat_horn`、`minecraft:dream_goat_horn`

对应的 `GoatHornItem` 中调用 `DataComponents.INSTRUMENT` 把乐器保存进 ItemStack。

### 8.4 代码示例

```java
// 创建一个带乐器的山羊角
ItemStack horn = new ItemStack(Items.GOAT_HORN);

// 1) 获取 registry 中的 Instrument 条目（推荐使用 Holder 而非直接引用）
Holder<Instrument> sing = BuiltInRegistries.INSTRUMENT
    .getHolder(ResourceKey.create(Registries.INSTRUMENT,
        Identifier.ofVanilla("sing_goat_horn")))
    .orElseThrow();

// 2) 包装为组件值 InstrumentComponent 再设置
horn.set(DataComponents.INSTRUMENT, new InstrumentComponent(sing));

// 3) 吹奏冷却等信息由 UseCooldown 组件决定（独立于 INSTRUMENT）
horn.set(DataComponents.USE_COOLDOWN, new UseCooldown(7.0F));
horn.set(DataComponents.MAX_STACK_SIZE, 1);
```

### 8.5 持久化格式（NBT / JSON）

**Codec**：`InstrumentComponent.CODEC`（内部用 `Instrument.CODEC` —— 即 registry id 字符串）

```nbt
"minecraft:sing_goat_horn"   // 组件值本身只是一个 Instrument 的 ResourceLocation
```

| 字段 | 类型 | 说明 |
|-----|------|------|
| （根值） | `ResourceLocation` | `Instrument` registry 条目的 ID（如 `minecraft:sing_goat_horn`） |

**与旧版 NBT 的对应**：旧版通过 `GoatHornItem.Instrument` 枚举 + `tag.instrument` int 索引选择固定的 8 种山羊角音色。新版通过 `Instrument` registry 实现完全数据驱动，组件层用 `InstrumentComponent` 对 `Holder<Instrument>` 做了一次轻量包装。

**数据驱动配置示例**：

```json
{
  "components": {
    "minecraft:instrument": "minecraft:sing_goat_horn"
  }
}
```

---

## 9. CHARGED_PROJECTILES — 弩装填的弹药

### 9.1 组件注册

```java
public static final DataComponentType<ChargedProjectiles> CHARGED_PROJECTILES = register(
    "charged_projectiles",
    b -> b.persistent(ChargedProjectiles.CODEC)
          .networkSynchronized(ChargedProjectiles.STREAM_CODEC)
          .cacheEncoding()
);
```

### 9.2 ChargedProjectiles 值类型

```java
// 弩已装填的弹药列表（ItemStack 列表）
// 原版弩可以装填：
//   - 普通弹药：1 支箭（正常弩）
//   - 多重射击附魔：3 支箭
//   - 烟花火箭：1 个（发射爆炸烟花）
public record ChargedProjectiles(List<ItemStack> projectiles) {
    
    public static final ChargedProjectiles EMPTY =
        new ChargedProjectiles(List.of());
    
    // 是否装填了弹药？
    public boolean isEmpty() { return this.projectiles.isEmpty(); }
    
    public static final Codec<ChargedProjectiles> CODEC =
        ItemStack.CODEC.listOf()
            .xmap(ChargedProjectiles::new, ChargedProjectiles::projectiles);
}
```

### 9.3 弩的装填/发射流程

```java
// === 装填阶段（玩家长按使用）===
ItemStack chargeProjectile(ItemStack crossbow, ItemStack projectile,
                           @Nullable Player player, boolean creative) {
    // 1. 检查是否已装填
    ChargedProjectiles existing = crossbow.getOrDefault(
        DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY);
    if (!existing.isEmpty()) return crossbow;
    
    // 2. 创建装填列表（通常 1 个弹药，多重射击附魔为 3 个）
    List<ItemStack> projectiles = new ArrayList<>();
    int ammoCount = EnchantmentHelper.getEnchantmentLevel(
        Enchantments.MULTISHOT, crossbow) > 0 ? 3 : 1;
    
    for (int i = 0; i < ammoCount; i++) {
        projectiles.add(projectile.copy());
    }
    
    // 3. 保存到组件
    crossbow.set(DataComponents.CHARGED_PROJECTILES,
        new ChargedProjectiles(projectiles));
    
    return crossbow;
}

// === 发射阶段（玩家松开使用）===
void fireProjectiles(Level level, LivingEntity shooter, InteractionHand hand,
                     ItemStack crossbow, float pitch, float yaw, float roll,
                     float velocity, float inaccuracy) {
    ChargedProjectiles charged = crossbow.getOrDefault(
        DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY);
    
    for (ItemStack projectile : charged.projectiles()) {
        // 创建抛射物实体（Arrow/FireworkRocket）
        Projectile projectileEntity = createProjectile(
            level, shooter, projectile, pitch, yaw, roll, velocity, inaccuracy);
        level.addFreshEntity(projectileEntity);
    }
    
    // 清空装填
    crossbow.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY);
    crossbow.hurtAndBreak(3, shooter, hand == InteractionHand.MAIN_HAND ?
        EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
}
```

### 9.4 持久化格式（NBT）

**Codec**：`ChargedProjectiles.CODEC`（`ItemStack.CODEC.listOf()`）

```nbt
[
  { id: "minecraft:arrow", count: 1 },
  { id: "minecraft:arrow", count: 1 },
  { id: "minecraft:arrow", count: 1 }
]
```

| 字段 | 类型 | 默认值 | 说明 |
|-----|------|--------|------|
| （根列表） | `List<ItemStack>` | 空 | 已装填的弹药物品栈列表 |

**与旧版 NBT 的对应**：旧版使用 `ChargedProjectiles`（`Charged` boolean + `ChargedProjectiles` List）+ `Fireworks` 标签混合存放。新版统一为单一组件 `CHARGED_PROJECTILES`。

**数据驱动配置示例**：

```json
{
  "components": {
    "minecraft:charged_projectiles": [
      { "id": "minecraft:arrow", "count": 1 },
      { "id": "minecraft:arrow", "count": 1 },
      { "id": "minecraft:arrow", "count": 1 }
    ]
  }
}
```

---

## 10. FIREWORKS — 烟花火箭

### 10.1 组件注册

```java
public static final DataComponentType<Fireworks> FIREWORKS = register(
    "fireworks",
    b -> b.persistent(Fireworks.CODEC)
          .networkSynchronized(Fireworks.STREAM_CODEC)
          .cacheEncoding()
);
```

### 10.2 Fireworks 值类型

```java
// 烟花火箭的配方：飞行时间 + 爆炸配置
public record Fireworks(int flightDuration, List<FireworkExplosion> explosions) {
    
    public record FireworkExplosion(
        FireworkExplosion.Shape shape,       // 形状：小球/大球/星形/苦力怕脸/爆裂
        List<Integer> colors,                // 颜色列表（RGB int）
        List<Integer> fadeColors,            // 褪色颜色（可选）
        boolean hasTrail,                     // 有轨迹
        boolean hasTwinkle                    // 有闪烁
    ) {
        public enum Shape implements StringRepresentable {
            SMALL_BALL, LARGE_BALL, STAR, CREEPER, BURST
        }
    }
    
    public static final Codec<Fireworks> CODEC = RecordCodecBuilder.create(
        i -> i.group(
            ExtraCodecs.intRange(0, 255)
                .optionalFieldOf("flight_duration", 1)
                .forGetter(Fireworks::flightDuration),
            FireworkExplosion.CODEC.listOf()
                .optionalFieldOf("explosions", List.of())
                .forGetter(Fireworks::explosions)
        ).apply(i, Fireworks::new)
    );
}
```

### 10.3 原版配置示例

**红色小球烟花（最简单）**：
```json
{
  "components": {
    "minecraft:fireworks": {
      "flight_duration": 1,
      "explosions": [
        {"shape": "small_ball", "colors": [11743532]}
      ]
    }
  }
}
// 11743532 = 0xB3312C = 暗红色（红色染料）
```

**彩虹星形大烟花**：
```json
{
  "components": {
    "minecraft:fireworks": {
      "flight_duration": 3,
      "explosions": [
        {
          "shape": "large_ball",
          "colors": [14188339, 11685080, 8073150, 2651799, 15790320],
          "has_trail": true,
          "has_twinkle": true
        }
      ]
    }
  }
}
```

### 10.4 代码示例

**创建自定义烟花**：
```java
// 一个巨大的彩虹爆炸烟花
Fireworks rainbowFirework = new Fireworks(
    4,  // 较长的飞行时间（更高）
    List.of(
        new Fireworks.FireworkExplosion(
            Fireworks.FireworkExplosion.Shape.LARGE_BALL,
            // 红、橙、黄、绿、蓝、紫
            List.of(11743532, 15435844, 14602026, 4312372, 2651799, 8073150),
            // 褪色到白
            List.of(15790320),
            true,   // 有轨迹
            true    // 有闪烁
        )
    )
);

ItemStack firework = new ItemStack(Items.FIREWORK_ROCKET, 16);
firework.set(DataComponents.FIREWORKS, rainbowFirework);
```

**烟花火箭的发射逻辑**：
```java
// 玩家手持烟花火箭时右键：
public InteractionResult use(Level level, Player player, InteractionHand hand) {
    ItemStack stack = player.getItemInHand(hand);
    Fireworks fireworks = stack.get(DataComponents.FIREWORKS);
    if (fireworks == null) return InteractionResult.PASS;
    
    if (level instanceof ServerLevel serverLevel) {
        // 创建烟花火箭实体
        FireworkRocketEntity rocket = new FireworkRocketEntity(
            level, stack.copy(), player,
            player.getX(), player.getEyeY() - 0.15, player.getZ(), true);
        serverLevel.addFreshEntity(rocket);
        
        stack.consume(1, player);
    }
    
    return InteractionResult.sidedSuccess(level.isClientSide);
}
```

### 10.5 持久化格式（NBT）

**Codec**：`Fireworks.CODEC`

```nbt
{
  flight_duration: 3,
  explosions: [
    {
      shape: "large_ball",
      colors: [14188339, 11685080, 8073150],
      fade_colors: [15790320],
      has_trail: true,
      has_twinkle: true
    }
  ]
}
```

| 字段 | 类型 | 默认值 | 说明 |
|-----|------|--------|------|
| `flight_duration` | `int`（0-255） | `1` | 烟花火箭飞行时间（秒，实际上决定飞行高度） |
| `explosions[].shape` | `string`（枚举） | 必需 | `small_ball`/`large_ball`/`star`/`creeper`/`burst` |
| `explosions[].colors` | `List<int>` | 必需 | 爆炸颜色 RGB 值列表 |
| `explosions[].fade_colors` | `List<int>` | 空 | 爆炸后淡出颜色 |
| `explosions[].has_trail` | `boolean` | `false` | 是否有粒子尾迹 |
| `explosions[].has_twinkle` | `boolean` | `false` | 是否有闪烁粒子 |

**与旧版 NBT 的对应**：旧版使用 `Fireworks` compound（`Flight` byte + `Explosions` List），再嵌套 `Explosion`（`Flicker`、`Trail`、`Type`、`Colors`、`FadeColors`）。新版字段更具语义化、使用 snake_case。

**数据驱动配置示例**：

```json
{
  "components": {
    "minecraft:fireworks": {
      "flight_duration": 3,
      "explosions": [
        {
          "shape": "star",
          "colors": [11743532, 15435844, 4312372],
          "has_trail": true,
          "has_twinkle": true
        }
      ]
    }
  }
}
```

---

## 11. MAP_ID & MAP_COLOR & MAP_DECORATIONS — 地图组件

### 11.1 地图相关组件注册

```java
// 地图的全局 ID（对应 world/data/map_<id>.dat 文件）
public static final DataComponentType<Integer> MAP_ID = register(
    "map_id",
    b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT)
);

// 地图的颜色（物品/装饰颜色）
public static final DataComponentType<Integer> MAP_COLOR = register(
    "map_color",
    b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).cacheEncoding()
);

// 地图上的装饰标记（玩家位置标记、旗帜、宝箱标记等）
public static final DataComponentType<MapDecorations> MAP_DECORATIONS = register(
    "map_decorations",
    b -> b.persistent(MapDecorations.CODEC)
          .networkSynchronized(MapDecorations.STREAM_CODEC)
          .cacheEncoding()
);
```

### 11.2 MapDecorations 值类型

```java
// 地图上的装饰/标记集合
public record MapDecorations(Map<String, MapDecoration> decorations) {
    
    // 单个标记
    public record MapDecoration(
        MapDecoration.Type type,  // 类型：玩家、框架、红色 X、白色旗帜、蓝色旗帜等
        double x,                  // X 坐标（世界坐标）
        double z,                  // Z 坐标（世界坐标）
        double rotation,           // 旋转角度
        Component name             // 标记名称（可选）
    ) {
        public enum Type implements StringRepresentable {
            PLAYER, FRAME, RED_MARKER, BLUE_MARKER,
            TARGET_X, TARGET_POINT, PLAYER_OFF_MAP, PLAYER_OFF_LIMITS,
            MANSION, MONUMENT, BANNER_WHITE, BANNER_ORANGE,
            BANNER_MAGENTA, BANNER_LIGHT_BLUE, BANNER_YELLOW,
            BANNER_LIME, BANNER_PINK, BANNER_GRAY, BANNER_LIGHT_GRAY,
            BANNER_CYAN, BANNER_PURPLE, BANNER_BLUE, BANNER_BROWN,
            BANNER_GREEN, BANNER_RED, BANNER_BLACK,
            RED_X  // 用于宝藏地图
        }
    }
    
    public static final Codec<MapDecorations> CODEC = ...;
}
```

### 11.3 代码示例

**创建探险家地图**（指向最近的森林府邸）：
```java
// 创建地图物品（内部会分配 MAP_ID）
ItemStack explorerMap = MapItem.create(level, woodlandMansionPos.getX(),
    woodlandMansionPos.getZ(), (byte)2, true, true);

// 设置府邸标记（红色 X）
MapDecorations decorations = new MapDecorations(Map.of(
    "mansion",
    new MapDecorations.MapDecoration(
        MapDecorations.MapDecoration.Type.MANSION,
        woodlandMansionPos.getX(), woodlandMansionPos.getZ(),
        180.0,  // 旋转
        Component.literal("森林府邸").withStyle(ChatFormatting.DARK_GREEN)
    )
));
explorerMap.set(DataComponents.MAP_DECORATIONS, decorations);
explorerMap.set(DataComponents.MAP_COLOR, 5393476);  // 绿色调
```

**普通地图的创建流程**：
```java
// 在 MapItem 中：
public static ItemStack create(Level level, int x, int z, byte scale,
                               boolean trackingPosition, boolean unlimitedTracking) {
    int mapId = level.getFreeMapId();  // 获取新的地图 ID
    
    // 创建 MapData（地图的实际内容，存储在 world/data/）
    MapData mapData = MapData.create(x, z, scale, trackingPosition,
        unlimitedTracking, level.dimension());
    level.setMapData("map_" + mapId, mapData);
    
    // 创建物品
    ItemStack map = new ItemStack(Items.FILLED_MAP);
    map.set(DataComponents.MAP_ID, mapId);
    map.set(DataComponents.MAP_COLOR, mapData.getColor());
    return map;
}
```

### 11.4 持久化格式（NBT）

地图组件包含三个独立的组件：`MAP_ID`（整数）、`MAP_COLOR`（整数）和 `MAP_DECORATIONS`（复合结构）。

```nbt
{
  "components": {
    "minecraft:map_id": 42,
    "minecraft:map_color": 5393476,
    "minecraft:map_decorations": {
      "mansion": {
        "type": "minecraft:mansion",
        "x": 1234.5,
        "z": -567.8,
        "rotation": 180.0,
        "name": '{"text":"森林府邸","color":"dark_green"}'
      },
      "player_spawn": {
        "type": "minecraft:player",
        "x": 0.0,
        "z": 0.0,
        "rotation": 0.0
      }
    }
  }
}
```

| 组件 | 字段 | 类型 | 默认值 | 说明 |
|-----|------|------|--------|------|
| `MAP_ID` | `minecraft:map_id` | `Int` | **必需** | 地图的全局 ID，对应 `world/data/map_<id>.dat` 文件 |
| `MAP_COLOR` | `minecraft:map_color` | `Int` | — | 地图边框颜色（RGB 整数，决定物品栏中地图物品的颜色） |
| `MAP_DECORATIONS` | `minecraft:map_decorations` | `Compound` | `{}` | 地图标记集合，键为标记名称，值为单个标记数据 |
| — `.type` | `String` | — | 标记类型（如 `minecraft:player`, `minecraft:mansion`, `minecraft:red_x`） |
| — `.x` | `Double` | `0.0` | X 坐标（世界坐标） |
| — `.z` | `Double` | `0.0` | Z 坐标（世界坐标） |
| — `.rotation` | `Double` | `0.0` | 旋转角度（度） |
| — `.name` | `String(Component JSON)` | `null` | 标记名称（可选，文本组件 JSON 字符串） |

**常见标记类型（部分）**：`player`, `frame`, `red_marker`, `blue_marker`, `target_x`, `target_point`, `player_off_map`, `player_off_limits`, `mansion`, `monument`, `banner_white`, `banner_red`, `red_x`

**与旧版 NBT 的对应**：
- 旧版：`{map: 42, display: {MapColor: 5393476}, Decorations: [...]}`
- 新版：分为三个独立的组件，结构更清晰

**数据驱动配置示例**：
```json
{
  "components": {
    "minecraft:map_id": 0,
    "minecraft:map_color": 5393476,
    "minecraft:map_decorations": {
      "spawn_point": {
        "type": "minecraft:target_point",
        "x": 0.0,
        "z": 0.0,
        "rotation": 0.0
      }
    }
  }
}
```

---

## 12. WRITABLE_BOOK_CONTENT & WRITTEN_BOOK_CONTENT — 书本内容

### 12.1 组件注册

```java
// 书与笔（正在编辑）的内容：纯文本页面列表
public static final DataComponentType<WritableBookContent> WRITABLE_BOOK_CONTENT = register(
    "writable_book_content",
    b -> b.persistent(WritableBookContent.CODEC)
          .networkSynchronized(WritableBookContent.STREAM_CODEC)
);

// 成书（已完成）的内容：格式化 Component 页面 + 标题 + 作者
public static final DataComponentType<WrittenBookContent> WRITTEN_BOOK_CONTENT = register(
    "written_book_content",
    b -> b.persistent(WrittenBookContent.CODEC)
          .networkSynchronized(WrittenBookContent.STREAM_CODEC)
          .cacheEncoding()
);
```

### 12.2 值类型

```java
// 书与笔（未完成）— 简单字符串页面
public record WritableBookContent(List<String> pages, int generation) {
    public static final WritableBookContent EMPTY =
        new WritableBookContent(List.of(), 0);
    
    public static final Codec<WritableBookContent> CODEC = RecordCodecBuilder.create(
        i -> i.group(
            Codec.STRING.listOf().fieldOf("pages").forGetter(WritableBookContent::pages),
            Codec.INT.optionalFieldOf("generation", 0).forGetter(WritableBookContent::generation)
        ).apply(i, WritableBookContent::new)
    );
}

// 成书（完成）— 格式化文本页面 + 元数据
public record WrittenBookContent(
    Filterable<List<Component>> pages,   // 页面内容（带文本过滤）
    String title,                         // 书名
    String author,                        // 作者名
    int generation,                       // 复制代数（0=原作，1=副本，2=副本的副本）
    boolean resolved                      // 是否已解析（防止命令注入攻击）
) {
    // Component = 支持颜色/格式/事件的富文本
    // Filterable<T> = "可过滤的"容器（原版用于聊天内容过滤）
    
    public static final Codec<WrittenBookContent> CODEC = RecordCodecBuilder.create(
        i -> i.group(
            ComponentSerialization.CODEC.listOf()
                .xmap(Filterable::fromList, Filterable::get)
                .fieldOf("pages").forGetter(WrittenBookContent::pages),
            Codec.STRING.fieldOf("title").forGetter(WrittenBookContent::title),
            Codec.STRING.fieldOf("author").forGetter(WrittenBookContent::author),
            Codec.INT.optionalFieldOf("generation", 0).forGetter(WrittenBookContent::generation),
            Codec.BOOL.optionalFieldOf("resolved", false).forGetter(WrittenBookContent::resolved)
        ).apply(i, WrittenBookContent::new)
    );
}
```

### 12.3 代码示例

**创建一本成书**：
```java
List<Component> pages = List.of(
    Component.literal("第一章\n\n")
        .withStyle(ChatFormatting.BOLD, ChatFormatting.UNDERLINE)
        .append(Component.literal("在一个风和日丽的早晨，")
            .withStyle(ChatFormatting.BLACK)),
    
    Component.literal("第二章\n\n")
        .withStyle(ChatFormatting.BOLD, ChatFormatting.UNDERLINE)
        .append(Component.literal("勇者踏上了旅途...")
            .withStyle(ChatFormatting.DARK_GRAY))
);

WrittenBookContent content = new WrittenBookContent(
    Filterable.fromList(pages),  // 可过滤的页面列表
    "我的第一本书",              // 标题
    "玩家",                     // 作者
    0,                          // 原作（0 代）
    true                        // 已解析
);

ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
book.set(DataComponents.WRITTEN_BOOK_CONTENT, content);
book.set(DataComponents.CUSTOM_NAME,
    Component.literal("我的第一本书").withStyle(ChatFormatting.DARK_BLUE));
```

**书与笔 → 成书的转换**：
```java
// 玩家在签书界面完成写作后：
ItemStack signBook(Player player, String title, String author) {
    WritableBookContent writing = player.getMainHandItem()
        .getOrDefault(DataComponents.WRITABLE_BOOK_CONTENT, WritableBookContent.EMPTY);
    
    // 将纯文本页面转换为 Component 页面
    List<Component> pages = writing.pages().stream()
        .map(Component::literal)
        .collect(Collectors.toList());
    
    // 创建成书
    ItemStack signedBook = new ItemStack(Items.WRITTEN_BOOK);
    signedBook.set(DataComponents.WRITTEN_BOOK_CONTENT,
        new WrittenBookContent(
            Filterable.fromList(pages),
            title, author, 0, true));
    signedBook.set(DataComponents.CUSTOM_NAME, Component.literal(title));
    
    return signedBook;
}
```

### 12.4 持久化格式（NBT）

书本内容组件分为两个独立的组件：`WRITABLE_BOOK_CONTENT`（书与笔，纯文本）和 `WRITTEN_BOOK_CONTENT`（成书，富文本）。

#### WRITABLE_BOOK_CONTENT — 书与笔

```nbt
{
  "components": {
    "minecraft:writable_book_content": {
      "pages": [
        "这是第一页的内容...",
        "第二页的文字..."
      ],
      "generation": 0
    }
  }
}
```

| 字段 | 类型 | 默认值 | 说明 |
|-----|------|--------|------|
| `pages` | `List<String>` | `[]` | 纯文本页面列表，每页为一个字符串 |
| `generation` | `Int` | `0` | 复制代数（0=原始，1=副本，2=副本的副本） |

#### WRITTEN_BOOK_CONTENT — 成书

```nbt
{
  "components": {
    "minecraft:written_book_content": {
      "pages": [
        '{"text":"第一章\\n\\n","bold":true,"underlined":true,"color":"black"}',
        '{"text":"\\n\\n第二章\\n\\n","bold":true,"color":"dark_gray"}'
      ],
      "filtered_pages": [],
      "title": "我的第一本书",
      "filtered_title": null,
      "author": "玩家",
      "generation": 0,
      "resolved": true
    }
  }
}
```

| 字段 | 类型 | 默认值 | 说明 |
|-----|------|--------|------|
| `pages` | `List<String(Component JSON)>` | `[]` | 富文本页面列表，每页为一个文本组件 JSON 字符串 |
| `filtered_pages` | `List<String(Component JSON)>` | `[]` | 经过过滤的页面（服务端用于聊天过滤） |
| `title` | `String` | **必需** | 书本标题 |
| `filtered_title` | `String` | `null` | 过滤后的标题 |
| `author` | `String` | **必需** | 作者名称 |
| `generation` | `Int` | `0` | 复制代数（0=原作，1=副本，2=副本的副本，3=无法复制） |
| `resolved` | `Boolean` | `false` | 是否已解析（用于防止命令注入攻击；如果为 false，则在第一次阅读时解析） |

**generation 含义**：
- `0` = 原作（original）— 可复制
- `1` = 副本（copy）— 可复制
- `2` = 副本的副本（copy of copy）— 可复制
- `3` = 陈旧（tattered）— 无法再复制

**与旧版 NBT 的对应**：
- 旧版书与笔：`{pages: ["...", "..."], generation: 0}`
- 旧版成书：`{pages: ["{\"text\":\"...\"}"], title: "书名", author: "作者", generation: 0}`
- 新版：结构基本相同，只是移到 `components.minecraft:writable_book_content` / `components.minecraft:written_book_content` 下

**数据驱动配置示例**：
```json
{
  "components": {
    "minecraft:written_book_content": {
      "pages": [
        "{\"text\":\"第一章\\n\\n欢迎阅读本书！\",\"bold\":true}"
      ],
      "title": "我的第一本书",
      "author": "玩家",
      "generation": 0,
      "resolved": true
    }
  }
}
```

---

## 13. 综合示例：自定义魔法物品

### 13.1 "神秘法杖" — 带自定义数据的特殊物品

```java
ItemStack createMagicStaff() {
    ItemStack staff = new ItemStack(Items.BLAZE_ROD);
    
    // === 基础属性 ===
    staff.set(DataComponents.MAX_STACK_SIZE, 1);
    staff.set(DataComponents.RARITY, Rarity.RARE);
    
    // === 自定义数据（法术系统）===
    CompoundTag magicData = new CompoundTag();
    
    // 当前激活的法术
    magicData.putString("active_spell", "fireball");
    // 法术等级
    magicData.putInt("spell_level", 3);
    // 法力消耗
    magicData.putInt("mana_cost", 25);
    // 冷却时间 (tick)
    magicData.putInt("cooldown", 40);
    // 所有者 UUID
    magicData.putUUID("owner", player.getUUID());
    // 已使用次数（耐久统计）
    magicData.putInt("uses", 0);
    // 附加状态：是否被激活
    magicData.putBoolean("is_charged", false);
    
    staff.set(DataComponents.CUSTOM_DATA, CustomData.of(magicData));
    
    // === 武器属性 ===
    staff.set(DataComponents.WEAPON, new Weapon(4, 0));  // 基础 4 点伤害
    staff.set(DataComponents.ATTRIBUTE_MODIFIERS,
        ItemAttributeModifiers.builder()
            .add(Attributes.ATTACK_DAMAGE,
                 new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID,
                    3.0, AttributeModifier.Operation.ADD_VALUE),
                 EquipmentSlotGroup.MAINHAND)
            .add(Attributes.ATTACK_SPEED,
                 new AttributeModifier(Item.BASE_ATTACK_SPEED_ID,
                    -2.5, AttributeModifier.Operation.ADD_VALUE),
                 EquipmentSlotGroup.MAINHAND)
            .build());
    
    // === 攻击范围 ===
    staff.set(DataComponents.ATTACK_RANGE, 4.0F);  // 比普通武器远 1 格
    
    // === 使用冷却 ===
    staff.set(DataComponents.USE_COOLDOWN, new UseCooldown(0.8F));  // 0.8 秒冷却
    
    // === 名称 ===
    staff.set(DataComponents.CUSTOM_NAME,
        Component.literal("烈焰法杖")
            .withStyle(ChatFormatting.GOLD)
            .withStyle(style -> style.withItalic(false)));
    
    // === 描述 ===
    staff.set(DataComponents.LORE, new ItemLore(List.of(
        Component.literal(""),
        Component.literal("按右键释放火球术")
            .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC),
        Component.literal(""),
        Component.literal("等级 III").withStyle(ChatFormatting.YELLOW),
        Component.literal("法力消耗: 25").withStyle(ChatFormatting.BLUE),
        Component.literal("冷却: 0.8s").withStyle(ChatFormatting.DARK_GRAY),
        Component.literal(""),
        Component.literal("已绑定至" + player.getName().getString())
            .withStyle(ChatFormatting.DARK_PURPLE)
    )));
    
    // === 附魔光效 ===
    staff.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
    
    return staff;
}
```

### 13.2 "实体召唤卷轴" — 带自定义实体的消耗品

```java
ItemStack createSummonScroll(EntityType<?> entityType, int count) {
    ItemStack scroll = new ItemStack(Items.PAPER);
    
    // === 自定义实体数据 ===
    CompoundTag entityNbt = new CompoundTag();
    entityNbt.putString("id", BuiltInRegistries.ENTITY_TYPE.getKey(entityType).toString());
    entityNbt.putBoolean("CustomNameVisible", true);
    
    scroll.set(DataComponents.ENTITY_DATA,
        TypedEntityData.of(entityType, entityNbt)
    );
    
    // === 自定义数据（召唤数量）===
    CompoundTag custom = new CompoundTag();
    custom.putInt("summon_count", count);
    custom.putString("summon_type",
        Component.translatable(entityType.getDescriptionId()).getString());
    scroll.set(DataComponents.CUSTOM_DATA, CustomData.of(custom));
    
    // === 消耗属性 ===
    scroll.set(DataComponents.CONSUMABLE, Consumable.DEFAULT);
    scroll.set(DataComponents.USE_EFFECTS, new UseEffects(false, true, 0.5F));
    
    // === 名称 ===
    scroll.set(DataComponents.CUSTOM_NAME,
        Component.literal("召唤卷轴：" +
            Component.translatable(entityType.getDescriptionId()).getString())
                .withStyle(ChatFormatting.LIGHT_PURPLE)
                .withStyle(style -> style.withItalic(false)));
    
    // === 描述 ===
    scroll.set(DataComponents.LORE, new ItemLore(List.of(
        Component.literal(""),
        Component.literal("右键使用")
            .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC),
        Component.literal("召唤 " + count + " 个目标生物")
            .withStyle(ChatFormatting.YELLOW)
    )));
    
    return scroll;
}
```

### 13.3 特殊物品组件使用建议

| 场景 | 推荐组件 | 原因 |
|-----|---------|------|
| 需要存储任意 NBT 数据 | `CUSTOM_DATA` | 最灵活，无需注册新类型 |
| 存储"生成什么实体" | `ENTITY_DATA` | 刷怪蛋/召唤类物品的标准组件 |
| 存储"桶里装什么生物" | `BUCKET_ENTITY_DATA` | 桶类物品的标准组件 |
| 制作药水类物品 | `POTION_CONTENTS` | 自动处理颜色、效果显示等 |
| 自定义音乐/声音物品 | `JUKEBOX_PLAYABLE` / `INSTRUMENT` | 与原版音乐系统整合 |
| 带颜色/形状的爆炸物 | `FIREWORKS` | 标准的烟花配方系统 |
| 可书写的物品 | `WRITABLE_BOOK_CONTENT` / `WRITTEN_BOOK_CONTENT` | 富文本页面系统 |
| 需要追踪地图 | `MAP_ID` + `MAP_DECORATIONS` | 原版地图系统 |
| 需要装填/发射弹药 | `CHARGED_PROJECTILES` | 弩的标准装填机制 |

> **核心经验**：优先选择**专用组件**（如 `POTION_CONTENTS`、`ENTITY_DATA`）而不是 `CUSTOM_DATA`。专用组件提供类型安全、自动序列化、命令语法支持，且与原版系统（物品栏、命令、数据包）更好地集成。只有当没有专用组件合适时，才退回到 `CUSTOM_DATA`。
