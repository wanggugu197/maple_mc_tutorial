# DataComponent 数据组件系统 — Part 01：系统概述与核心架构

> **适用版本**: NeoForge 26.1.x / Minecraft 1.21.x  
> **参考源码位置**:  
> - Vanilla Minecraft: [DataComponents.java](minecraft-sources/net/minecraft/core/component/DataComponents.java)、[DataComponentType.java](minecraft-sources/net/minecraft/core/component/DataComponentType.java)、[DataComponentMap.java](minecraft-sources/net/minecraft/core/component/DataComponentMap.java)、[PatchedDataComponentMap.java](minecraft-sources/net/minecraft/core/component/PatchedDataComponentMap.java)、[DataComponentPatch.java](minecraft-sources/net/minecraft/core/component/DataComponentPatch.java)  
> - 扩展（NeoForge 增加的部分将在相应章节标注 **🔷 NeoForge** 徽标）

---

## 目录

1. [系统定位与设计理念](#1-系统定位与设计理念)
2. [核心类关系与架构分层](#2-核心类关系与架构分层)
3. [DataComponentType 详解](#3-datacomponenttype-详解)
4. [DataComponentMap 与原型-补丁模型](#4-datacomponentmap-与原型-补丁模型)
5. [DataComponentPatch 序列化与补丁机制](#5-datacomponentpatch-序列化与补丁机制)
6. [DataComponentHolder 接口体系](#6-datacomponentholder-接口体系)
7. [完整的生命周期流程示例](#7-完整的生命周期流程示例)

---

## 1. 系统定位与设计理念

### 1.1 解决的核心问题

在 Minecraft 1.21 之前，物品的属性、状态、行为由分散的 NBT 标签管理：
- 耐久度：`Damage` 标签
- 附魔：`Enchantments` 列表
- 自定义名称：`display.Name` 标签
- 每个 Item 的特殊行为：硬编码在 `Item` 类的方法中

这种方式存在 **类型不安全**、**数据冗余**、**难以扩展** 三大痛点。DataComponent 系统从根本上改变了这一设计：

> **核心思想：将物品数据视为可复用的、类型化的组件集合，而非自由格式的 NBT 映射。**

### 1.2 设计哲学

| 设计原则 | 具体实现 |
|---------|---------|
| **强类型** | 每个 `DataComponentType<T>` 携带明确的泛型值类型，编译期即可保证类型安全 |
| **不可变数据** | 推荐使用 Java `record`，每个组件值都是不可变对象，杜绝共享可变状态 |
| **原型-补丁** | `Item` 定义默认组件（原型），`ItemStack` 只存储与原型的差异（补丁） |
| **自动编解码** | 每个组件自带 `Codec<T>`（磁盘持久化）和 `StreamCodec`（网络同步） |
| **统一访问** | 所有组件通过统一的 `get() / set() / update()` API 操作 |

### 1.3 Vanilla 原版组件分类总览

原版 [DataComponents.java](minecraft-sources/net/minecraft/core/component/DataComponents.java) 中注册了 **72 个** 组件，按功能可划分为：

| 分类 | 组件数量 | 典型代表 | 用途 |
|-----|---------|---------|------|
| **基础属性** | 4 | `MAX_STACK_SIZE`, `MAX_DAMAGE`, `DAMAGE`, `RARITY` | 堆叠、耐久、稀有度 |
| **附魔系统** | 3 | `ENCHANTMENTS`, `STORED_ENCHANTMENTS`, `REPAIR_COST` | 附魔列表、附魔书、铁砧惩罚 |
| **工具武器** | 6 | `TOOL`, `WEAPON`, `PIERCING_WEAPON`, `KINETIC_WEAPON`, `MINIMUM_ATTACK_CHARGE`, `DAMAGE_TYPE` | 挖掘速度、攻击伤害、特殊武器机制 |
| **属性修饰** | 2 | `ATTRIBUTE_MODIFIERS`, `ATTACK_RANGE` | 物品附加的实体属性修饰符 |
| **显示与提示** | 7 | `ITEM_NAME`, `CUSTOM_NAME`, `ITEM_MODEL`, `ITEM_LORE`, `TOOLTIP_STYLE`, `TOOLTIP_DISPLAY`, `ENCHANTMENT_GLINT_OVERRIDE` | 名称、模型、悬浮提示 |
| **食物与消耗** | 7 | `FOOD`, `USE_EFFECTS`, `USE_COOLDOWN`, `CONSUMABLE`, `USE_REMAINDER`, `CONSUMABLE_LISTENER`, `Consumables` | 食物属性、使用冷却、消耗效果 |
| **战斗与防御** | 3 | `DAMAGE_RESISTANT`, `DEATH_PROTECTION`, `BLOCKS_ATTACKS` | 伤害抗性、复活（不死图腾）、格挡 |
| **装备系统** | 3 | `EQUIPPABLE`, `PROVIDES_TRIM_MATERIAL`, `ENCHANTABLE` | 装备槽位、盔甲纹饰素材 |
| **自定义数据** | 2 | `CUSTOM_DATA`, `CUSTOM_MODEL_DATA` | 模组自定义数据、自定义模型标记 |
| **容器物品** | 4 | `CONTAINER`, `BUNDLE_CONTENTS`, `CONTAINER_LOOT`, `LOCK` | 箱子、收纳袋、战利品表 |
| **特殊物品** | 8 | `CHARGED_PROJECTILES`, `FIREWORKS`, `FIREWORK_EXPLOSION`, `POTION_CONTENTS`, `SUSPICIOUS_STEW_EFFECTS`, `WRITABLE_BOOK_CONTENT`, `WRITTEN_BOOK_CONTENT`, `MAP_ID`, `MAP_COLOR`, `MAP_DECORATIONS`, `MAP_POST_PROCESSING`, `INSTRUMENT`, `JUKEBOX_PLAYABLE` | 弩、烟花、药水、书、地图、唱片 |
| **方块与实体** | 7 | `ENTITY_DATA`, `BUCKET_ENTITY_DATA`, `BLOCK_ENTITY_DATA`, `BLOCK_STATE`, `BEES`, `DEBUG_STICK_STATE`, `POT_DECORATIONS` | 刷怪蛋、桶装生物、方块实体 NBT |
| **标志位组件** | 3 | `UNBREAKABLE`, `FIRE_RESISTANT`, `CREATIVE_SLOT_LOCK` | 不可破坏、防火、创造模式锁定 |
| **冒险模式** | 2 | `CAN_PLACE_ON`, `CAN_BREAK` | 冒险模式下可放置/破坏的方块 |
| **装饰/外观** | 4 | `DYED_COLOR`, `TRIM`, `BASE_COLOR`, `BANNER_PATTERNS` | 皮革染色、盔甲纹饰、旗帜图案 |
| **配方与导航** | 3 | `RECIPES`, `LODESTONE_TRACKER`, `NOTE_BLOCK_SOUND` | 知识之书配方、磁石指南针、头颅音符 |
| **生物变种** | 20+ | `VILLAGER_VARIANT`, `WOLF_VARIANT`, `CAT_VARIANT`, `FOX_VARIANT`, `SALMON_SIZE`, `PARROT_VARIANT`, `TROPICAL_FISH_*`, `MOOSHROOM_VARIANT`, `HORSE_VARIANT`, etc. | 生物蛋的变种标记 |

---

## 2. 核心类关系与架构分层

### 2.1 架构分层结构图

```
┌─────────────────────────────────────────────────────────────────────────┐
│                          应用层 (ItemStack / Item)                        │
│                                                                           │
│  ItemStack                                 Item                           │
│  ├── PatchedDataComponentMap              ├── 组件默认值 (DataComponentMap)│
│  │   ├── prototype (引用 Item 的默认映射)│  ├── MAX_STACK_SIZE              │
│  │   └── patch (差异补丁)                 │  ├── MAX_DAMAGE                 │
│  │                                          │  ├── TOOL                      │
│  │                                          │  └── ...                      │
│  └── 调用: get() / set() / remove()        │                              │
│              │                                                              │
└──────────────┼──────────────────────────────────────────────────────────────┘
               ▼
┌─────────────────────────────────────────────────────────────────────────┐
│                         数据访问层 (DataComponentMap)                      │
│                                                                           │
│  DataComponentMap (只读接口)                                               │
│  ├── get(DataComponentType<T>) → T                                         │
│  ├── has(DataComponentType<?>) → boolean                                    │
│  ├── keySet() → Set<DataComponentType<?>>                                 │
│  └── stream() → Stream<TypedDataComponent<?>>                              │
│                                                                           │
│  PatchedDataComponentMap (可变实现)                                        │
│  ├── prototype: DataComponentMap                                           │
│  ├── patch: Reference2ObjectMap<DataComponentType<?>, Optional<?>>         │
│  └── set() / remove() / applyPatch()                                       │
│              │                                                              │
└──────────────┼──────────────────────────────────────────────────────────────┘
               ▼
┌─────────────────────────────────────────────────────────────────────────┐
│                       类型定义层 (DataComponentType)                       │
│                                                                           │
│  DataComponentType<T> (接口)                                              │
│  ├── codec() → Codec<T>       (磁盘持久化)                                 │
│  ├── streamCodec() → StreamCodec (网络同步)                                │
│  └── ignoreSwapAnimation() → boolean                                       │
│                                                                           │
│  DataComponents (注册中心，含 72 个静态常量)                                │
│  ├── public static final DataComponentType<Integer> MAX_STACK_SIZE        │
│  ├── public static final DataComponentType<ItemEnchantments> ENCHANTMENTS │
│  └── ... 共 72 个                                                          │
│              │                                                              │
└──────────────┼──────────────────────────────────────────────────────────────┘
               ▼
┌─────────────────────────────────────────────────────────────────────────┐
│                        值类型层 (Component Value Types)                    │
│                                                                           │
│  * 简单类型: Integer, Boolean, Unit, Component (文本)                      │
│  * 复合 record: Tool, Weapon, FoodProperties, ItemAttributeModifiers, etc. │
│  * 容器类: List<Recipe<?>>, HolderSet<Block>, ItemContainerContents        │
│  * 自定义 NBT: CustomData (CompoundTag 的包装)                             │
└──────────────────────────────────────────────────────────────────────────┘
```

### 2.2 关键类的职责划分

| 类名 | 包 | 核心职责 | 不可变? |
|-----|-----|---------|--------|
| `DataComponentType<T>` | `core.component` | 组件的"类型键"，定义如何编解码 | 是 |
| `DataComponents` | `core.component` | 72 个原版组件的静态注册中心 | 是 |
| `DataComponentMap` | `core.component` | 组件值集合的只读接口 | 是 |
| `PatchedDataComponentMap` | `core.component` | 原型+补丁的可变组件映射 | 否 |
| `DataComponentPatch` | `core.component` | 可序列化的差异补丁（用于存档/网络） | 是 |
| `DataComponentHolder` | `core.component` | 可访问组件的接口（Item 实现） | - |
| `TypedDataComponent<T>` | `core.component` | 类型键 + 值的组合对 | 是 |

---

## 3. DataComponentType 详解

### 3.1 源码结构

[DataComponentType.java](minecraft-sources/net/minecraft/core/component/DataComponentType.java) 的核心定义（下方代码为逻辑等价的简化形式，并非源码逐字转录）：

```java
public interface DataComponentType<T> {

    // 磁盘持久化的 Codec（可为 null，即为"瞬态"组件）
    @Nullable Codec<T> codec();

    // 网络同步的 StreamCodec（不可为 null）
    StreamCodec<? super RegistryFriendlyByteBuf, T> streamCodec();

    // 值交换时是否忽略动画（例如 DAMAGE 组件设为 true，避免掉落物闪烁）
    boolean ignoreSwapAnimation();

    // 顶层 Codec：按注册表中组件名称查找
    static final Codec<DataComponentType<?>> CODEC =
        Codec.lazyInitialized(() -> BuiltInRegistries.DATA_COMPONENT_TYPE.byNameCodec());

    // 判断是否为瞬态（仅内存，不落盘）
    default boolean isTransient() { return this.codec() == null; }

    // Builder 模式 —— 组件构造器
    static <T> DataComponentType.Builder<T> builder() { ... }
}
```

### 3.2 Builder 内部类 —— 组件的定义 DSL

> 下方代码展示于 [DataComponentType.java](minecraft-sources/net/minecraft/core/component/DataComponentType.java) 内的 `Builder` 静态内部类

```java
public static class Builder<T> {
    private @Nullable Codec<T> codec;           // 磁盘持久化 Codec
    private @Nullable StreamCodec<...> streamCodec; // 网络同步 Codec
    private boolean cacheEncoding;              // 是否缓存编码结果
    private boolean ignoreSwapAnimation;        // 是否忽略交换动画

    // === 设置持久化 Codec ===
    public Builder<T> persistent(Codec<T> codec) {
        this.codec = codec;
        return this;
    }

    // === 设置网络同步 Codec ===
    public Builder<T> networkSynchronized(StreamCodec<...> streamCodec) {
        this.streamCodec = streamCodec;
        return this;
    }

    // === 启用编码缓存（适用于极少变化的值）===
    public Builder<T> cacheEncoding() {
        this.cacheEncoding = true;
        return this;
    }

    // === 构建 DataComponentType ===
    public DataComponentType<T> build() {
        // 若未提供 streamCodec，则自动从 codec 派生一个
        StreamCodec<...> actualCodec = Objects.requireNonNullElseGet(
            this.streamCodec,
            () -> ByteBufCodecs.fromCodecWithRegistries(
                Objects.requireNonNull(this.codec, "Missing Codec for component")
            )
        );

        // 若启用缓存，包装 Codec
        Codec<T> cachingCodec = this.cacheEncoding && this.codec != null
            ? DataComponents.ENCODER_CACHE.wrap(this.codec)
            : this.codec;

        return new SimpleType<>(cachingCodec, actualCodec, this.ignoreSwapAnimation);
    }
}
```

### 3.3 原版组件注册示例

[DataComponents.java](minecraft-sources/net/minecraft/core/component/DataComponents.java) 中每个组件的注册模式：

```java
// === 简单整数组件 ===
public static final DataComponentType<Integer> MAX_STACK_SIZE = register(
    "max_stack_size",
    b -> b.persistent(ExtraCodecs.intRange(1, 99))   // 磁盘 Codec
          .networkSynchronized(ByteBufCodecs.VAR_INT) // 网络 Codec
);

// === 带 ignoreSwapAnimation 的组件 ===
public static final DataComponentType<Integer> DAMAGE = register(
    "damage",
    b -> b.persistent(ExtraCodecs.NON_NEGATIVE_INT)
          .ignoreSwapAnimation()                        // 忽略交换动画
          .networkSynchronized(ByteBufCodecs.VAR_INT)
);

// === 标志位（Unit）组件 ===
public static final DataComponentType<Unit> UNBREAKABLE = register(
    "unbreakable",
    b -> b.persistent(Unit.CODEC)
          .networkSynchronized(Unit.STREAM_CODEC)
);

// === 复杂 record 组件 ===
public static final DataComponentType<Tool> TOOL = register(
    "tool",
    b -> b.persistent(Tool.CODEC)
          .networkSynchronized(Tool.STREAM_CODEC)
          .cacheEncoding()                                // 启用编码缓存
);

// === 自定义 NBT 组件 ===
public static final DataComponentType<CustomData> CUSTOM_DATA = register(
    "custom_data",
    b -> b.persistent(CustomData.CODEC)
);

// === 内部辅助注册方法 ===
private static <T> DataComponentType<T> register(String id,
        UnaryOperator<DataComponentType.Builder<T>> builder) {
    return Registry.register(
        BuiltInRegistries.DATA_COMPONENT_TYPE,
        id,
        builder.apply(DataComponentType.builder()).build()
    );
}

// === 引导（在注册表 bootstrap 时调用）===
public static DataComponentType<?> bootstrap(Registry<DataComponentType<?>> registry) {
    return CUSTOM_DATA; // 返回第一个被注册的组件作为代表
}
```

### 3.4 编码缓存（cacheEncoding）机制

`DataComponents` 中的 `ENCODER_CACHE` 是一个大小为 **512** 的编码缓存：

```java
static final EncoderCache ENCODER_CACHE = new EncoderCache(512);
```

**工作原理**：将 `(组件值 → 编码结果)` 缓存起来，当同一组件值需要多次序列化时（如多个相同属性的物品进入同一个网络包），可以直接返回缓存的编码结果，避免重复编码。

**适用场景**：
- 极少变化的值：`Tool`、`Weapon`、`ITEM_NAME`、`CUSTOM_MODEL_DATA`
- 不适合：`DAMAGE`、`CUSTOM_DATA` 等频繁变化的值

原版启用 `cacheEncoding` 的组件共 22 个，包括 `ENCHANTMENTS`, `ATTRIBUTE_MODIFIERS`, `TOOL`, `CUSTOM_NAME`, `POTION_CONTENTS`, `LORE` 等。

---

## 4. DataComponentMap 与原型-补丁模型

### 4.1 DataComponentMap 接口

[DataComponentMap.java](minecraft-sources/net/minecraft/core/component/DataComponentMap.java) 的核心定义（下方代码为逻辑等价的简化形式，省略了 `filter()`、`addValidator()` 等辅助方法）：

```java
public interface DataComponentMap extends Iterable<TypedDataComponent<?>> {

    // 空映射单例
    DataComponentMap EMPTY = new DataComponentMap() { ... };

    // 顶层 Codec：将整个组件映射编解码到 JSON/磁盘
    Codec<DataComponentMap> CODEC = makeCodecFromMap(DataComponentType.VALUE_MAP_CODEC);

    // === 查询 API ===
    <T> @Nullable T get(DataComponentType<? extends T> type);  // 基本查询
    default boolean has(DataComponentType<?> type) { ... }     // 是否存在
    Set<DataComponentType<?>> keySet();                        // 所有组件键

    // === 工具方法 ===
    default Stream<TypedDataComponent<?>> stream() { ... }
    default int size() { ... }
    default boolean isEmpty() { ... }

    // === 复合映射：原型 + 覆盖（用于只读合并两个 Map）===
    static DataComponentMap composite(DataComponentMap prototype,
                                      DataComponentMap overrides) {
        return new DataComponentMap() {
            @Override public <T> @Nullable T get(DataComponentType<? extends T> type) {
                T value = overrides.get(type);
                return value != null ? value : prototype.get(type);
            }
            // keySet() 合并两者的键集
            // ...
        };
    }
}
```

### 4.2 DataComponentMap.Builder —— 构建不可变映射

> 下方代码同样位于 [DataComponentMap.java](minecraft-sources/net/minecraft/core/component/DataComponentMap.java)

```java
public static class Builder {
    private final Reference2ObjectMap<DataComponentType<?>, Object> map;

    public <T> Builder set(DataComponentType<T> type, @Nullable T value) {
        // value == null 时相当于 remove（但原型构建时通常不使用）
        this.map.put(type, value);
        return this;
    }

    public Builder addAll(DataComponentMap map) { ... }

    public DataComponentMap build() {
        if (map.size() < 8) {
            // 小映射：使用简单数组实现的 Reference2ObjectArrayMap
            return new SimpleMap(new Reference2ObjectArrayMap<>(map));
        } else {
            // 大映射：使用哈希表
            return new SimpleMap(new Reference2ObjectOpenHashMap<>(map));
        }
    }
}
```

### 4.3 COMMON_ITEM_COMPONENTS —— 所有物品的"基础原型"

在 [DataComponents.java](minecraft-sources/net/minecraft/core/component/DataComponents.java) 末尾：

```java
public static final DataComponentMap COMMON_ITEM_COMPONENTS =
    DataComponentMap.builder()
        .set(MAX_STACK_SIZE, 64)
        .set(LORE, ItemLore.EMPTY)
        .set(ENCHANTMENTS, ItemEnchantments.EMPTY)
        .set(REPAIR_COST, 0)
        .set(USE_EFFECTS, UseEffects.DEFAULT)           // canSprint=false, interactVibrations=true, speed=0.2F
        .set(ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY)
        .set(RARITY, Rarity.COMMON)
        .set(BREAK_SOUND, SoundEvents.ITEM_BREAK)
        .set(TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT)
        .set(SWING_ANIMATION, SwingAnimation.DEFAULT)
        .build();
```

这个映射是 **所有物品共享的最基础默认组件**，`Item.Properties` 构建时会在此基础上进行覆盖。

### 4.4 PatchedDataComponentMap —— 原型+补丁的实现

[PatchedDataComponentMap.java](minecraft-sources/net/minecraft/core/component/PatchedDataComponentMap.java) 是 `ItemStack` 使用的核心组件容器。

> 🔷 **NeoForge 说明**：`set()` 方法中会调用 `net.neoforged.neoforge.common.CommonHooks.validateComponent()` 进行组件值的合法性校验（原版无此调用）。同时原版 `get()` 实际上通过委托 `DataComponentPatch.getFromPatchAndPrototype()` 完成查询。下方代码为逻辑等价的简化形式，省略了 `ensureMapOwnership()` 写时复制机制与 NeoForge 钩子。

```java
public final class PatchedDataComponentMap implements DataComponentMap {

    // 原型（不可变，通常指向 Item 的默认组件）
    private final DataComponentMap prototype;

    // 补丁：存储与原型的差异
    // Optional.empty() 表示"移除"原型中的组件
    // Optional.of(value) 表示"覆盖"原型中的组件
    private Reference2ObjectMap<DataComponentType<?>, Optional<?>> patch;

    private boolean copyOnWrite;  // 写时复制标志

    // === 构造 ===
    public PatchedDataComponentMap(DataComponentMap prototype) {
        this(prototype, Reference2ObjectMaps.emptyMap(), true);
    }

    // === 核心查询（遵循原型-补丁链）===
    @Override
    public <T> @Nullable T get(DataComponentType<? extends T> type) {
        // 实际源码：return DataComponentPatch.getFromPatchAndPrototype(this.patch, this.prototype, type);
        Optional<?> value = patch.get(type);
        if (value != null) {
            return value.orElse(null);
        }
        return prototype.get(type);
    }

    // === 核心修改（智能压缩）===
    public <T> @Nullable T set(DataComponentType<T> type, @Nullable T value) {
        // 🔷 NeoForge: 此处会先调用 CommonHooks.validateComponent(value) 进行校验
        T defaultValue = prototype.get(type);

        // 关键优化：若新值与原型默认值相同，则从 patch 中删除（压缩补丁）
        if (Objects.equals(value, defaultValue)) {
            Optional<T> removed = (Optional<T>) patch.remove(type);
            return removed != null ? removed.orElse(defaultValue) : defaultValue;
        }

        // 否则，存入 patch
        patch.put(type, Optional.ofNullable(value));
        return defaultValue;
    }

    // === 移除组件（标记为"覆盖为 null"）===
    public <T> @Nullable T remove(DataComponentType<? extends T> type) {
        T defaultValue = prototype.get(type);
        if (defaultValue != null) {
            // 原型中有此组件 → patch 中存入 Optional.empty() 以表示"显式移除"
            patch.put(type, Optional.empty());
        } else {
            // 原型中没有此组件 → patch 中直接删除即可
            patch.remove(type);
        }
        // 返回值：实际源码为 lastValue != null ? lastValue.orElse(null) : defaultValue
        return defaultValue;
    }

    // === 补丁操作 ===
    public void applyPatch(DataComponentPatch patch) { ... }
    public void restorePatch(DataComponentPatch patch) { patch.clear(); patch.putAll(patch); }
    public void clearPatch() { patch.clear(); }

    // === 补丁的大小计算（考虑原型+补丁的组合效果）===
    public int size() {
        int size = prototype.size();
        for (var entry : patch.entrySet()) {
            boolean inPatch = entry.getValue().isPresent();
            boolean inPrototype = prototype.has(entry.getKey());
            if (inPatch != inPrototype) size += inPatch ? 1 : -1;
        }
        return size;
    }

    // === 转换为可序列化的 DataComponentPatch ===
    public DataComponentPatch asPatch() {
        if (this.patch.isEmpty()) return DataComponentPatch.EMPTY;
        return new DataComponentPatch(this.patch);
    }
}
```

### 4.5 原型-补丁模型的内存优势

以一把**未使用的钻石剑**为例：

| 数据形式 | 存储内容 | 内存开销 |
|---------|---------|---------|
| 旧 NBT 系统 | `{Damage:0, RepairedCost:0, Enchantments:[], display:{}}` | 每次存完整副本 |
| 新组件系统 | **patch = {}（空）**, 仅持有 `Item.DIAMOND_SWORD.prototype` 的引用 | O(1) |

**钻石剑在被攻击一次（damage=1）后**：
- patch = `{DAMAGE → Optional.of(1)}`
- 其他 10+ 个组件仍然从原型读取，无需重复存储

---

## 5. DataComponentPatch 序列化与补丁机制

### 5.1 DataComponentPatch 设计

[DataComponentPatch.java](minecraft-sources/net/minecraft/core/component/DataComponentPatch.java) 是原型-补丁模型中 **可序列化** 的补丁部分。

> 🔷 **NeoForge 说明**：`Builder.set()` 方法中同样会调用 `net.neoforged.neoforge.common.CommonHooks.validateComponent()` 进行组件值校验（原版无此调用）。下方代码为逻辑等价的简化形式。

```java
public final class DataComponentPatch {

    public static final DataComponentPatch EMPTY =
        new DataComponentPatch(Reference2ObjectMaps.emptyMap());

    // patch 的核心存储：
    //   Optional.empty()     → 显式"移除"原型组件
    //   Optional.of(value)    → "覆盖"原型组件为此值
    final Reference2ObjectMap<DataComponentType<?>, Optional<?>> map;

    // === 构建器模式 ===
    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private final Reference2ObjectMap<...> map;

        public <T> Builder set(DataComponentType<T> type, T value) {
            // 🔷 NeoForge: 此处会调用 CommonHooks.validateComponent(value)
            map.put(type, Optional.of(value));
            return this;
        }

        public <T> Builder remove(DataComponentType<T> type) {
            map.put(type, Optional.empty());  // 标记为"移除"
            return this;
        }

        public DataComponentPatch build() {
            return map.isEmpty() ? EMPTY : new DataComponentPatch(map);
        }
    }

    // === 带原型查询（模拟应用补丁后的结果）===
    public <T> @Nullable T get(DataComponentGetter prototype,
                               DataComponentType<? extends T> type) {
        Optional<? extends T> value = (Optional<? extends T>) map.get(type);
        return value != null ? value.orElse(null) : prototype.get(type);
    }

    // === 拆分：区分"新增"和"移除"===
    public SplitResult split() {
        DataComponentMap.Builder added = DataComponentMap.builder();
        Set<DataComponentType<?>> removed = Sets.newIdentityHashSet();
        map.forEach((type, optionalValue) -> {
            if (optionalValue.isPresent()) added.setUnchecked(type, optionalValue.get());
            else removed.add(type);
        });
        return new SplitResult(added.build(), removed);
    }
}
```

> 注意：`DataComponentGetter` 的源码位于 [DataComponentGetter.java](minecraft-sources/net/minecraft/core/component/DataComponentGetter.java)，它是一个简单的只读接口，定义了 `get()`、`getOrDefault()`、`has()` 等基本查询方法。

### 5.2 磁盘序列化 Codec

```java
public static final Codec<DataComponentPatch> CODEC =
    
    // 第一步：将 patch 中的键从 DataComponentType<?> 改为字符串
    Codec.<PatchKey, Object>dispatchedMap(
        PatchKey.CODEC,           // 键 Codec："component_id" 或 "!component_id"（!前缀表示移除）
        PatchKey::valueCodec      // 值 Codec：根据键类型动态选择
    )
    
    // 第二步：转换为内部的 Reference2ObjectMap 结构
    .xmap(
        // JSON → Patch：将每个键解析为 PatchKey(type, removed)
        data -> {
            Reference2ObjectMap<...> map = new Reference2ObjectArrayMap<>(data.size());
            for (Entry<PatchKey, ?> entry : data.entrySet()) {
                PatchKey key = entry.getKey();
                if (key.removed()) map.put(key.type(), Optional.empty());
                else map.put(key.type(), Optional.of(entry.getValue()));
            }
            return new DataComponentPatch(map);
        },
        // Patch → JSON：反向展开
        patch -> { ... }
    );

// PatchKey 的 Codec —— 关键点：使用"!"前缀表示"移除"操作
public record PatchKey(DataComponentType<?> type, boolean removed) {
    public static final Codec<PatchKey> CODEC = Codec.STRING
        .flatXmap(string -> {
            boolean removed = string.startsWith("!");
            if (removed) string = string.substring(1);
            Identifier id = Identifier.tryParse(string);
            DataComponentType<?> type =
                BuiltInRegistries.DATA_COMPONENT_TYPE.getValue(id);
            return type.isTransient()
                ? DataResult.error(() -> "'" + id + "' is not a persistent component")
                : DataResult.success(new PatchKey(type, removed));
        }, key -> { ... });
    
    // 动态选择值 Codec
    public Codec<?> valueCodec() {
        return removed ? Codec.EMPTY.codec() : type.codecOrThrow();
    }
}
```

### 5.3 网络序列化 StreamCodec

```java
// 标准网络同步 Codec
public static final StreamCodec<RegistryFriendlyByteBuf, DataComponentPatch> STREAM_CODEC =
    
    new StreamCodec<...>() {
        
        // === 解码（读取）===
        public DataComponentPatch decode(RegistryFriendlyByteBuf input) {
            int positiveCount = input.readVarInt();  // "设置"的组件数
            int negativeCount = input.readVarInt();  // "移除"的组件数
            
            Reference2ObjectMap<...> map = ...;
            
            for (int i = 0; i < positiveCount; i++) {
                DataComponentType<?> type = DataComponentType.STREAM_CODEC.decode(input);
                Object value = type.streamCodec().decode(input);
                map.put(type, Optional.of(value));
            }
            
            for (int i = 0; i < negativeCount; i++) {
                DataComponentType<?> type = DataComponentType.STREAM_CODEC.decode(input);
                map.put(type, Optional.empty());
            }
            
            return new DataComponentPatch(map);
        }
        
        // === 编码（写入）===
        public void encode(RegistryFriendlyByteBuf output, DataComponentPatch patch) {
            // 先统计 positive/negative 数量
            int positive = 0, negative = 0;
            for (var entry : patch.map.entrySet()) {
                if (entry.getValue().isPresent()) positive++;
                else negative++;
            }
            
            output.writeVarInt(positive);
            output.writeVarInt(negative);
            
            // 写"设置"项
            for (var entry : patch.map.entrySet()) {
                if (entry.getValue().isPresent()) {
                    DataComponentType.STREAM_CODEC.encode(output, entry.getKey());
                    // 反射式调用组件的 streamCodec
                    entry.getKey().streamCodec().encode(output, entry.getValue().get());
                }
            }
            
            // 写"移除"项
            for (var entry : patch.map.entrySet()) {
                if (entry.getValue().isEmpty()) {
                    DataComponentType.STREAM_CODEC.encode(output, entry.getKey());
                }
            }
        }
    };
```

---

## 6. DataComponentHolder 接口体系

### 6.1 接口继承关系

**最底层：只读 getter（Vanilla 接口）** — 源码位于 [DataComponentGetter.java](minecraft-sources/net/minecraft/core/component/DataComponentGetter.java)

```java
public interface DataComponentGetter {
    <T> @Nullable T get(DataComponentType<? extends T> type);

    default <T> T getOrDefault(DataComponentType<? extends T> type, T defaultValue) {
        T value = this.get(type);
        return value != null ? value : defaultValue;
    }

    // 🔷 NeoForge 在该接口中额外增加了以下 Supplier 重载版本：
    //   default <T> T get(Supplier<? extends DataComponentType<? extends T>>) { ... }
    //   default <T> T getOrDefault(Supplier<? extends DataComponentType<? extends T>>, T) { ... }
    //   default boolean has(Supplier<? extends DataComponentType<?>>) { ... }
}
```

**扩展接口：支持流式查询和类型过滤（Vanilla 接口）** — 源码位于 [DataComponentHolder.java](minecraft-sources/net/minecraft/core/component/DataComponentHolder.java)

```java
public interface DataComponentHolder extends DataComponentGetter {
    DataComponentMap getComponents();

    @Override
    default <T> @Nullable T get(DataComponentType<? extends T> type) {
        return this.getComponents().get(type);
    }

    // 按 Java 类型过滤（返回所有组件值是该类的实例）
    default <T> Stream<T> getAllOfType(Class<? extends T> valueClass) {
        return this.getComponents()
                   .stream()
                   .map(TypedDataComponent::value)
                   .filter(v -> valueClass.isAssignableFrom(v.getClass()))
                   .map(v -> (T) v);
    }

    default boolean has(DataComponentType<?> type) {
        return this.getComponents().has(type);
    }

    // 🔷 NeoForge 在该接口中额外添加了 `IDataComponentHolderExtension`
    //   （`IMutableDataComponentHolder` 接口扩展，提供 `set()`、`remove()` 等可变操作）
}
```

**🔷 NeoForge 扩展 — 可变接口（NeoForge 增加，Vanilla 中无此独立接口）**

> 在 Vanilla Minecraft 中，"可变能力"是直接由 `ItemStack` 类和 `PatchedDataComponentMap` 类自身提供的方法（即 `set()`、`remove()`、`applyComponents()` 直接定义在类中）。
> NeoForge 将这部分能力抽象为统一的 `IMutableDataComponentHolder` 接口，以方便模组开发者对任意持有组件的对象进行操作。

```java
// 🔷 NeoForge: IMutableDataComponentHolder 接口（NeoForge 扩展，非 Vanilla 接口）
public interface IMutableDataComponentHolder extends DataComponentHolder {
    <T> @Nullable T set(DataComponentType<T> type, @Nullable T value);
    <T> @Nullable T remove(DataComponentType<? extends T> type);
    <T> T update(DataComponentType<T> type, T defaultValue, UnaryOperator<T> operator);
    void applyComponents(DataComponentPatch patch);
}

// 在实际项目中：ItemStack 类通过 NeoForge 的扩展自动实现了此接口
```

### 6.2 ItemStack 与 Item 的实现模式

**Item（物品原型）** 提供只读的默认组件。源码位于 [Item.java](minecraft-sources/net/minecraft/world/item/Item.java)：

```java
// 在 Item 的构造过程中：
public Item(Properties properties) {
    this.components = DataComponentMap.builder()
        .addAll(DataComponents.COMMON_ITEM_COMPONENTS)   // 先加"通用默认值"
        .addAll(properties.componentMap)                  // 再加物品自己的组件
        .build();
}

// 只读访问：
public DataComponentMap components() { return this.components; }
```

**ItemStack（物品实例）** 提供可变的组件访问。源码位于 [ItemStack.java](minecraft-sources/net/minecraft/world/item/ItemStack.java)：

```java
// ItemStack 的底层组件存储
private final PatchedDataComponentMap components;

// 构造时，传入 Item 的默认组件作为 prototype
public ItemStack(Item item, int count) {
    this.item = item;
    this.count = count;
    this.components = new PatchedDataComponentMap(item.components());
}

// 读写 API
public <T> @Nullable T set(DataComponentType<T> type, @Nullable T value) {
    return this.components.set(type, value);
}

public <T> @Nullable T get(DataComponentType<? extends T> type) {
    return this.components.get(type);
}

public DataComponentPatch getComponentsPatch() {
    return this.components.asPatch();
}
```

> 🔷 **NeoForge 说明**：在 NeoForge 环境中，`ItemStack` 额外实现了 `IMutableDataComponentHolder` 接口，因此 `set()`、`remove()`、`update()` 等方法都可通过接口统一调用。

---

## 7. 完整的生命周期流程示例

以一个 **附魔的钻石剑**（`Damage=12, Sharpness=3, Unbreaking=2`）从创建到存档到网络同步的完整流程：

### 7.1 创建阶段

```java
// 1. 获取钻石剑 Item（其 components 包含默认组件：MAX_DAMAGE=1561, MAX_STACK_SIZE=1, TOOL=... ）
Item diamondSword = Items.DIAMOND_SWORD;

// 2. 创建 ItemStack —— PatchedDataComponentMap 以 diamondSword.components() 为原型
ItemStack stack = new ItemStack(diamondSword);
//    此时：prototype = { MAX_STACK_SIZE=1, MAX_DAMAGE=1561, ... }, patch = {}

// 3. 玩家用剑攻击了 12 次 → 耐久损失 12
stack.set(DataComponents.DAMAGE, 12);
//    此时：patch = { DAMAGE → Optional.of(12) }

// 4. 在附魔台上进行附魔
ItemEnchantments.Mutable enchants =
    new ItemEnchantments.Mutable(stack.get(DataComponents.ENCHANTMENTS));
enchants.set(Enchantments.SHARPNESS, 3);
enchants.set(Enchantments.UNBREAKING, 2);
stack.set(DataComponents.ENCHANTMENTS, enchants.toImmutable());
//    此时：patch = { DAMAGE → 12, ENCHANTMENTS → {Sharpness:3, Unbreaking:2} }
//    注意：ENCHANTMENTS 的默认值是 ItemEnchantments.EMPTY（没有附魔）
//    所以"设置为非空值"会被写入 patch
```

### 7.2 存档（持久化到磁盘）

```java
// 将 ItemStack 保存到 NBT
CompoundTag tag = new CompoundTag();
stack.save(registryAccess, tag);

// 内部会发生：
// 1. 调用 components.asPatch() → 得到 DataComponentPatch
//    { DAMAGE: 12, ENCHANTMENTS: [Sharpness:3, Unbreaking:2] }
//    注意：MAX_STACK_SIZE=1、MAX_DAMAGE=1561 等原型中的值不会被存储！
//
// 2. 用 DataComponentPatch.CODEC 将 Patch 编码为 NBT
//    结果：{ "components": { "minecraft:damage": 12,
//                            "minecraft:enchantments": {...} } }
```

### 7.3 从存档加载

```java
// 从 NBT 读取 ItemStack
ItemStack loaded = ItemStack.parse(registryAccess, tag).orElse(ItemStack.EMPTY);

// 内部会发生：
// 1. 创建新的 PatchedDataComponentMap（prototype = diamondSword.components()）
// 2. 用 DataComponentPatch.CODEC 解码 "components" 标签 → Patch
// 3. 调用 applyComponents(patch)：
//    - 设置 DAMAGE = 12
//    - 设置 ENCHANTMENTS = {Sharpness:3, Unbreaking:2}
// 4. 此时的 patch 与保存前完全一致
```

### 7.4 网络同步（服务端 → 客户端）

```java
// 服务端发送物品时：
// 1. 提取 components.asPatch()
// 2. 用 DataComponentPatch.STREAM_CODEC 编码到 ByteBuf
//    - VAR_INT: positive_count = 2 (DAMAGE, ENCHANTMENTS)
//    - VAR_INT: negative_count = 0
//    - [type=DAMAGE, value=12]
//    - [type=ENCHANTMENTS, value=encoded_enchantments]

// 客户端接收：
// 1. 用同样的 STREAM_CODEC 解码得到 Patch
// 2. 客户端创建同类型 Item 的 ItemStack（prototype 相同）
// 3. applyPatch(patch) → 得到与服务端一致的组件状态
```

### 7.5 物品复制（共享原型，独立补丁）

```java
ItemStack copy = stack.copy();

// 此时 copy 拥有：
//   prototype = 同一个 diamondSword.components() 实例（共享！）
//   patch     = stack.patch 的独立副本（互不影响）

copy.set(DataComponents.DAMAGE, 0);  // 修复 copy
// stack.get(DAMAGE) 仍然是 12（互不影响）
```

> **关键要点**：原型 `DataComponentMap` 是共享的、不可变的，在所有同类型 ItemStack 之间共用。只有补丁（差异）是每个 ItemStack 独立的。这就是为什么从 NBT 升级到 DataComponent 系统后，大背包/大箱子场景的内存占用显著降低。
