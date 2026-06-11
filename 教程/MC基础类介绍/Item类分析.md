# Minecraft Item 类深度分析

## 一、类定义与继承体系

### 1.1 类签名

```java
public class Item implements ItemLike, FeatureElement, net.neoforged.neoforge.common.extensions.IItemExtension
```

`Item` 类是 Minecraft 中所有物品的基类，位于 `net.minecraft.world.item` 包下。它同时实现了三个核心接口，每个接口都有其独立的职责领域。

### 1.2 继承关系全景图

```
                    ┌─────────────────────────┐
                    │          Item           │
                    └─────────────────────────┘
                              │
            ┌─────────────────┼─────────────────┐
            ▼                 ▼                 ▼
   ┌──────────────┐  ┌───────────────┐  ┌─────────────────┐
   │   ItemLike   │  │ FeatureElement│  │ IItemExtension  │
   │ (interface)  │  │  (interface)  │  │  (interface)    │
   └──────────────┘  └───────────────┘  └─────────────────┘
                                      (NeoForge 扩展)
```

### 1.3 接口实现详解

#### 1.3.1 ItemLike 接口

**完整源码**（`net.minecraft.world.level.ItemLike`）：

```java
package net.minecraft.world.level;

import net.minecraft.world.item.Item;

public interface ItemLike {
    Item asItem();
}
```

**核心作用**：一个极简的函数式接口，定义了"该对象可被视为物品"的契约。任何实现此接口的对象都能够在需要 `Item` 的上下文中被使用。

**设计意图**：
- 实现统一的物品访问抽象，使得 `Block`、`Item` 等不同类型对象都能被统一处理
- 支持将方块（Block）转换为对应物品（如 `BlockItem`）
- 为物品注册系统、标签系统、配方系统提供统一的入口

**主要实现类**：

| 实现类 | 用途 | `asItem()` 返回值 |
|--------|------|-------------------|
| `Item` | 物品基类 | 返回 `this`（自身） |
| `Block` | 方块基类 | 返回对应 `BlockItem` |
| `EntityType` | 不直接实现，但部分逻辑类似 | - |

**Item 中的实现**（参见 [Item.java#L193-L196](minecraft-sources/net/minecraft/world/item/Item.java#L193-L196)）：

```java
@Override
public Item asItem() {
    return this;
}
```

**典型使用场景**：

```java
// 物品标签系统可接受 ItemLike
TagKey<Item> myTag = TagKey.create(Registries.ITEM, id);

// 方块也可以通过 ItemLike 作为物品使用
Block block = Blocks.DIRT;
Item item = block.asItem();  // 返回 Dirt BlockItem
```

---

#### 1.3.2 FeatureElement 接口

**完整源码**（`net.minecraft.world.flag.FeatureElement`）：

```java
package net.minecraft.world.flag;

import java.util.Set;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;

public interface FeatureElement {
    Set<ResourceKey<? extends Registry<? extends FeatureElement>>> FILTERED_REGISTRIES = Set.of(
        Registries.ITEM, Registries.BLOCK, Registries.ENTITY_TYPE,
        Registries.GAME_RULE, Registries.MENU, Registries.POTION,
        Registries.MOB_EFFECT
    );

    FeatureFlagSet requiredFeatures();

    default boolean isEnabled(FeatureFlagSet enabledFeatures) {
        return this.requiredFeatures().isSubsetOf(enabledFeatures);
    }
}
```

**核心作用**：为可注册对象（物品、方块、实体类型等）提供**特性标志（Feature Flag）**支持，用于控制游戏内容的启用/禁用。这是 Minecraft 的"实验性功能"机制的核心。

**核心概念**：

| 概念 | 说明 |
|------|------|
| `FeatureFlag` | 单个特性标志（如 `VANILLA`、`TRADE_REBALANCE`） |
| `FeatureFlagSet` | 特性标志集合，使用位掩码进行高效运算 |
| `FeatureFlagUniverse` | 标志所属的"宇宙"，区分原版与模组标志 |
| `FeatureFlags` | 静态常量集合，定义了所有原版标志 |
| `FeatureFlagRegistry` | 特性标志的注册管理 |

**FILTERED_REGISTRIES 常量**：定义了哪些注册表中的元素需要经过特性标志过滤。包括 `ITEM`、`BLOCK`、`ENTITY_TYPE`、`GAME_RULE`、`MENU`、`POTION`、`MOB_EFFECT`。

**主要实现类**：

| 实现类 | 包路径 |
|--------|--------|
| `Item` | `net.minecraft.world.item` |
| `Block` | `net.minecraft.world.level.block` |
| `EntityType` | `net.minecraft.world.entity` |
| 以及其他 GameRule、Menu、Potion、MobEffect 等 |

**Item 中的实现**（参见 [Item.java#L393-L396](minecraft-sources/net/minecraft/world/item/Item.java#L393-L396)）：

```java
@Override
public final FeatureFlagSet requiredFeatures() {
    return this.requiredFeatures;
}
```

**完整继承关系**：

```
FeatureElement (interface)
├── Item                  ← 我们关注的
├── Block                 ┆ implements ItemLike, IBlockExtension
├── EntityType<T>         ┆ implements EntityTypeTest
├── GameRules.*           ┆ (游戏规则)
├── MenuType              ┆ (菜单类型)
├── Potion                ┆ (药水)
└── MobEffect             ┆ (状态效果)
```

**特性标志系统的类依赖图**：

```
FeatureElement
    ├── requiredFeatures() → 返回 FeatureFlagSet
    └── isEnabled(FeatureFlagSet)
             │
             ▼
       FeatureFlagSet        (位掩码集合，支持并集/差集/子集判断)
          ├── contains(FeatureFlag)
          ├── isSubsetOf(FeatureFlagSet)
          ├── join(FeatureFlagSet)
          └── subtract(FeatureFlagSet)
             │
             ▼
       FeatureFlag           (单个标志：universe + mask)
          ├── universe : FeatureFlagUniverse
          ├── mask : long
          └── modded : boolean
             │
             ▼
       FeatureFlags          (静态常量)
          ├── VANILLA
          ├── TRADE_REBALANCE
          ├── REDSTONE_EXPERIMENTS
          ├── MINECART_IMPROVEMENTS
          ├── VANILLA_SET
          └── REGISTRY
```

**使用流程**：

1. 物品在构建时通过 `Properties.requiredFeatures()` 设置所需标志
2. 游戏运行时通过 `FeatureElement.isEnabled(enabledFeatures)` 检查是否可用
3. 若未启用，则该物品不会出现在创造模式物品栏、命令建议等位置

---

#### 1.3.3 IItemExtension 接口（NeoForge 扩展）

`IItemExtension` 是 **NeoForge 模组加载器**提供的扩展接口，用于在不修改核心 `Item` 类的情况下，扩展物品的功能。该接口由 NeoForge 代码库提供（不在 `minecraft-sources` 目录中），但从 Item.java 的引用可以看出它提供了以下扩展点：

**从 Item.java 源码中可推断的扩展方法**（参见 [Item.java#L161-L174](minecraft-sources/net/minecraft/world/item/Item.java#L161-L174) 和 [Item.java#L372-L391](minecraft-sources/net/minecraft/world/item/Item.java#L372-L391)）：

| 扩展方法 | 用途 |
|----------|------|
| `onDestroyed(ItemEntity, DamageSource)` | 物品实体被销毁时的自定义逻辑（含伤害源版本） |
| `canFitInsideContainerItems(ItemStack)` | 物品能否放入容器物品（如箱子物品） |
| `isDamageable(ItemStack)` | 判断物品是否可损坏（耐久相关） |
| `computeDefaultResource(Function<Item, ItemResource>)` | 计算物品资源（`ItemResource` 相关，已弃用） |
| `resetDefaultResource()` | 重置默认资源（已弃用） |

**同类扩展接口**：

- `IItemPropertiesExtensions`（被 `Item.Properties` 实现）
- `IItemStackExtension`（物品堆栈级别的扩展）
- `IBlockExtension`（方块扩展，被 `Block` 类实现）

**设计模式**：**接口默认方法 + Mixin 注入**。NeoForge 通过 Mixin 系统将扩展方法"编织"到原版类中，使得模组开发者可以重写这些方法来实现自定义行为，而无需修改原版代码。

**Item 中的相关字段**：

```java
private net.neoforged.neoforge.transfer.item.@Nullable ItemResource defaultResource;
```

这是 NeoForge 物品传输系统（`ItemResource`）的支持字段，用于物品作为资源时的访问优化。

---

### 1.4 接口实现对比总结

| 接口 | 来源 | 核心方法 | 设计目的 |
|------|------|----------|----------|
| `ItemLike` | Vanilla | `asItem()` | 统一物品访问入口 |
| `FeatureElement` | Vanilla | `requiredFeatures()`、`isEnabled()` | 实验性功能门控 |
| `IItemExtension` | NeoForge | 多个扩展方法 | 模组扩展能力 |

---

## 二、静态字段与常量

### 2.1 编解码器相关

```java
public static final Codec<Holder<Item>> CODEC = BuiltInRegistries.ITEM
    .holderByNameCodec()
    .validate(item -> item.is(Items.AIR.builtInRegistryHolder())
        ? DataResult.error(() -> "Item must not be minecraft:air")
        : DataResult.success(item));

public static final StreamCodec<RegistryFriendlyByteBuf, Holder<Item>> STREAM_CODEC
    = ByteBufCodecs.holderRegistry(Registries.ITEM);

public static final Codec<Holder<Item>> CODEC_WITH_BOUND_COMPONENTS = CODEC.validate(
    item -> !item.areComponentsBound()
        ? DataResult.error(() -> "Item " + item.getRegisteredName() + " does not have components yet")
        : DataResult.success(item)
);
```

**设计意图**：
- `CODEC`：用于 JSON 数据序列化，禁止引用 `air` 物品
- `STREAM_CODEC`：用于网络数据包传输（`ByteBuf` → `Holder<Item>`）
- `CODEC_WITH_BOUND_COMPONENTS`：确保物品的数据组件已绑定后才可用，用于后期数据加载阶段

### 2.2 注册表与映射

```java
public static final Map<Block, Item> BY_BLOCK = net.neoforged.neoforge.registries.GameData.getBlockItemMap();
```

提供方块到物品的快速查找映射，支持 `byBlock(Block)` 方法（已 `@Deprecated`）。

### 2.3 属性标识符

```java
public static final Identifier BASE_ATTACK_DAMAGE_ID
    = Identifier.withDefaultNamespace("base_attack_damage");
public static final Identifier BASE_ATTACK_SPEED_ID
    = Identifier.withDefaultNamespace("base_attack_speed");
```

用于属性修饰符的唯一标识，当工具/武器添加攻击伤害或攻击速度修饰时使用这些 ID。

### 2.4 常量定义

| 常量 | 类型 | 值 | 说明 |
|------|------|----|------|
| `DEFAULT_MAX_STACK_SIZE` | `int` | 64 | 默认最大堆叠数（未设置组件时的默认值） |
| `ABSOLUTE_MAX_STACK_SIZE` | `int` | 99 | 绝对最大堆叠数（系统上限，不可突破） |
| `MAX_BAR_WIDTH` | `int` | 13 | 耐久条宽度（像素，用于 UI 渲染） |
| `APPROXIMATELY_INFINITE_USE_DURATION` | `int` | 72000 | 约无限使用时长（tick，= 1 小时 = 3600 秒） |

> **注意**：`APPROXIMATELY_INFINITE_USE_DURATION` 是 `protected` 字段，仅在 Item 内部被使用。

---

## 三、实例字段

```java
private final Holder.Reference<Item> builtInRegistryHolder
    = BuiltInRegistries.ITEM.createIntrusiveHolder(this);
private final @Nullable ItemStackTemplate craftingRemainingItem;
protected final String descriptionId;
private final FeatureFlagSet requiredFeatures;
private net.neoforged.neoforge.transfer.item.@Nullable ItemResource defaultResource;
protected final boolean canCombineRepair;
```

| 字段 | 类型 | 访问修饰 | 说明 |
|------|------|----------|------|
| `builtInRegistryHolder` | `Holder.Reference<Item>` | `private` | 注册表持有者，提供对数据组件 `components()` 的访问 |
| `craftingRemainingItem` | `ItemStackTemplate` | `private final` | 合成后剩余物品模板（如牛奶桶合成后返还空桶） |
| `descriptionId` | `String` | `protected final` | 本地化描述 ID，用于生成物品名称 |
| `requiredFeatures` | `FeatureFlagSet` | `private final` | 物品所需的特性标志集 |
| `defaultResource` | `ItemResource` | `private` | NeoForge 物品传输系统的资源缓存 |
| `canCombineRepair` | `boolean` | `protected final` | 是否支持物品合并修复（如铁砧合成） |

**字段初始化顺序**：`builtInRegistryHolder` → 构造函数中设置 `descriptionId` / `craftingRemainingItem` / `requiredFeatures` / `canCombineRepair`。

---

## 四、构造函数

```java
public Item(Item.Properties properties) {
    this.descriptionId = properties.effectiveDescriptionId();
    DataComponentInitializers.Initializer<Item> componentInitializer = properties.finalizeInitializer(
        Component.translatable(this.descriptionId),
        properties.effectiveModel()
    );
    BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.add(
        properties.itemIdOrThrow(),
        componentInitializer
    );
    this.craftingRemainingItem = properties.craftingRemainingItem;
    this.requiredFeatures = properties.requiredFeatures;
    if (SharedConstants.IS_RUNNING_IN_IDE && false) {
        String className = this.getClass().getSimpleName();
        if (!className.endsWith("Item")) {
            LOGGER.error("Item classes should end with Item and {} doesn't.", className);
        }
    }
    this.canCombineRepair = properties.canCombineRepair;
}
```

**初始化流程**：

1. **获取描述 ID**：通过 `properties.effectiveDescriptionId()` 生成本地化键
2. **构建组件初始化器**：调用 `properties.finalizeInitializer()` 收集所有数据组件配置并冻结
3. **注册组件初始化器**：将初始化器添加到 `DATA_COMPONENT_INITIALIZERS` 注册表（用于延迟填充组件数据）
4. **复制字段**：合成剩余物品、特性标志、可合并修复标志从 Properties 复制到 Item
5. **IDE 调试检查**（条件已硬编码为 false，实际不执行）：检查类名是否以 "Item" 结尾

---

## 五、核心方法详解

### 5.1 物品标识相关

```java
public static int getId(Item item) {
    return item == null ? 0 : BuiltInRegistries.ITEM.getId(item);
}

public static Item byId(int id) {
    return BuiltInRegistries.ITEM.byId(id);
}

@Deprecated
public static Item byBlock(Block block) {
    return BY_BLOCK.getOrDefault(block, Items.AIR);
}
```

| 方法 | 用途 | 备注 |
|------|------|------|
| `getId(Item)` | 获取物品的数字 ID | null → 返回 0（对应 AIR） |
| `byId(int)` | 通过数字 ID 获取物品 | 反向查找 |
| `byBlock(Block)` | 通过方块获取对应物品 | **已弃用** |

### 5.2 组件系统

```java
public DataComponentMap components() {
    return this.builtInRegistryHolder.components();
}

public int getDefaultMaxStackSize() {
    return this.components().getOrDefault(DataComponents.MAX_STACK_SIZE, 1);
}
```

**设计模式**：采用**数据组件系统**替代传统的字段继承，实现功能的组合而非继承。物品的最大堆叠数、耐久、附魔能力等属性都存储为"组件"而非类字段，极大提升了可扩展性。

**核心访问模式**：`components().getOrDefault(DataComponents.X, defaultValue)`。

### 5.3 使用交互方法

#### useOn — 右键对方块使用

```java
public InteractionResult useOn(UseOnContext context) {
    return InteractionResult.PASS;
}
```

默认返回 `PASS`（表示未处理），子类（如 `BlockItem`、`BoneMealItem`、`BucketItem` 等）重写此方法以实现具体逻辑。

#### use — 右键对空气/实体使用

```java
public InteractionResult use(Level level, Player player, InteractionHand hand) {
    ItemStack stack = player.getItemInHand(hand);
    Consumable consumable = stack.get(DataComponents.CONSUMABLE);
    if (consumable != null) {
        return consumable.startConsuming(player, stack, hand);
    } else {
        Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
        if (equippable != null && equippable.swappable()) {
            return equippable.swapWithEquipmentSlot(stack, player);
        } else if (stack.has(DataComponents.BLOCKS_ATTACKS)) {
            player.startUsingItem(hand);
            return InteractionResult.CONSUME;
        } else {
            KineticWeapon kineticWeapon = stack.get(DataComponents.KINETIC_WEAPON);
            if (kineticWeapon != null) {
                player.startUsingItem(hand);
                kineticWeapon.makeSound(player);
                return InteractionResult.CONSUME;
            } else {
                return InteractionResult.PASS;
            }
        }
    }
}
```

**优先级链**（从高到低）：

1. **可消耗物品**（`CONSUMABLE` 组件）→ 如食物、药水 → 调用 `startConsuming`
2. **可装备物品**（`EQUIPPABLE` 组件且可切换）→ 如盔甲、武器 → 调用 `swapWithEquipmentSlot`
3. **可格挡物品**（`BLOCKS_ATTACKS` 组件）→ 如盾牌 → 开始使用
4. **动能武器**（`KINETIC_WEAPON` 组件）→ 如三叉戟 → 开始使用并播放声音
5. **其他** → 返回 `PASS`

#### finishUsingItem — 完成使用动画

```java
public ItemStack finishUsingItem(ItemStack itemStack, Level level, LivingEntity entity) {
    Consumable consumable = itemStack.get(DataComponents.CONSUMABLE);
    return consumable != null ? consumable.onConsume(level, entity, itemStack) : itemStack;
}
```

当使用时间结束时调用，触发 `Consumable` 组件的消费效果（如恢复饱食度、应用药水效果等）。

### 5.4 工具与挖掘相关

```java
public float getDestroySpeed(ItemStack itemStack, BlockState state) {
    Tool tool = itemStack.get(DataComponents.TOOL);
    return tool != null ? tool.getMiningSpeed(state) : 1.0F;
}

public boolean isCorrectToolForDrops(ItemStack itemStack, BlockState state) {
    Tool tool = itemStack.get(DataComponents.TOOL);
    return tool != null && tool.isCorrectForDrops(state);
}

public boolean mineBlock(ItemStack itemStack, Level level, BlockState state,
                         BlockPos pos, LivingEntity owner) {
    Tool tool = itemStack.get(DataComponents.TOOL);
    if (tool == null) {
        return false;
    } else {
        if (!level.isClientSide() && state.getDestroySpeed(level, pos) != 0.0F
                && tool.damagePerBlock() > 0) {
            itemStack.hurtAndBreak(tool.damagePerBlock(), owner, EquipmentSlot.MAINHAND);
        }
        return true;
    }
}

public boolean canDestroyBlock(ItemStack itemStack, BlockState state, Level level,
                               BlockPos pos, LivingEntity user) {
    Tool tool = itemStack.get(DataComponents.TOOL);
    return tool != null && !tool.canDestroyBlocksInCreative()
        ? !(user instanceof Player player && player.getAbilities().instabuild)
        : true;
}
```

**关键逻辑**：

- `getDestroySpeed`：若有 `TOOL` 组件则查询其挖掘速度，否则返回 1.0
- `isCorrectToolForDrops`：判断是否为该方块的正确工具（影响掉落物）
- `mineBlock`：破坏方块时调用，若在服务端且方块有破坏速度且工具每块造成伤害 > 0，则消耗耐久
- `canDestroyBlock`：用于创造模式/冒险模式的权限检查（`canDestroyBlocksInCreative` 可禁用创造破坏）

### 5.5 耐久条显示

```java
public boolean isBarVisible(ItemStack stack) {
    return stack.isDamaged();
}

public int getBarWidth(ItemStack stack) {
    return Mth.clamp(Math.round(13.0F - stack.getDamageValue() * 13.0F / stack.getMaxDamage()), 0, 13);
}

public int getBarColor(ItemStack stack) {
    int maxDamage = stack.getMaxDamage();
    float healthPercentage = Math.max(0.0F, ((float)maxDamage - stack.getDamageValue()) / maxDamage);
    return Mth.hsvToRgb(healthPercentage / 3.0F, 1.0F, 1.0F);
}
```

**颜色算法**：

- 颜色使用 **HSV → RGB** 转换
- `H`（色相）= `healthPercentage / 3`：耐久满时 H=1/3（绿色），耐久为 0 时 H=0（红色）
- `S`（饱和度）= 1.0（完全饱和）
- `V`（明度）= 1.0（完全明亮）
- 中间过渡：红色(0%) → 黄色(33%) → 绿色(100%)

**耐久条宽度**：0~13 像素，与当前耐久/最大耐久比例相关。

### 5.6 使用动画与时长

```java
public ItemUseAnimation getUseAnimation(ItemStack itemStack) {
    Consumable consumable = itemStack.get(DataComponents.CONSUMABLE);
    if (consumable != null) {
        return consumable.animation();
    } else if (itemStack.has(DataComponents.BLOCKS_ATTACKS)) {
        return ItemUseAnimation.BLOCK;
    } else {
        return itemStack.has(DataComponents.KINETIC_WEAPON)
            ? ItemUseAnimation.SPEAR
            : ItemUseAnimation.NONE;
    }
}

public int getUseDuration(ItemStack itemStack, LivingEntity user) {
    Consumable consumable = itemStack.get(DataComponents.CONSUMABLE);
    if (consumable != null) {
        return consumable.consumeTicks();
    } else {
        return !itemStack.has(DataComponents.BLOCKS_ATTACKS)
            && !itemStack.has(DataComponents.KINETIC_WEAPON)
            ? 0 : 72000;
    }
}
```

**动画类型映射**：

| 组件条件 | `getUseAnimation` | `getUseDuration` |
|----------|-------------------|------------------|
| 有 `CONSUMABLE` | `consumable.animation()` | `consumable.consumeTicks()` |
| 有 `BLOCKS_ATTACKS` | `BLOCK` | 72000（约无限） |
| 有 `KINETIC_WEAPON` | `SPEAR` | 72000（约无限） |
| 其他 | `NONE` | 0 |

### 5.7 其他实用方法

```java
public ItemStack getDefaultInstance() {
    return new ItemStack(this);
}

public Component getName(ItemStack itemStack) {
    return itemStack.getComponents().getOrDefault(DataComponents.ITEM_NAME, CommonComponents.EMPTY);
}

public boolean isFoil(ItemStack itemStack) {
    return itemStack.isEnchanted();
}

public boolean isCombineRepairable(ItemStack stack) {
    return canCombineRepair && isDamageable(stack);
}

@Deprecated
public boolean canFitInsideContainerItems() {
    return true;
}

@Deprecated
public final @Nullable ItemStackTemplate getCraftingRemainder() {
    return this.craftingRemainingItem;
}

public void inventoryTick(ItemStack itemStack, ServerLevel level, Entity owner,
                          @Nullable EquipmentSlot slot) {}

public void onCraftedBy(ItemStack itemStack, Player player) {
    this.onCraftedPostProcess(itemStack, player.level());
}

public void onCraftedPostProcess(ItemStack itemStack, Level level) {}

public boolean releaseUsing(ItemStack itemStack, Level level, LivingEntity entity,
                            int remainingTime) {
    return false;
}

public boolean useOnRelease(ItemStack itemStack) {
    return itemStack.getItem() == Items.CROSSBOW;
}

public static BlockHitResult getPlayerPOVHitResult(Level level, Player player,
                                                   ClipContext.Fluid fluid) {
    Vec3 from = player.getEyePosition();
    Vec3 to = from.add(player.calculateViewVector(player.getXRot(), player.getYRot())
                       .scale(player.blockInteractionRange()));
    return level.clip(new ClipContext(from, to, ClipContext.Block.OUTLINE, fluid, player));
}
```

---

## 六、Properties 内部类（Builder 模式）

### 6.1 类定义与核心字段

`Item.Properties` 是一个典型的 **Builder 模式**实现，用于配置物品的各种属性。它实现了 `IItemPropertiesExtensions` 接口以支持 NeoForge 扩展。

```java
public static class Properties implements net.neoforged.neoforge.common.extensions.IItemPropertiesExtensions {
    private static final DependantName<Item, String> BLOCK_DESCRIPTION_ID
        = id -> Util.makeDescriptionId("block", id.identifier());
    private static final DependantName<Item, String> ITEM_DESCRIPTION_ID
        = id -> Util.makeDescriptionId("item", id.identifier());

    private DataComponentInitializers.Initializer<Item> componentInitializer
        = (builder, context, id) -> builder.addAll(DataComponents.COMMON_ITEM_COMPONENTS);

    private @Nullable ItemStackTemplate craftingRemainingItem;
    private FeatureFlagSet requiredFeatures = FeatureFlags.VANILLA_SET;
    private @Nullable ResourceKey<Item> id;
    private DependantName<Item, String> descriptionId = ITEM_DESCRIPTION_ID;
    private final DependantName<Item, Identifier> model = ResourceKey::identifier;
    private boolean canCombineRepair = true;
}
```

**核心字段说明**：

| 字段 | 类型 | 默认值 | 说明 |
|------|------|--------|------|
| `componentInitializer` | `DataComponentInitializers.Initializer<Item>` | 添加 `COMMON_ITEM_COMPONENTS` | 组件初始化器，累积配置所有数据组件 |
| `craftingRemainingItem` | `ItemStackTemplate` | `null` | 合成后剩余物品模板 |
| `requiredFeatures` | `FeatureFlagSet` | `VANILLA_SET` | 所需特性标志集，默认仅需 VANILLA |
| `id` | `ResourceKey<Item>` | `null` | 物品注册 ID（必须在构建前设置） |
| `descriptionId` | `DependantName` | `ITEM_DESCRIPTION_ID` | 描述 ID 生成器（"item.%namespace%.%path%"） |
| `model` | `DependantName` | `ResourceKey::identifier` | 模型资源标识符生成器 |
| `canCombineRepair` | `boolean` | `true` | 是否支持合成/合并修复 |

**`DependantName<T, V>`** 是函数式接口，用于根据物品的注册 ID 动态生成其他资源 ID（如描述键、模型路径）。

### 6.2 组件系统核心方法

Properties 类通过以下方法管理数据组件：

```java
// 直接添加组件
public <T> Item.Properties component(DataComponentType<T> type, T value) {
    this.componentInitializer = this.componentInitializer.add(type, value);
    return this;
}

// 延迟初始化组件（需要上下文，即注册信息）
public <T> Item.Properties delayedComponent(DataComponentType<T> type,
    DataComponentInitializers.SingleComponentInitializer<T> initializer) {
    this.componentInitializer = this.componentInitializer.andThen(initializer.asInitializer(type));
    return this;
}

// 延迟添加 Holder 类型组件（如引用其他注册表内容）
public <T> Item.Properties delayedHolderComponent(DataComponentType<Holder<T>> type,
                                                   ResourceKey<T> valueKey) {
    this.componentInitializer = this.componentInitializer.andThen((components, context, key) -> {
        var value = context.getOrThrow(valueKey);
        net.neoforged.neoforge.common.CommonHooks.validateComponent(value);
        components.set(type, value);
    });
    return this;
}
```

**设计模式**：采用**函数式组合**模式，通过 `andThen()` 将多个初始化器串联，形成一个大的初始化函数。注册时一次性应用到物品上。

### 6.3 基础配置方法详解

#### 堆叠与耐久

```java
public Item.Properties stacksTo(int max) {
    return this.component(DataComponents.MAX_STACK_SIZE, max);
}

public Item.Properties durability(int maxDamage) {
    this.component(DataComponents.MAX_DAMAGE, maxDamage);
    this.component(DataComponents.MAX_STACK_SIZE, 1);  // 耐久物品自动设为不可堆叠
    this.component(DataComponents.DAMAGE, 0);          // 初始损伤值为 0
    return this;
}
```

**关键约束**：物品不能同时拥有耐久和堆叠属性。`finalizeInitializer` 中的 validator 会在构建时检查，如果同时有 `DAMAGE` 组件且 `MAX_STACK_SIZE > 1`，抛出 `IllegalStateException`。

#### 稀有度与描述

```java
public Item.Properties rarity(Rarity rarity) {
    return this.component(DataComponents.RARITY, rarity);
}

public Item.Properties useBlockDescriptionPrefix() {
    this.descriptionId = BLOCK_DESCRIPTION_ID;   // 格式：block.minecraft.dirt
    return this;
}

public Item.Properties useItemDescriptionPrefix() {
    this.descriptionId = ITEM_DESCRIPTION_ID;    // 格式：item.minecraft.dirt
    return this;
}

public Item.Properties overrideDescription(String descriptionId) {
    this.descriptionId = DependantName.fixed(descriptionId);
    return this;
}
```

**Rarity 稀有度等级**（影响物品名称颜色和附魔倾向）：

- `COMMON`：白色，普通物品
- `UNCOMMON`：黄色，较稀有物品
- `RARE`：蓝色，稀有物品
- `EPIC`：紫色，极其稀有物品

#### 修复与附魔

```java
public Item.Properties enchantable(int value) {
    return this.component(DataComponents.ENCHANTABLE, new Enchantable(value));
}

public Item.Properties repairable(Item repairItem) {
    return this.component(DataComponents.REPAIRABLE,
        new Repairable(HolderSet.direct(repairItem.builtInRegistryHolder())));
}

public Item.Properties repairable(TagKey<Item> repairItems) {
    HolderGetter<Item> registrationLookup
        = BuiltInRegistries.acquireBootstrapRegistrationLookup(BuiltInRegistries.ITEM);
    return this.component(DataComponents.REPAIRABLE,
        new Repairable(registrationLookup.getOrThrow(repairItems)));
}

public Item.Properties setNoCombineRepair() {
    canCombineRepair = false;
    return this;
}
```

#### 装备系统

```java
public Item.Properties equippable(EquipmentSlot slot) {
    return this.component(DataComponents.EQUIPPABLE, Equippable.builder(slot).build());
}

public Item.Properties equippableUnswappable(EquipmentSlot slot) {
    return this.component(DataComponents.EQUIPPABLE,
        Equippable.builder(slot).setSwappable(false).build());
}
```

#### 特殊属性

```java
// 防火属性（不会被火焰/岩浆销毁）
public Item.Properties fireResistant() {
    return this.delayedComponent(DataComponents.DAMAGE_RESISTANT,
        context -> new DamageResistant(context.getOrThrow(DamageTypeTags.IS_FIRE)));
}

// 设置使用后转换为其他物品（如牛奶→空桶）
public Item.Properties usingConvertsTo(Item item) {
    return this.component(DataComponents.USE_REMAINDER,
        new UseRemainder(new ItemStackTemplate(item)));
}

// 设置使用冷却时间（tick，如末影珍珠）
public Item.Properties useCooldown(float seconds) {
    return this.component(DataComponents.USE_COOLDOWN, new UseCooldown(seconds));
}

// 唱片播放（JukeboxPlayable）
public Item.Properties jukeboxPlayable(ResourceKey<JukeboxSong> song) {
    return this.delayedComponent(DataComponents.JUKEBOX_PLAYABLE,
        context -> new JukeboxPlayable(context.getOrThrow(song)));
}
```

### 6.4 食物系统

```java
// 使用默认消耗行为（调用 Consumables.DEFAULT_FOOD）
public Item.Properties food(FoodProperties foodProperties) {
    return this.food(foodProperties, Consumables.DEFAULT_FOOD);
}

// 自定义消耗行为（可自定义动画、消耗时间等）
public Item.Properties food(FoodProperties foodProperties, Consumable consumable) {
    return this.component(DataComponents.FOOD, foodProperties)
               .component(DataComponents.CONSUMABLE, consumable);
}
```

**FoodProperties 配置项**：

- `nutrition(int)`：营养值（饥饿条恢复量）
- `saturationMod(float)`：饱和度系数
- `meat()`：标记为肉类（可被狗食用/可在熔炉烹饪）
- `alwaysEdible()`：即使饱食度满也可食用（如金苹果）
- `effect(MobEffectInstance, float)`：食用后概率性获得状态效果

### 6.5 工具构建器深度解析

#### 基础工具方法

```java
public Item.Properties tool(ToolMaterial material, TagKey<Block> minesEfficiently,
                            float attackDamageBaseline, float attackSpeedBaseline,
                            float disableBlockingSeconds) {
    return material.applyToolProperties(this, minesEfficiently, attackDamageBaseline,
                                        attackSpeedBaseline, disableBlockingSeconds);
}
```

**参数说明**：

| 参数 | 类型 | 说明 |
|------|------|------|
| `material` | `ToolMaterial` | 工具材质，决定耐久、挖掘速度加成等 |
| `minesEfficiently` | `TagKey<Block>` | 可高效挖掘的方块标签（如 `MINEABLE_WITH_PICKAXE`） |
| `attackDamageBaseline` | `float` | 基础攻击伤害基线 |
| `attackSpeedBaseline` | `float` | 基础攻击速度基线 |
| `disableBlockingSeconds` | `float` | 攻击后禁用对方格挡的秒数（斧头特有） |

#### 便捷工具方法

```java
public Item.Properties pickaxe(ToolMaterial material, float attackDamageBaseline,
                               float attackSpeedBaseline) {
    return this.tool(material, BlockTags.MINEABLE_WITH_PICKAXE,
                     attackDamageBaseline, attackSpeedBaseline, 0.0F);
}

public Item.Properties axe(ToolMaterial material, float attackDamageBaseline,
                           float attackSpeedBaseline) {
    return this.tool(material, BlockTags.MINEABLE_WITH_AXE,
                     attackDamageBaseline, attackSpeedBaseline, 5.0F);
}

public Item.Properties hoe(ToolMaterial material, float attackDamageBaseline,
                           float attackSpeedBaseline) {
    return this.tool(material, BlockTags.MINEABLE_WITH_HOE,
                     attackDamageBaseline, attackSpeedBaseline, 0.0F);
}

public Item.Properties shovel(ToolMaterial material, float attackDamageBaseline,
                              float attackSpeedBaseline) {
    return this.tool(material, BlockTags.MINEABLE_WITH_SHOVEL,
                     attackDamageBaseline, attackSpeedBaseline, 0.0F);
}

public Item.Properties sword(ToolMaterial material, float attackDamageBaseline,
                             float attackSpeedBaseline) {
    return material.applySwordProperties(this, attackDamageBaseline, attackSpeedBaseline);
}
```

#### 工具材质属性（`ToolMaterial`）

| 材质 | 耐久 | 挖掘速度加成 | 攻击伤害加成 | 附魔值 |
|------|------|-------------|-------------|--------|
| `WOOD` | 较低 | +2.0 | 0 | 15 |
| `STONE` | 中等 | +4.0 | +1 | 5 |
| `IRON` | 较高 | +6.0 | +2 | 14 |
| `DIAMOND` | 高 | +8.0 | +3 | 10 |
| `NETHERITE` | 极高 | +9.0 | +4 | 15 |
| `GOLD` | 极低 | +12.0 | 0 | 22（最易获得高级附魔） |

### 6.6 护甲构建器

#### 人类护甲

```java
public Item.Properties humanoidArmor(ArmorMaterial material, ArmorType type) {
    return this.durability(type.getDurability(material.durability()))
               .attributes(material.createAttributes(type))
               .enchantable(material.enchantmentValue())
               .component(DataComponents.EQUIPPABLE, Equippable.builder(type.getSlot())
                   .setEquipSound(material.equipSound())
                   .setAsset(material.assetId())
                   .build())
               .repairable(material.repairIngredient());
}
```

**ArmorType → EquipmentSlot 映射**：

| ArmorType | EquipmentSlot | 耐久系数 |
|-----------|---------------|----------|
| `HELMET` | `HEAD` | 11 |
| `CHESTPLATE` | `CHEST` | 16 |
| `LEGGINGS` | `LEGS` | 15 |
| `BOOTS` | `FEET` | 13 |
| `BODY` | `BODY` | 用于生物护甲 |

#### 生物护甲

```java
// 狼护甲（可被剪刀剪下）
public Item.Properties wolfArmor(ArmorMaterial material) {
    return this.durability(ArmorType.BODY.getDurability(material.durability()))
               .attributes(material.createAttributes(ArmorType.BODY))
               .repairable(material.repairIngredient())
               .component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.BODY)
                   .setEquipSound(material.equipSound())
                   .setAsset(material.assetId())
                   .setAllowedEntities(HolderSet.direct(EntityType.WOLF.builtInRegistryHolder()))
                   .setCanBeSheared(true)
                   .setShearingSound(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(
                       SoundEvents.ARMOR_UNEQUIP_WOLF))
                   .build())
               .component(DataComponents.BREAK_SOUND, SoundEvents.WOLF_ARMOR_BREAK)
               .stacksTo(1);
}

// 马护甲（受伤不失耐久）
public Item.Properties horseArmor(ArmorMaterial material) {
    HolderGetter<EntityType<?>> entityGetter
        = BuiltInRegistries.acquireBootstrapRegistrationLookup(BuiltInRegistries.ENTITY_TYPE);
    return this.attributes(material.createAttributes(ArmorType.BODY))
               .component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.BODY)
                   .setEquipSound(SoundEvents.HORSE_ARMOR)
                   .setAsset(material.assetId())
                   .setAllowedEntities(entityGetter.getOrThrow(EntityTypeTags.CAN_WEAR_HORSE_ARMOR))
                   .setDamageOnHurt(false)
                   .setCanBeSheared(true)
                   .setShearingSound(SoundEvents.HORSE_ARMOR_UNEQUIP)
                   .build())
               .stacksTo(1);
}

// 鹦鹉螺护甲（美西螈，可右键装备）
public Item.Properties nautilusArmor(ArmorMaterial material) {
    HolderGetter<EntityType<?>> entityGetter
        = BuiltInRegistries.acquireBootstrapRegistrationLookup(BuiltInRegistries.ENTITY_TYPE);
    return this.attributes(material.createAttributes(ArmorType.BODY))
               .component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.BODY)
                   .setEquipSound(SoundEvents.ARMOR_EQUIP_NAUTILUS)
                   .setAsset(material.assetId())
                   .setAllowedEntities(entityGetter.getOrThrow(EntityTypeTags.CAN_WEAR_NAUTILUS_ARMOR))
                   .setDamageOnHurt(false)
                   .setEquipOnInteract(true)
                   .setCanBeSheared(true)
                   .setShearingSound(SoundEvents.ARMOR_UNEQUIP_NAUTILUS)
                   .build())
               .stacksTo(1);
}
```

### 6.7 高级武器配置

#### 投掷/动能武器（三叉戟类）

```java
public Item.Properties spear(ToolMaterial material, float attackDuration,
                             float damageMultiplier, float delay,
                             float dismountTime, float dismountThreshold,
                             float knockbackTime, float knockbackThreshold,
                             float damageTime, float damageThreshold) {
    return this.durability(material.durability())
               .repairable(material.repairItems())
               .enchantable(material.enchantmentValue())
               .delayedHolderComponent(DataComponents.DAMAGE_TYPE, DamageTypes.SPEAR)
               .component(DataComponents.KINETIC_WEAPON,
                   new KineticWeapon(10, (int)(delay * 20.0F),
                       KineticWeapon.Condition.ofAttackerSpeed(
                           (int)(dismountTime * 20.0F), dismountThreshold),
                       KineticWeapon.Condition.ofAttackerSpeed(
                           (int)(knockbackTime * 20.0F), knockbackThreshold),
                       KineticWeapon.Condition.ofRelativeSpeed(
                           (int)(damageTime * 20.0F), damageThreshold),
                       0.38F, damageMultiplier,
                       Optional.of(material == ToolMaterial.WOOD
                           ? SoundEvents.SPEAR_WOOD_USE : SoundEvents.SPEAR_USE),
                       Optional.of(material == ToolMaterial.WOOD
                           ? SoundEvents.SPEAR_WOOD_HIT : SoundEvents.SPEAR_HIT)))
               .component(DataComponents.PIERCING_WEAPON,
                   new PiercingWeapon(true, false,
                       Optional.of(material == ToolMaterial.WOOD
                           ? SoundEvents.SPEAR_WOOD_ATTACK : SoundEvents.SPEAR_ATTACK),
                       Optional.of(material == ToolMaterial.WOOD
                           ? SoundEvents.SPEAR_WOOD_HIT : SoundEvents.SPEAR_HIT)))
               .component(DataComponents.ATTACK_RANGE,
                   new AttackRange(2.0F, 4.5F, 2.0F, 6.5F, 0.125F, 0.5F))
               .component(DataComponents.MINIMUM_ATTACK_CHARGE, 1.0F)
               .component(DataComponents.SWING_ANIMATION,
                   new SwingAnimation(SwingAnimationType.STAB,
                       (int)(attackDuration * 20.0F)))
               .attributes(ItemAttributeModifiers.builder()
                   .add(Attributes.ATTACK_DAMAGE,
                       new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID,
                           0.0F + material.attackDamageBonus(),
                           AttributeModifier.Operation.ADD_VALUE),
                       EquipmentSlotGroup.MAINHAND)
                   .add(Attributes.ATTACK_SPEED,
                       new AttributeModifier(Item.BASE_ATTACK_SPEED_ID,
                           1.0F / attackDuration - 4.0,
                           AttributeModifier.Operation.ADD_VALUE),
                       EquipmentSlotGroup.MAINHAND)
                   .build())
               .component(DataComponents.USE_EFFECTS, new UseEffects(true, false, 1.0F))
               .component(DataComponents.WEAPON, new Weapon(1));
}
```

该方法一次性配置**动能武器组件**、**穿透武器组件**、**攻击范围**、**攻击动画**、**属性修饰符**等，用于实现复杂的投掷武器（如原版三叉戟）。

#### 刷怪蛋

```java
public Item.Properties spawnEgg(EntityType<?> type) {
    return this.component(DataComponents.ENTITY_DATA,
        TypedEntityData.of(type, new CompoundTag()))
                   .requiredFeatures(type.requiredFeatures());
}
```

设置物品携带的实体类型 NBT 数据，以及继承对应实体类型的特性标志。

#### 纹饰材料

```java
public Item.Properties trimMaterial(ResourceKey<TrimMaterial> material) {
    return this.delayedHolderComponent(DataComponents.PROVIDES_TRIM_MATERIAL, material);
}
```

标记物品为护甲纹饰（Trim）的材料。

### 6.8 特性标志与 ID 设置

```java
// 设置所需特性标志（可变参数版本）
public Item.Properties requiredFeatures(FeatureFlag... flags) {
    this.requiredFeatures = FeatureFlags.REGISTRY.subset(flags);
    return this;
}

// 设置所需特性标志（集合版本）
public Item.Properties requiredFeatures(FeatureFlagSet flags) {
    if (!FeatureFlags.REGISTRY.isSubset(flags)) {
        throw new IllegalArgumentException("Mismatched flag sets");
    }
    this.requiredFeatures = flags;
    return this;
}

// 设置物品注册 ID（必须设置，否则构建时抛出 NullPointerException）
public Item.Properties setId(ResourceKey<Item> id) {
    this.id = id;
    return this;
}
```

### 6.9 初始化流程（finalizeInitializer）

当 Item 构造函数调用时，Properties 执行以下初始化流程：

```java
// 1. 获取有效描述 ID
String descriptionId = properties.effectiveDescriptionId();

// 2. 构建最终的组件初始化器（冻结配置）
DataComponentInitializers.Initializer<Item> componentInitializer = properties.finalizeInitializer(
    Component.translatable(this.descriptionId),
    properties.effectiveModel()
);

// 3. 注册到组件初始化器注册表
BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.add(properties.itemIdOrThrow(), componentInitializer);

// finalizeInitializer 内部实现：
private DataComponentInitializers.Initializer<Item> finalizeInitializer(Component name, Identifier model) {
    return this.componentInitializer
        .andThen((components, context, key) -> components
            .set(DataComponents.ITEM_NAME, name)
            .set(DataComponents.ITEM_MODEL, model)
            .addValidator(c -> {
                if (c.has(DataComponents.DAMAGE) && c.getOrDefault(DataComponents.MAX_STACK_SIZE, 1) > 1) {
                    throw new IllegalStateException("Item cannot have both durability and be stackable");
                }
            }));
}
```

**验证器**：在最终构建时会执行一个 validator，确保不会同时出现 `DAMAGE` 组件（有耐久）和 `MAX_STACK_SIZE > 1`（可堆叠）的矛盾配置。

### 6.10 配置方法 → 数据组件映射表

| 方法 | 对应数据组件 | 说明 |
|------|-------------|------|
| `stacksTo(int)` | `MAX_STACK_SIZE` | 最大堆叠数 |
| `durability(int)` | `MAX_DAMAGE`, `DAMAGE`, `MAX_STACK_SIZE=1` | 耐久设置（自动禁堆叠） |
| `rarity(Rarity)` | `RARITY` | 稀有度 |
| `enchantable(int)` | `ENCHANTABLE` | 附魔能力（附魔台使用） |
| `repairable(Item/TagKey)` | `REPAIRABLE` | 修复材料 |
| `equippable(EquipmentSlot)` | `EQUIPPABLE` | 可装备到指定槽 |
| `fireResistant()` | `DAMAGE_RESISTANT` | 防火销毁 |
| `usingConvertsTo(Item)` | `USE_REMAINDER` | 使用后转换 |
| `useCooldown(float)` | `USE_COOLDOWN` | 使用冷却 |
| `food(FoodProperties)` | `FOOD`, `CONSUMABLE` | 食物属性 |
| `attributes(...)` | `ATTRIBUTE_MODIFIERS` | 属性修饰符 |
| `jukeboxPlayable(...)` | `JUKEBOX_PLAYABLE` | 唱片可播放 |
| `craftRemainder(Item)` | 设置字段 `craftingRemainingItem`（非组件） | 合成剩余物 |
| `requiredFeatures(...)` | 设置字段 `requiredFeatures`（非组件） | 特性标志 |
| `component(T, V)` | 通用组件设置 | 直接添加任意组件 |
| `delayedComponent(...)` | 延迟填充的组件 | 需要注册表上下文 |
| `delayedHolderComponent(...)` | 延迟填充的 Holder 组件 | 需要跨注册表引用 |

---

## 七、TooltipContext 接口

用于工具提示渲染时提供上下文信息，定义于 Item 类内部：

```java
public interface TooltipContext {
    // 空上下文（无注册表、无级别、无玩家）
    Item.TooltipContext EMPTY = new Item.TooltipContext() {
        @Override public HolderLookup.@Nullable Provider registries() { return null; }
        @Override public float tickRate() { return 20.0F; }
        @Override public @Nullable MapItemSavedData mapData(MapId id) { return null; }
        @Override public boolean isPeaceful() { return false; }
    };

    HolderLookup.@Nullable Provider registries();  // 注册表提供者
    float tickRate();                              // 游戏刻速率（通常为 20）
    @Nullable MapItemSavedData mapData(MapId id);  // 地图数据（用于地图物品 tooltip）
    boolean isPeaceful();                          // 是否为和平模式

    // NeoForge 扩展：返回当前世界
    @Nullable
    default Level level() { return null; }

    // NeoForge 扩展：返回 tooltip 所属玩家
    @Nullable
    default Player player() { return null; }

    static Item.TooltipContext of(@Nullable Level level) { ... }
    static Item.TooltipContext of(@Nullable Level level, @Nullable Player player) { ... }
    static Item.TooltipContext of(HolderLookup.Provider registries) { ... }
}
```

---

## 八、架构设计亮点

### 8.1 数据组件系统

**核心思想**：将物品属性从硬编码字段改为可组合的数据组件。这是 Minecraft 1.20.5+ 引入的最大架构变革。

| 传统方式（1.20.4 及以前） | 组件方式（1.20.5+） |
|--------------------------|-------------------|
| 字段继承层级深 | 组合优于继承 |
| 属性固定，难以自定义 | 动态添加/删除组件 |
| 修改物品属性需改核心类 | 模组可自由添加新组件类型 |
| NBT 序列化手写逻辑 | Codec 自动序列化 |
| 每个物品实例存储所有字段 | 仅存储实际拥有的组件 |

**核心类**：`DataComponentType<T>`、`DataComponentMap`、`DataComponents`（预定义类型常量）。

### 8.2 Builder 模式应用

`Item.Properties` 类采用**流式 API（Fluent Interface）**，所有配置方法均返回 `this`，提升代码可读性：

```java
new Item(new Item.Properties()
    .stacksTo(16)
    .rarity(Rarity.EPIC)
    .fireResistant()
    .enchantable(15)
    .durability(256));
```

### 8.3 接口抽象与多态

通过 `ItemLike`、`FeatureElement` 等接口，将"访问为物品"和"特性标志"两个**正交的功能维度**解耦。Block 类同时实现 `ItemLike` 和 `FeatureElement`，与 Item 共享相同的抽象契约。

### 8.4 NeoForge 集成

通过 `IItemExtension` 和 `IItemPropertiesExtensions` 接口实现 Forge 扩展，保持与原版的兼容性。核心机制：

1. **默认方法（Default Method）**：接口提供默认实现，物品类可选择性重写
2. **Mixin 注入**：NeoForge 通过字节码增强将扩展方法注入原版类
3. **`@Deprecated` 标记**：原版本方法保留但标记弃用，引导开发者使用扩展版本

### 8.5 特性标志系统（Feature Flags）

采用位掩码（bitmask）实现高性能集合运算，`FeatureFlagSet` 内部使用 `long` 类型和 `long[]` 扩展数组存储标志掩码，所有操作均为 O(1) 位运算。

```
FeatureFlagSet.join()      → 按位 OR
FeatureFlagSet.subtract()  → 按位 AND NOT
FeatureFlagSet.isSubsetOf()→ (this & ~other) == 0
```

---

## 九、典型使用场景

### 9.1 创建普通物品

```java
public static final RegistryObject<Item> EXAMPLE_ITEM = ITEMS.register("example_item",
    () -> new Item(new Item.Properties().stacksTo(64)));
```

### 9.2 创建工具

```java
public static final RegistryObject<SwordItem> EXAMPLE_SWORD = ITEMS.register("example_sword",
    () -> new SwordItem(ToolMaterial.IRON,
        new Item.Properties()
            .stacksTo(1)
            .durability(ToolMaterial.IRON.durability())
            .attributes(ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE,
                    new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, 3.0F,
                        AttributeModifier.Operation.ADD_VALUE),
                    EquipmentSlotGroup.MAINHAND)
                .build())));
```

### 9.3 创建食物

```java
public static final RegistryObject<Item> EXAMPLE_FOOD = ITEMS.register("example_food",
    () -> new Item(new Item.Properties()
        .food(new FoodProperties.Builder()
            .nutrition(5)
            .saturationMod(0.6F)
            .fast()
            .build())));
```

### 9.4 创建带特性标志的实验物品

```java
public static final RegistryObject<Item> EXPERIMENTAL_ITEM = ITEMS.register("experimental_item",
    () -> new Item(new Item.Properties()
        .stacksTo(64)
        .requiredFeatures(FeatureFlags.REDSTONE_EXPERIMENTS)));
```

---

## 十、总结

`Item` 类是 Minecraft 物品系统的核心，通过以下设计实现了高灵活性和可扩展性：

1. **数据组件化**：替代传统字段继承，任意属性可组合
2. **Builder 模式**：流式 API 提升配置体验和可读性
3. **接口抽象**：`ItemLike` 统一物品访问、`FeatureElement` 实现特性门控
4. **NeoForge 兼容**：通过扩展接口无缝集成模组生态
5. **位运算优化**：FeatureFlagSet 使用位掩码实现高性能集合操作

这种架构使得开发者可以轻松创建各种自定义物品，而无需修改核心代码，也为数据驱动的游戏内容设计奠定了基础。
