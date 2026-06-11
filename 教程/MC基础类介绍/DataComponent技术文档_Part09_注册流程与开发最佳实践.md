# DataComponent 数据组件系统 — Part 09：注册流程与开发最佳实践

> **适用版本**: NeoForge 26.1.x / Minecraft 1.21.x  
> **面向读者**: 模组开发者、数据包作者、命令与系统工程师  
> **参考源码位置**: [DataComponents.java](minecraft-sources/net/minecraft/core/component/DataComponents.java)（原版组件注册表入口）、[DataComponentType.java](minecraft-sources/net/minecraft/core/component/DataComponentType.java)（组件类型定义）

---

## 目录

1. [原版组件注册表概览](#1-原版组件注册表概览)
2. [自定义 DataComponentType 的注册](#2-自定义-datacomponenttype-的注册)
3. [自定义值类型的 Codec 与 StreamCodec 编写](#3-自定义值类型的-codec-与-streamcodec-编写)
4. [在 Item 中配置默认组件](#4-在-item-中配置默认组件)
5. [ItemStack 组件的读写 API](#5-itemstack-组件的读写-api)
6. [从 NBT 到 DataComponent 的迁移指南](#6-从-nbt-到-datacomponent-的迁移指南)
7. [数据驱动配置（数据包/JSON）](#7-数据驱动配置数据包json)
8. [性能优化与最佳实践](#8-性能优化与最佳实践)
9. [常见问题排查与调试技巧](#9-常见问题排查与调试技巧)
10. [组件设计原则与模式](#10-组件设计原则与模式)
11. [完整项目示例：自定义模组的组件体系](#11-完整项目示例自定义模组的组件体系)

---

## 1. 原版组件注册表概览

### 1.1 注册表入口

在原版代码中，**所有 `DataComponentType`** 都注册在同一个注册表（`BuiltInRegistries.DATA_COMPONENT_TYPE`）中。这个注册表在游戏启动时被加载，所有组件在 `DataComponents` 类中被统一声明和构建。

```java
// net.minecraft.core.component.DataComponents
public final class DataComponents {
    private DataComponents() {}

    // ==== 静态注册方法 ====
    private static <T> DataComponentType<T> register(
            String id,
            UnaryOperator<DataComponentType.Builder<T>> builderOperator) {
        Builder<T> builder = DataComponentType.builder();
        return Registry.register(
            BuiltInRegistries.DATA_COMPONENT_TYPE,
            id,
            builderOperator.apply(builder).build()
        );
    }

    // ==== 组件常量示例 ====
    public static final DataComponentType<Integer> MAX_STACK_SIZE = register(
        "max_stack_size",
        b -> b.persistent(ExtraCodecs.intRange(1, 99))
              .networkSynchronized(ByteBufCodecs.VAR_INT)
    );

    public static final DataComponentType<Integer> MAX_DAMAGE = register(
        "max_damage",
        b -> b.persistent(ExtraCodecs.POSITIVE_INT)
              .networkSynchronized(ByteBufCodecs.VAR_INT)
    );

    // ... 共约 72 个组件

    public static DataComponentType<?> bootstrap(Registry<DataComponentType<?>> registry) {
        return CUSTOM_DATA; // 触发类加载
    }
}
```

### 1.2 组件 ID 规范

- 原版组件使用 `snake_case`（如 `minecraft:max_stack_size`）
- 模组组件应使用命名空间前缀：`mymod:my_component`
- 组件 ID 在注册表中必须**唯一**

### 1.3 原版组件分类（按功能）

**基础属性（4）**：`max_stack_size`, `max_damage`, `damage`, `rarity`

**附魔（3）**：`enchantments`, `stored_enchantments`, `repair_cost`

**工具/武器（2）**：`tool`, `weapon`

**属性修饰器（1）**：`attribute_modifiers`

**文本/显示（7）**：`item_name`, `custom_name`, `item_model`, `lore`, `tooltip_style`, `tooltip_display`, `enchantment_glint_override`

**食物/消耗（7）**：`food`, `consumable`, `use_remainder`, `consumable_listener`, `use_cooldown`, `use_effects`, `consumables`

**战斗防御（3）**：`damage_resistant`, `death_protection`, `blocks_attacks`

**装备系统（2）**：`equippable`, `enchantable`

**自定义/持久（2）**：`custom_data`, `custom_model_data`

**容器物品（3）**：`container`, `container_loot`, `lock`

**特殊物品（13+）**：`charged_projectiles`, `fireworks`, `potion_contents`, `suspicious_stew_effects`, `written_book_content`, `writable_book_content`, `map_id`, `map_color`, `map_decorations`, `lodestone_tracker`, `jukebox_playable`, `instrument` 等

**方块/实体（7）**：`block_entity_data`, `entity_data`, `bucket_entity_data`, `block_state`, `bees`, `debug_stick_state`, `pot_decorations`

**标志位（5）**：`unbreakable`, `fire_resistant`, `creative_slot_lock`, `can_place_on`, `can_break`

**装饰/外观（4）**：`dyed_color`, `trim`, `base_color`, `banner_patterns`

**其他**：`break_sound`, `swing_action`, `swing_animation`, `use_animation`, `use_duration`, `repairable`, `note_block_sound`, `ominous_bottle_amplifier` 等

---

## 2. 自定义 DataComponentType 的注册

### 2.1 最简单的组件：标志位 Unit

**适用场景**：标记物品具有某种布尔特性（如"防火"、"不可破坏"）。

```java
// 在 Mod 主类或注册类中
public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENT_TYPES =
    DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, "mymod");

public static final Supplier<DataComponentType<Unit>> MAGIC_BOOST =
    DATA_COMPONENT_TYPES.register("magic_boost", () ->
        DataComponentType.<Unit>builder()
            .persistent(Unit.CODEC)               // 持久化：保存到磁盘
            .networkSynchronized(Unit.STREAM_CODEC) // 网络同步
            .cacheEncoding()                      // 编码缓存（频繁序列化时优化）
            .build()
    );

// 注册到 Mod 事件总线（NeoForge）
public MyMod() {
    DATA_COMPONENT_TYPES.register(FJavaModLoadingContext.get().getModEventBus());
}
```

**使用**：
```java
// 在物品属性中设置默认值
new Item.Properties()
    .component(MOD_DATA_COMPONENTS.MAGIC_BOOST.get(), Unit.INSTANCE);

// 动态设置
stack.set(MOD_DATA_COMPONENTS.MAGIC_BOOST.get(), Unit.INSTANCE);

// 检查是否存在
if (stack.has(MOD_DATA_COMPONENTS.MAGIC_BOOST.get())) {
    applyMagicBoost(player, stack);
}
```

### 2.2 简单值组件：Integer / Float

**适用场景**：简单数值属性（如"经验加成"、"伤害加成"）。

```java
// 注册
public static final Supplier<DataComponentType<Integer>> EXPERIENCE_BONUS =
    DATA_COMPONENT_TYPES.register("experience_bonus", () ->
        DataComponentType.<Integer>builder()
            .persistent(ExtraCodecs.NON_NEGATIVE_INT)    // 0 ~ Integer.MAX_VALUE
            .networkSynchronized(ByteBufCodecs.VAR_INT)
            .build()
    );

public static final Supplier<DataComponentType<Float>> SPEED_MULTIPLIER =
    DATA_COMPONENT_TYPES.register("speed_multiplier", () ->
        DataComponentType.<Float>builder()
            .persistent(Codec.floatRange(0.1F, 10.0F))    // 0.1 ~ 10.0
            .networkSynchronized(ByteBufCodecs.FLOAT)
            .build()
    );
```

**使用**：
```java
// 获取并使用默认值
int xpBonus = stack.getOrDefault(MOD_COMPONENTS.EXPERIENCE_BONUS.get(), 0);
if (xpBonus > 0) {
    player.giveExperiencePoints(xpBonus);
}

// 动态修改
stack.set(MOD_COMPONENTS.SPEED_MULTIPLIER.get(), 2.5F);
```

### 2.3 复杂 Record 组件

**步骤 1**：定义 record 值类型
```java
public record AmmoData(
    Identifier ammoType,        // 弹药物品的 Identifier
    int damage,                 // 每发弹药的伤害
    int capacity,               // 弹夹容量
    float reloadTimeSeconds     // 换弹时间（秒）
) {
    // Codec：磁盘/JSON 序列化
    public static final Codec<AmmoData> CODEC = RecordCodecBuilder.create(
        i -> i.group(
            Identifier.CODEC.fieldOf("ammo_type").forGetter(AmmoData::ammoType),
            ExtraCodecs.POSITIVE_INT.fieldOf("damage").forGetter(AmmoData::damage),
            ExtraCodecs.POSITIVE_INT.fieldOf("capacity").forGetter(AmmoData::capacity),
            Codec.FLOAT.fieldOf("reload_time_seconds").forGetter(AmmoData::reloadTimeSeconds)
        ).apply(i, AmmoData::new)
    );

    // StreamCodec：网络同步
    public static final StreamCodec<RegistryFriendlyByteBuf, AmmoData> STREAM_CODEC =
        StreamCodec.composite(
            Identifier.STREAM_CODEC, AmmoData::ammoType,
            ByteBufCodecs.VAR_INT, AmmoData::damage,
            ByteBufCodecs.VAR_INT, AmmoData::capacity,
            ByteBufCodecs.FLOAT, AmmoData::reloadTimeSeconds,
            AmmoData::new
        );
}
```

**步骤 2**：注册 DataComponentType
```java
public static final Supplier<DataComponentType<AmmoData>> AMMO_DATA =
    DATA_COMPONENT_TYPES.register("ammo_data", () ->
        DataComponentType.<AmmoData>builder()
            .persistent(AmmoData.CODEC)
            .networkSynchronized(AmmoData.STREAM_CODEC)
            .cacheEncoding()
            .build()
    );
```

**步骤 3**：在物品/ItemStack 中使用
```java
public static final Item CUSTOM_RIFLE = new CustomRifleItem(new Item.Properties()
    .component(MOD_COMPONENTS.AMMO_DATA.get(),
        new AmmoData(
            Identifier.of("mymod", "iron_bullet"),
            8, 30, 2.5F
        )
    )
    .component(DataComponents.MAX_STACK_SIZE, 1)
    .component(DataComponents.MAX_DAMAGE, 500)
);
```

### 2.4 自定义 CompoundTag 组件

**适用场景**：需要存储复杂、动态的 NBT 数据。

```java
// 使用原版的 CustomData 模式（推荐）
public static final Supplier<DataComponentType<CustomData>> WEAPON_CONFIG =
    DATA_COMPONENT_TYPES.register("weapon_config", () ->
        DataComponentType.<CustomData>builder()
            .persistent(CustomData.CODEC)
            .cacheEncoding()
            .build()
    );

// 写入
CompoundTag config = new CompoundTag();
config.putFloat("recoil", 0.5F);
config.putInt("fire_rate_ticks", 4);
config.putBoolean("full_auto", true);
stack.set(MOD_COMPONENTS.WEAPON_CONFIG.get(), CustomData.of(config));

// 读取
CustomData data = stack.getOrDefault(MOD_COMPONENTS.WEAPON_CONFIG.get(),
    CustomData.EMPTY);
CompoundTag tag = data.copyTag();
float recoil = tag.getFloat("recoil");
```

> **提示**：虽然自由格式 NBT 很灵活，但**推荐优先使用强类型 record**。强类型提供自动校验、JSON 支持、更好的性能与编译期安全。

### 2.5 瞬态组件（仅内存，不落盘）

**适用场景**：仅在当前游戏会话内有效的临时状态。

```java
public static final Supplier<DataComponentType<Integer>> CURRENT_CHARGE =
    DATA_COMPONENT_TYPES.register("current_charge", () ->
        DataComponentType.<Integer>builder()
            // 注意：没有 .persistent() → 不会保存到磁盘
            .networkSynchronized(ByteBufCodecs.VAR_INT)
            .ignoreSwapAnimation()
            .build()
    );
```

---

## 3. 自定义值类型的 Codec 与 StreamCodec 编写

### 3.1 Codec 是什么？

`Codec<T>` 是 Minecraft 的 JSON/NBT ↔ 对象双向编解码器。与普通 NBT 读写的**关键区别**：
- Codec 是**声明式**的：定义一次，自动处理编码和解码
- Codec 支持**错误累积**：报告所有字段错误
- Codec 自动处理**类型安全**：编译期可检查正确性

### 3.2 常见 Codec 模式

**简单类型**（直接使用原版 Codec）：
```java
Codec.INT, Codec.LONG, Codec.FLOAT, Codec.DOUBLE, Codec.BOOL, Codec.STRING
ExtraCodecs.POSITIVE_INT, ExtraCodecs.NON_NEGATIVE_INT
ExtraCodecs.intRange(1, 99)
Identifier.CODEC
ComponentSerialization.CODEC
```

**List / Map**：
```java
Codec.list(MobEffectInstance.CODEC)      // List<MobEffectInstance>
Codec.STRING.listOf()                     // List<String>
Codec.unboundedMap(Codec.STRING, Codec.INT) // Map<String, Integer>
```

**枚举（StringRepresentable）**：
```java
public enum WeaponType implements StringRepresentable {
    RIFLE, SHOTGUN, PISTOL;
    public String getSerializedName() { return name().toLowerCase(); }
}
Codec<WeaponType> TYPE_CODEC = StringRepresentable.fromEnum(WeaponType::values);
```

**Record（最常用）**：
```java
public record WeaponStats(int damage, float fireRate, int magazineSize) {
    public static final Codec<WeaponStats> CODEC = RecordCodecBuilder.create(
        i -> i.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("damage").forGetter(WeaponStats::damage),
            Codec.FLOAT.fieldOf("fire_rate").forGetter(WeaponStats::fireRate),
            ExtraCodecs.POSITIVE_INT
                .optionalFieldOf("magazine_size", 30)  // 带默认值
                .forGetter(WeaponStats::magazineSize)
        ).apply(i, WeaponStats::new)
    );
}
```

**带 Optional 字段的 Record**：
```java
public record MaybeEnchanted(int damage, Optional<Integer> enchantLevel) {
    public static final Codec<MaybeEnchanted> CODEC = RecordCodecBuilder.create(
        i -> i.group(
            Codec.INT.fieldOf("damage").forGetter(MaybeEnchanted::damage),
            Codec.INT.optionalFieldOf("enchant_level")
                .forGetter(MaybeEnchanted::enchantLevel)
        ).apply(i, MaybeEnchanted::new)
    );
}
```

**注册项引用（Holder）**：
```java
public record MagicEnchant(Holder<Enchantment> ench, int level) {
    public static final Codec<MagicEnchant> CODEC = RecordCodecBuilder.create(
        i -> i.group(
            Enchantment.CODEC.fieldOf("enchantment").forGetter(MagicEnchant::ench),
            Codec.INT.fieldOf("level").forGetter(MagicEnchant::level)
        ).apply(i, MagicEnchant::new)
    );
}
```

### 3.3 StreamCodec 模式

```java
// 简单类型
ByteBufCodecs.VAR_INT, ByteBufCodecs.VAR_LONG, ByteBufCodecs.FLOAT
ByteBufCodecs.BOOL, ByteBufCodecs.STRING_UTF8
Identifier.STREAM_CODEC, Unit.STREAM_CODEC

// 组合 Record
public record WeaponStats(int damage, float fireRate, int magazineSize) {
    public static final StreamCodec<RegistryFriendlyByteBuf, WeaponStats>
            STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, WeaponStats::damage,
        ByteBufCodecs.FLOAT, WeaponStats::fireRate,
        ByteBufCodecs.VAR_INT, WeaponStats::magazineSize,
        WeaponStats::new
    );
}

// List
ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list())
```

---

## 4. 在 Item 中配置默认组件

### 4.1 Item.Properties 的 component() 方法

```java
public static final Item MAGIC_WAND = new MagicWandItem(
    new Item.Properties()
        // 基础属性
        .component(DataComponents.MAX_STACK_SIZE, 1)
        .component(DataComponents.MAX_DAMAGE, 250)
        .component(DataComponents.RARITY, Rarity.RARE)

        // 武器/工具
        .component(DataComponents.WEAPON, new Weapon(6, 0.0F))
        .component(DataComponents.ATTRIBUTE_MODIFIERS,
            ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE,
                     new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID,
                         5.0, AttributeModifier.Operation.ADD_VALUE),
                     EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED,
                     new AttributeModifier(Item.BASE_ATTACK_SPEED_ID,
                         -2.0, AttributeModifier.Operation.ADD_VALUE),
                     EquipmentSlotGroup.MAINHAND)
                .build()
        )

        // 显示
        .component(DataComponents.CUSTOM_NAME,
            Component.literal("魔杖").withStyle(ChatFormatting.LIGHT_PURPLE))
        .component(DataComponents.ITEM_MODEL,
            Identifier.of("mymod", "item/magic_wand"))
        .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)

        // 自定义组件
        .component(MOD_COMPONENTS.MANA_COST.get(), 15)
);
```

### 4.2 完整的 Item 子类示例

```java
public class MagicWandItem extends Item {
    public MagicWandItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player,
                                                   InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        // 读取组件值
        Integer manaCost = stack.get(MOD_COMPONENTS.MANA_COST.get());
        Element element = stack.get(MOD_COMPONENTS.ELEMENT.get());

        if (manaCost != null && element != null && consumeMana(player, manaCost)) {
            spawnMagicProjectile(level, player, element);
            stack.hurtAndBreak(1, player, hand);
        }

        return InteractionResultHolder.success(stack);
    }
}
```

### 4.3 为已有物品动态添加组件（事件）

```java
@Mod.EventBusSubscriber(modid = "mymod", bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ComponentModifiers {
    @SubscribeEvent
    public static void onItemBuild(ItemBuilderEvent event) {
        if (event.getItem() instanceof TieredItem tiered
            && tiered.getTier() == Tiers.DIAMOND) {
            event.getProperties()
                .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)
                .component(MOD_COMPONENTS.MAGIC_AFFINITY.get(), 1.5F);
        }
    }
}
```

---

## 5. ItemStack 组件的读写 API

### 5.1 核心操作方法

```java
// ==== 读取 ====
ItemEnchantments enchants = stack.get(DataComponents.ENCHANTMENTS);
Integer maxDamage = stack.getOrDefault(DataComponents.MAX_DAMAGE, 0);
boolean isUnbreakable = stack.has(DataComponents.UNBREAKABLE);

// 访问物品原型（Item 默认组件）
DataComponentMap itemDefaults = stack.getItem().components();
Integer baseStackSize = itemDefaults.get(DataComponents.MAX_STACK_SIZE);

// ==== 写入 ====
stack.set(DataComponents.DAMAGE, 127);
stack.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
stack.remove(DataComponents.CUSTOM_NAME);  // 移除组件

// 更新式写入（读取-修改-保存）
stack.update(DataComponents.DAMAGE, 0, old -> old + 1);

// 批量应用补丁（从网络/NBT 接收）
DataComponentPatch patch = ...;
stack.applyComponents(patch);

// ==== 序列化 ====
DataComponentPatch savedPatch = stack.getComponentsPatch();
CompoundTag tag = DataComponentPatch.CODEC
    .encodeStart(NbtOps.INSTANCE, savedPatch)
    .result().orElseThrow();
```

### 5.2 可变助手类模式

```java
// 对不可变 record 的常见模式（参考 ItemEnchantments.Mutable）
ItemEnchantments.Mutable enchants =
    new ItemEnchantments.Mutable(
        stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY)
    );
enchants.set(Enchantments.SHARPNESS, 3);
enchants.set(Enchantments.UNBREAKING, 2);
stack.set(DataComponents.ENCHANTMENTS, enchants.toImmutable());
```

---

## 6. 从 NBT 到 DataComponent 的迁移指南

### 6.1 旧代码 vs 新代码对比

**❌ 旧方式（1.20.x 及更早）**：
```java
// 写入 NBT
CompoundTag nbt = new CompoundTag();
nbt.putInt("MyModDamage", 127);
stack.setTag(nbt);

// 读取 NBT
if (stack.hasTag()) {
    int damage = stack.getTag().getInt("MyModDamage");
}

// 检查标志
if (stack.getTag() != null && stack.getTag().getBoolean("MyModActive")) { ... }
```

**✅ 新方式（1.21+）**：
```java
// 注册组件（一次）
public static Supplier<DataComponentType<MyModData>> MY_MOD_DATA = ...;

// 写入
stack.set(MOD_COMPONENTS.MY_MOD_DATA.get(),
    new MyModData(127, 2.5F, new MyModEffect("fire", 100)));

// 读取（强类型）
MyModData data = stack.get(MOD_COMPONENTS.MY_MOD_DATA.get());
```

### 6.2 迁移策略

| 旧 NBT 标签类型 | 推荐新组件类型 |
|---------------|---------------|
| 布尔标志 `{Flag: 1b}` | `Unit` 标志位组件 |
| 简单数值 `{Damage: 127}` | `Integer` / `Float` |
| 枚举/字符串 `{Mode: "auto"}` | 枚举 + `StringRepresentable.CODEC` |
| 复合对象 `{Stats:{hp:100}}` | 自定义 record + Codec |
| 列表 `{Ench:[{id:"...", lvl:3}]}` | `List<RecordType>` |
| 自由 NBT `{Custom:{...}}` | `CustomData` 组件 |

### 6.3 命令语法变化

**旧语法**：
```mcfunction
give @p diamond_sword{Damage:127, display:{Name:'{"text":"神器"}'}} 1
```

**新语法（1.21+）**：
```mcfunction
give @p diamond_sword[minecraft:damage=127,
    minecraft:custom_name='{"text":"神器"}'] 1
```

---

## 7. 数据驱动配置（数据包/JSON）

### 7.1 物品 JSON 中的组件声明

```jsonc
// data/mymod/item/ender_blade.json
{
    "components": {
        "minecraft:max_stack_size": 1,
        "minecraft:max_damage": 3000,
        "minecraft:rarity": "epic",
        "minecraft:weapon": {
            "item_damage_per_attack": 12,
            "disable_blocking_for_seconds": 1.5
        },
        "minecraft:attribute_modifiers": [
            {
                "type": "minecraft:attack_damage",
                "amount": 11.0,
                "operation": "add_value",
                "slot": "mainhand",
                "id": "minecraft:base_attack_damage"
            }
        ],
        "minecraft:custom_name": {
            "text": "终焉之刃",
            "color": "dark_purple",
            "bold": true
        },
        "mymod:mana_cost": 30,
        "mymod:element": "ender"
    }
}
```

> **提示**：通过数据包修改组件值，**无需重新编译模组**即可进行平衡性调整。

---

## 8. 性能优化与最佳实践

### 8.1 cacheEncoding 的使用时机

**✅ 启用**：值不频繁变化的组件（`MAX_DAMAGE`、`ITEM_NAME`、`POTION_CONTENTS`）
**❌ 禁用**：频繁变化的动态值（`DAMAGE`、`CUSTOM_DATA`）

### 8.2 原型-补丁的内存优势

**核心原则**：
- 把**所有物品共享**的值放入 `Item.Properties`（通过 `.component()` 设置） → 成为原型
- 把**实例独有**的值在运行时通过 `ItemStack.set()` 设置 → 成为补丁

### 8.3 避免频繁创建 ItemStack

```java
// ❌ 错误：每次使用都创建新对象
public void renderItem() {
    ItemStack tempStack = new ItemStack(MY_ITEM.get());
    tempStack.set(COMPONENT_A, valueA);  // 每次都分配内存
    render(tempStack);
}

// ✅ 正确：缓存 ItemStack
private static final ItemStack TEMPLATE;
static {
    TEMPLATE = new ItemStack(MY_ITEM.get());
    TEMPLATE.set(COMPONENT_A, valueA);
}

public void renderItem() {
    render(TEMPLATE.copy());  // copy() 是浅拷贝 + 共享原型
}
```

### 8.4 组件访问的性能

| 操作 | 时间复杂度 |
|-----|-----------|
| `get(component)` | **O(1)** |
| `set(component)` | **O(1)** |
| `has(component)` | **O(1)** |
| `update(component)` | **O(1 + O(1))** |

> **结论**：组件系统的读写访问都是常数级，性能优异。**不要为了性能优化牺牲代码清晰性**。

---

## 9. 常见问题排查与调试技巧

### 9.1 组件值被"神秘地"重置

**可能原因**：
1. 物品被重新实例化（如从容器取出/放入）
2. 原型中已有默认值（检查 `item.components()`）
3. 其他系统（`hurtAndBreak`、`shrink`）替换了 ItemStack

**调试方法**：
```java
// 手动测试 Codec
MyComponent value = new MyComponent("test", 42);
DataResult<Tag> result = MyComponent.CODEC.encodeStart(
    NbtOps.INSTANCE, value);
System.out.println("Encoded: " + result.result());

// 检查是否 persistent
System.out.println("Is persistent: " + !MY_COMPONENT.get().isTransient());
```

### 9.2 客户端/服务端不同步

**可能原因**：
- 忘了调用 `.networkSynchronized(streamCodec)`
- Codec 与 StreamCodec 使用了不同的字段顺序

**调试**：确认两个方向都能正确编码/解码。

### 9.3 调试小工具：组件 Dumper

```java
public static void dumpComponents(ItemStack stack) {
    System.out.println("=== Components of " + stack + " ===");
    DataComponentPatch patch = stack.getComponentsPatch();
    patch.entrySet().forEach(entry -> {
        String id = BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(entry.getKey()).toString();
        System.out.println("  " + id + " = " + entry.getValue());
    });
}
```

---

## 10. 组件设计原则与模式

### 10.1 何时应该用组件

**应该使用组件**：
- 数据是"物品的属性"（耐久、附魔、名称）
- 需要持久化到磁盘、网络同步
- 需要与原版系统（铁砧、附魔、容器）交互

**不应该使用组件**：
- 仅在客户端运行时需要的临时状态（使用 Capability）
- 每个玩家/实体独有、不与物品绑定的数据

### 10.2 单一职责原则

**✅ 好**：每个组件做一件事
```java
MAGIC_DAMAGE       // 魔法伤害值
MAGIC_ELEMENT      // 元素类型
MAGIC_COOLDOWN     // 冷却时间
```

**❌ 差**：一个巨型组件包含所有内容
```java
MAGIC_WEAPON_STATE { damage, element, cooldown, charges, owner, target, ... }
```

### 10.3 组合优于继承

原版的 `SwordItem` 没有继承"可附魔"、"可命名"等特性。这些特性由 `ENCHANTMENTS`、`CUSTOM_NAME` 等组件提供。**任何物品都可以通过设置组件获得能力**，无需修改类继承树。

### 10.4 不可变性优先

**规则**：组件值应为不可变类型（record、immutable collections）

**原因**：
1. `DataComponentMap` 可能在多个 ItemStack 间共享（原型被共享）
2. 可变对象可能导致"修改一个物品影响多个物品"的 bug
3. 不可变对象天然线程安全

**推荐的修改模式**：使用 Mutable 助手类
```java
public record MagicStats(int manaCost, float power) {
    public static final class Mutable {
        private int manaCost;
        private float power;
        public Mutable(MagicStats base) { ... }
        public Mutable setManaCost(int cost) { this.manaCost = cost; return this; }
        public Mutable boostPower(float bonus) { this.power += bonus; return this; }
        public MagicStats toImmutable() { return new MagicStats(manaCost, power); }
    }
}
```

---

## 11. 完整项目示例：自定义模组的组件体系

### 11.1 文件结构

```
src/main/java/com/example/mymod/
├── MyMod.java                     # 主类 + 组件注册
├── component/
│   ├── ModDataComponents.java     # DataComponentType 声明
│   ├── MagicStats.java           # 魔法属性（record）
│   └── Element.java              # 元素类型（enum）
└── item/
    ├── MagicWandItem.java        # 魔杖物品类
    └── ModItems.java             # 物品注册
```

### 11.2 ModDataComponents.java

```java
package com.example.mymod.component;

import com.example.mymod.MyMod;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.ExtraCodecs;
import com.mojang.serialization.Codec;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.minecraft.core.registries.Registries;
import java.util.function.Supplier;

public class ModDataComponents {
    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENT_TYPES =
        DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, MyMod.MODID);

    // 整数：法力消耗
    public static final Supplier<DataComponentType<Integer>> MANA_COST =
        DATA_COMPONENT_TYPES.register("mana_cost", () ->
            DataComponentType.<Integer>builder()
                .persistent(ExtraCodecs.POSITIVE_INT)
                .networkSynchronized(ByteBufCodecs.VAR_INT)
                .cacheEncoding()
                .build()
        );

    // 枚举：元素
    public static final Supplier<DataComponentType<Element>> ELEMENT =
        DATA_COMPONENT_TYPES.register("element", () ->
            DataComponentType.<Element>builder()
                .persistent(Element.CODEC)
                .networkSynchronized(Element.STREAM_CODEC)
                .cacheEncoding()
                .build()
        );

    // Record：魔法属性
    public static final Supplier<DataComponentType<MagicStats>> MAGIC_STATS =
        DATA_COMPONENT_TYPES.register("magic_stats", () ->
            DataComponentType.<MagicStats>builder()
                .persistent(MagicStats.CODEC)
                .networkSynchronized(MagicStats.STREAM_CODEC)
                .cacheEncoding()
                .build()
        );

    // Unit：可充能标志
    public static final Supplier<DataComponentType<net.minecraft.world.item.component.Unit>>
            RECHARGEABLE = DATA_COMPONENT_TYPES.register("rechargeable", () ->
        DataComponentType.<net.minecraft.world.item.component.Unit>builder()
            .persistent(net.minecraft.world.item.component.Unit.CODEC)
            .networkSynchronized(net.minecraft.world.item.component.Unit.STREAM_CODEC)
            .build()
    );

    // CustomData：自由配置数据
    public static final Supplier<DataComponentType<CustomData>> WEAPON_CONFIG =
        DATA_COMPONENT_TYPES.register("weapon_config", () ->
            DataComponentType.<CustomData>builder()
                .persistent(CustomData.CODEC)
                .cacheEncoding()
                .build()
        );
}
```

### 11.3 Element.java

```java
package com.example.mymod.component;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

public enum Element implements StringRepresentable {
    FIRE("fire", 1.0F),
    ICE("ice", 0.8F),
    LIGHTNING("lightning", 1.2F),
    ENDER("ender", 0.9F);

    private final String name;
    private final float baseMultiplier;

    Element(String name, float baseMultiplier) {
        this.name = name;
        this.baseMultiplier = baseMultiplier;
    }

    public float getBaseMultiplier() { return baseMultiplier; }

    @Override
    public String getSerializedName() { return this.name; }

    public static final Codec<Element> CODEC =
        StringRepresentable.fromEnum(Element::values);
    public static final StreamCodec<ByteBuf, Element> STREAM_CODEC =
        StreamCodec.of((buf, val) -> buf.writeEnumConstant(val), ByteBuf::readEnumConstant);
}
```

### 11.4 MagicStats.java

```java
package com.example.mymod.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record MagicStats(int manaCost, float power, float cooldownSeconds, int maxCharges) {
    public static final Codec<MagicStats> CODEC = RecordCodecBuilder.create(
        i -> i.group(
            Codec.INT.fieldOf("mana_cost").forGetter(MagicStats::manaCost),
            Codec.FLOAT.fieldOf("power").forGetter(MagicStats::power),
            Codec.FLOAT.fieldOf("cooldown_seconds").forGetter(MagicStats::cooldownSeconds),
            Codec.INT.fieldOf("max_charges").forGetter(MagicStats::maxCharges)
        ).apply(i, MagicStats::new)
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, MagicStats> STREAM_CODEC =
        StreamCodec.composite(
            ByteBufCodecs.VAR_INT, MagicStats::manaCost,
            ByteBufCodecs.FLOAT, MagicStats::power,
            ByteBufCodecs.FLOAT, MagicStats::cooldownSeconds,
            ByteBufCodecs.VAR_INT, MagicStats::maxCharges,
            MagicStats::new
        );

    // Mutable 助手类
    public static final class Mutable {
        private int manaCost;
        private float power;
        private float cooldownSeconds;
        private int maxCharges;

        public Mutable(MagicStats base) {
            this.manaCost = base.manaCost;
            this.power = base.power;
            this.cooldownSeconds = base.cooldownSeconds;
            this.maxCharges = base.maxCharges;
        }

        public Mutable boostPower(float amount) { this.power += amount; return this; }
        public Mutable reduceCooldown(float amount) {
            this.cooldownSeconds = Math.max(0, this.cooldownSeconds - amount);
            return this;
        }
        public MagicStats toImmutable() {
            return new MagicStats(manaCost, power, cooldownSeconds, maxCharges);
        }
    }
}
```

### 11.5 ModItems.java

```java
package com.example.mymod.item;

import com.example.mymod.MyMod;
import com.example.mymod.component.*;
import net.minecraft.world.item.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.component.*;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.minecraft.resources.Identifier;
import java.util.List;
import java.util.function.Supplier;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
        DeferredRegister.create(Registries.ITEM, MyMod.MODID);

    // 基础魔杖
    public static final Supplier<Item> MAGIC_WAND = ITEMS.register("magic_wand", () ->
        new MagicWandItem(new Item.Properties()
            .component(DataComponents.MAX_STACK_SIZE, 1)
            .component(DataComponents.MAX_DAMAGE, 500)
            .component(DataComponents.RARITY, Rarity.RARE)
            .component(DataComponents.WEAPON, new Weapon(4, 0.0F))
            .component(ModDataComponents.MANA_COST.get(), 15)
            .component(ModDataComponents.ELEMENT.get(), Element.FIRE)
            .component(ModDataComponents.MAGIC_STATS.get(),
                new MagicStats(15, 2.5F, 1.0F, 100))
            .component(ModDataComponents.RECHARGEABLE.get(),
                net.minecraft.world.item.component.Unit.INSTANCE)
            .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)
            .component(DataComponents.LORE, new ItemLore(List.of(
                Component.literal("燃烧的魔力赋予此杖强大的力量")
                    .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC)
            )))
        )
    );

    // 终焉之刃（示例 2）
    public static final Supplier<Item> ENDER_BLADE = ITEMS.register("ender_blade", () ->
        new Item(new Item.Properties()
            .component(DataComponents.MAX_STACK_SIZE, 1)
            .component(DataComponents.MAX_DAMAGE, 3000)
            .component(DataComponents.RARITY, Rarity.EPIC)
            .component(DataComponents.WEAPON, new Weapon(12, 1.5F))
            .component(ModDataComponents.MANA_COST.get(), 30)
            .component(ModDataComponents.ELEMENT.get(), Element.ENDER)
            .component(ModDataComponents.MAGIC_STATS.get(),
                new MagicStats(30, 5.0F, 0.5F, 500))
            .component(DataComponents.UNBREAKABLE,
                net.minecraft.world.item.component.Unit.INSTANCE)
            .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)
        )
    );
}
```

### 11.6 注册到 Mod 主类

```java
package com.example.mymod;

import com.example.mymod.component.ModDataComponents;
import com.example.mymod.item.ModItems;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.javafmlmod.FJavaModLoadingContext;

@Mod(MyMod.MODID)
public class MyMod {
    public static final String MODID = "mymod";

    public MyMod() {
        IEventBus bus = FJavaModLoadingContext.get().getModEventBus();
        // 注册组件
        ModDataComponents.DATA_COMPONENT_TYPES.register(bus);
        // 注册物品
        ModItems.ITEMS.register(bus);
    }
}
```

---

## 结语

DataComponent 系统是 Minecraft 1.21 最具变革性的架构改进。它将物品的"数据"与"行为"彻底解耦，通过统一的类型化组件接口，替代了传统的自由 NBT 标签。

掌握组件系统后，你将能够：
- 设计**更健壮、更易维护**的物品系统
- 通过**数据包/JSON** 驱动物品行为，实现动态平衡
- 与**原版机制**无缝集成（铁砧、附魔、容器、命令）
- 利用**原型-补丁**模式大幅降低内存占用
- 通过**不可变 record** 消除并发 bug

祝你在模组开发之旅中创造出优秀的作品！✦
