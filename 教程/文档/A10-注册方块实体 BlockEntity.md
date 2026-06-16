# A10 · 注册方块实体 BlockEntity — 给方块装上"大脑"

> **适用版本**: NeoForge 26.1.x
> **关联前集**: A7（ComponentItem 组件化）、A9（DataComponent 与 ItemAttachment 架构认知）

---

## 需求分析

```text
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
原始描述："创建自定义 BlockEntity 类，注册并绑定 BlockEntityType，
绑定方块与方块实体，完成基础实体初始化配置，为后续动态 Tick、
数据存储和界面交互打基础"

├─ 集编号：A10
├─ 核心主题：方块实体（BlockEntity）的完整注册与初始化流程
├─ 预期受众：已理解方块注册流程，希望给方块添加"记忆"和"行为"能力的开发者
├─ 前置知识：方块注册（A7 前序）、RegistryLib 注册器、DataComponent 基础
├─ 技术难度：★★★☆☆（中级）
│   - 需要理解 Block ↔ BlockEntityType ↔ BlockEntity 的三角关系
│   - 需要掌握 ValueInput / ValueOutput 新的 NBT API
│   - 需要建立"服务端存储数据，客户端渲染表现"的分离意识
├─ 预期时长：6-8 分钟
├─ 前置条件：已掌握方块的基本注册流程（REGISTRY.block），
│           已理解 Level（世界）中 BlockPos 的定位方式
├─ 已有素材：太阳能量聚能器 / 电池方块的完整代码（两个等级独立方块）
└─ 交付目标：图文内容稿（本文件）+ 可运行的方块实体示例
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
```

---

## 教学目标

```text
【A10 集 教学目标】
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
知识目标：
  ✓ 理解 BlockEntity 的核心定位：方块的"大脑"（持有数据 + 运行逻辑）
  ✓ 掌握 BlockEntityType 注册的两步流程
  ✓ 掌握方块（Block）与方块实体（BlockEntity）的绑定方式
  ✓ 理解 ValueInput / ValueOutput 新的 NBT 读写接口
  ✓ 掌握 setChanged() 触发存档与同步的机制

能力目标：
  ✓ 能为任意方块创建对应的 BlockEntity 类
  ✓ 能通过 REGISTRY.blockEntity 正确注册 BlockEntityType
  ✓ 能通过 newBlockEntity 将方块与方块实体绑定
  ✓ 能实现 saveAdditional / loadAdditional 读写自定义数据
  ✓ 能设计"多等级方块共用一个 BlockEntityType"的注册模式

情感目标：
  ✓ 建立"方块是壳，实体是魂"的分层认知
  ✓ 理解"服务端写数据，客户端读数据"的并发安全模型
  ✓ 为 A11（Tick 动态逻辑）和 A12（容器界面）打下扎实基础
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
```

---

## 知识点图谱

```text
【A10 集 知识点图谱】
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
一级目录                        二级目录                          三级目录
───────────────────────────────────────────────────────────────────────────────
1. BlockEntity 核心架构         1.1 为什么需要 BlockEntity       1.1.1 方块是静态配置
    （理论基础）                1.2 Block、BlockEntityType、     1.1.2 方块实体是动态对象
                                     BlockEntity 的关系图       1.1.3 数据 vs 逻辑的承载分工
                              1.3 服务端/客户端双实例模型       1.2.1 服务端：写入权威数据
                                                                 1.2.2 客户端：只读同步快照
                                                                 1.2.3 为什么不能在客户端 tick

2. 项目基类体系                2.1 基类继承树                    2.1.1 Block → BaseEntityBlock
    （代码分析）                2.2 BaseDirectionBlock           2.2.1 声明 FACING 状态属性
                                                                 2.2.2 放置时的朝向逻辑
                              2.3 BaseBlockEntity                2.3.1 getFacing() 方向读取
                                                                 2.3.2 getUpdateTag / getUpdatePacket
                                                                 2.3.3 客户端同步机制

3. 创建自定义 BlockEntity       3.1 定义能量字段                 3.1.1 int / long 的选型依据
    （SolarEnergyAccumulator   3.2 构造器设计                   3.2.1 带等级参数的构造器（直接注入）
     BlockEntity）              3.3 从 NBT 加载 / 保存数据       3.2.2 fallback 构造器（从方块状态推断）
                                                                 3.3.1 saveAdditional 写入磁盘
                                                                 3.3.2 loadAdditional 从磁盘读取
                                                                 3.3.3 为什么 maxEnergy 不存盘

4. 注册 BlockEntityType        4.1 REGISTRY.blockEntity 调用    4.1.1 工厂函数 (_, p, s) -> new Entity(p, s)
    （SolarBlockRegistration   4.2 validBlock 绑定方块           4.2.1 一个 BlockEntityType 可绑多个方块
     中 BLOCK_ENTITY_SOLAR_     4.3 静态字段声明                 4.3.1 为什么必须是 static final
     ACCUMULATOR）

5. 绑定方块与方块实体           5.1 SolarBatteryBlock 中的       5.1.1 newBlockEntity 返回 new Entity(pos, state, level)
    （Block 中的 newBlockEntity 5.2 getTicker 钩子预留位置      5.2.1 为什么此时返回 null
     与 getTicker）

6. 数据同步与存档              6.1 setChanged() 的职责链         6.1.1 level.blockEntityChanged
    （为什么要 setChanged）     6.2 getUpdateTag vs getUpdatePacket 6.2.1 区块加载时的全量同步
                                                                 6.2.2 运行时变化的增量同步包
                                                                 6.2.3 我们基类中已经覆盖的实现
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
```

---

## 主体内容

---

### 第一步：理论基础 — 为什么需要 BlockEntity

**教学目的**：建立"方块是壳，实体是魂"的认知，理解为什么普通 Block 无法满足需求。

普通的 `Block` 只负责**配置信息**——它有多硬、叫什么名、掉落什么、有没有碰撞箱……

但一旦你需要方块**记住**些什么（比如"我储存了多少能量"），或者方块要**做点什么**（比如"每秒自动加能量"），就需要 BlockEntity 登场了。

```text
【类比】
Block          ≈ 房子的设计图（蓝图：尺寸、门的位置、墙的颜色）
BlockEntity    ≈ 房子里的"居住者"（活人：有记忆、会做饭、会关灯）
BlockEntityType≈ 居住者的"身份证类型"（"人类"类型的可以住进房子里）
```

**为什么不能直接在 Block 里存数据？**

```java
// ❌ 错误示范：在 Block 里存能量
public class SolarBatteryBlock extends Block {
    private int energy;  // ← 大错误！整个世界中所有这个方块共用这一个 energy 字段！
    // 因为 Block 是单例：只注册一个，所有位置都使用同一个实例
}
```

```java
// ✅ 正确示范：每个方块位置拥有独立的 BlockEntity
public class SolarBatteryBlockEntity extends BlockEntity {
    private long energy;  // 每个方块位置都有自己的 energy，互不干扰
}
```

### 第二步：三方契约 — Block ↔ BlockEntityType ↔ BlockEntity

**教学目的**：理解三者的关系，这是整个方块实体系统的核心骨架。

```text
                   ┌──────────────────────────────────────────────┐
                   │  BlockEntityType（方块实体的"类型注册证"）    │
                   │  ◆ 全注册表唯一                                │
                   │  ◆ validBlock 声明：哪些方块可以拥有此类实体   │
                   │  ◆ factory：如何创建实体实例                  │
                   └────────────────┬─────────────────────────────┘
                                    │
              ┌─────────────────────┴──────────────────────┐
              ▼                                            ▼
┌─────────────────────────────┐        ┌─────────────────────────────┐
│  Block（方块）               │        │  BlockEntity（方块实体）     │
│  ◆ 静态配置                  │        │  ◆ 动态数据                  │
│  ◆ 视觉外观                  │        │  ◆ 运行逻辑                  │
│  ◆ 在注册表中唯一            │        │  ◆ 每个方块位置独立实例      │
│  ◆ newBlockEntity → 实体    │        │  ◆ saveAdditional → 存档     │
│     newBlockEntity          │        │  ◆ tick（A11 介绍）          │
└─────────────────────────────┘        └─────────────────────────────┘
```

**对应到我们项目中的真实代码**：

| 角色 | 真实示例 |
|---|---|
| `BlockEntityType` | `SolarBlockRegistration.BLOCK_ENTITY_SOLAR_BATTERY` |
| `Block` | `SolarBatteryBlock`（I / II / III 三个独立方块） |
| `BlockEntity` | `SolarBatteryBlockEntity` |

```text
【重要设计模式：多方块共用一个 BlockEntityType】

  BlockEntityType<SolarBatteryBlockEntity>
           │
     ┌─────┼─────┐
     ▼     ▼     ▼
  BATTERY_I BATTERY_II BATTERY_III
     │      │      │
     └──────┼──────┘
            ▼
     同一个 BlockEntity 类（参数从方块状态推断）

  → 好处：不需要为 3 个等级写 3 个 BlockEntity 类
  → 实现：在 BlockEntity 构造器中根据 state.getBlock() 判断等级
```

### 第三步：项目基类体系分析

**教学目的**：从 MC 源码出发，理解项目基类如何"继承标准 + 增加便利"。

#### 3.1 MC 官方基类 `BaseEntityBlock`

**源码文件**：`docs/minecraft-sources/net/minecraft/world/level/block/BaseEntityBlock.java`

```java
public abstract class BaseEntityBlock extends Block implements EntityBlock {
    public BaseEntityBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    // 要求子类提供自己的 MapCodec（数据驱动的方块配置序列化）
    @Override
    protected abstract MapCodec<? extends BaseEntityBlock> codec();

    // 方块事件 → 转发给 BlockEntity 的 triggerEvent
    @Override
    protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int b0, int b1) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        return blockEntity == null ? false : blockEntity.triggerEvent(b0, b1);
    }

    // 菜单界面（A12 详细讲）：尝试把 BlockEntity 转为 MenuProvider
    @Override
    protected @Nullable MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        return blockEntity instanceof MenuProvider ? (MenuProvider)blockEntity : null;
    }

    // ★ 核心辅助：创建类型安全的 ticker（A11 会深入讲）
    protected static <E extends BlockEntity, A extends BlockEntity> @Nullable BlockEntityTicker<A> createTickerHelper(
        BlockEntityType<A> actual, BlockEntityType<E> expected, BlockEntityTicker<? super E> ticker
    ) {
        return expected == actual ? (BlockEntityTicker<A>)ticker : null;
    }
}
```

`BaseEntityBlock` 做的事情非常克制：
1. 继承 `Block` 获得方块基本能力
2. 实现 `EntityBlock` 获得"持有方块实体"的能力
3. 提供事件转发、菜单支持、类型安全 ticker 辅助

#### 3.2 我们的基类 `BaseDirectionBlock`（全向可旋转方块基类）

**源码文件**：`src/main/java/com/solar_grimoire/common/block/base/BaseDirectionBlock.java`

```java
public abstract class BaseDirectionBlock extends BaseEntityBlock {

    // 声明：该方块拥有 FACING 属性（6 个方向：上/下/东/南/西/北）
    public static final EnumProperty<@NotNull Direction> FACING = BlockStateProperties.FACING;

    protected BaseDirectionBlock(Properties properties) {
        super(properties);
        // 设置默认朝向为 NORTH
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    // 把 FACING 属性注册到方块状态容器中
    @Override
    protected void createBlockStateDefinition(@NotNull StateDefinition.Builder<Block, @NotNull BlockState> builder) {
        builder.add(FACING);
    }

    // 放置时根据玩家视线方向决定正面朝向
    @Override
    public @NotNull BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getNearestLookingDirection().getOpposite());
    }

    // 返回 null 表示"本方块没有 BlockEntity"——由子类覆盖
    @Override
    public BlockEntity newBlockEntity(@NonNull BlockPos blockPos, @NonNull BlockState blockState) {
        return null;
    }
}
```

**为什么要这样分层？**

- `BaseEntityBlock`（MC 官方） → 声明"这是一个可以有实体的方块"
- `BaseDirectionBlock`（我们的） → 加上"它还能旋转"的便利
- `SolarBatteryBlock` / `SolarEnergyAccumulatorBlock`（业务类） → 加上"它有能量等级参数"的业务逻辑

#### 3.3 我们的基类 `BaseBlockEntity`

**源码文件**：`src/main/java/com/solar_grimoire/common/block/base/BaseBlockEntity.java`

```java
public abstract class BaseBlockEntity extends BlockEntity {

    protected BaseBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    // 统一的朝向读取
    public Direction getFacing() {
        BlockState state = getBlockState();
        if (state.getBlock() instanceof BaseDirectionBlock)
            return state.getValue(BaseDirectionBlock.FACING);
        if (state.getBlock() instanceof BaseRotatedBlock)
            return state.getValue(BaseRotatedBlock.FACING);
        return state.getValue(BaseVerticalBlock.FACING);
    }

    // ★ 区块加载阶段的客户端同步（全量数据快照）
    @Override
    public @NonNull CompoundTag getUpdateTag(HolderLookup.@NonNull Provider registries) {
        return saveCustomOnly(registries);
    }

    // ★ 运行时变化的客户端同步（数据包）
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
```

**这两个同步方法的意义**：

- `getUpdateTag`：区块（Chunk）第一次被客户端加载时，MC 会调用此方法，将所有 `saveAdditional` 中的数据打包给客户端。**这是客户端第一次"看见"方块实体的内容**。
- `getUpdatePacket`：运行时调用 `setChanged()` 后，服务端会用此方法创建一个数据包，广播给附近玩家。**这是运行期间"刷新"客户端显示的机制**。

> 💡 **好消息**：我们的 `BaseBlockEntity` 已经写好了这两个方法，子类自动继承，**不需要再写**。

### 第四步：创建 BlockEntity 类 — 太阳能量电池

**教学目的**：动手写一个完整的 BlockEntity，包含字段、构造器、NBT 读写。

#### 4.1 类结构总览

```java
// 继承自我们的 BaseBlockEntity，自动获得同步支持
public class SolarBatteryBlockEntity extends BaseBlockEntity {

    // ── 状态字段（需要持久化到磁盘） ───────────
    private long energy;        // 当前能量值（存盘）

    // ── 配置字段（由等级派生，不存盘） ─────────
    private long maxEnergy;     // 能量上限（来自 SolarBatteryLevel）
    private long energyPerTick; // 每 tick 回复量（来自 SolarBatteryLevel）

    // ── 构造器 ────────────────────────────
    // ...

    // ── NBT 读写 ──────────────────────────
    // ...

    // ── Tick 逻辑（A11 详细讲） ─────────────
    public void tick() { /* ... */ }
}
```

#### 4.2 构造器的两种写法

```java
// 【构造器 A】工厂函数用的 fallback 构造器
// 被 REGISTRY.blockEntity 的 (_, p, s) -> new SolarBatteryBlockEntity(p, s) 调用
// 不知道等级参数，需要从方块状态推断
public SolarBatteryBlockEntity(BlockPos pos, BlockState state) {
    super(SolarBlockRegistration.BLOCK_ENTITY_SOLAR_BATTERY.get(), pos, state);
    initializeFromBlock(state);  // ← 从方块状态推断等级
}

// 【构造器 B】直接注入参数版本（推荐在 newBlockEntity 中使用）
// 被 SolarBatteryBlock#newBlockEntity 调用，已知等级参数
public SolarBatteryBlockEntity(BlockPos pos, BlockState state, SolarBatteryLevel level) {
    super(SolarBlockRegistration.BLOCK_ENTITY_SOLAR_BATTERY.get(), pos, state);
    this.maxEnergy = level.getMaxEnergy();
    this.energyPerTick = level.getEnergyPerTick();
}

// 从方块状态推断等级（fallback 路径）
private void initializeFromBlock(BlockState state) {
    if (state.getBlock() instanceof SolarBatteryBlock block) {
        SolarBatteryLevel level = block.getBatteryLevel();
        this.maxEnergy = level.getMaxEnergy();
        this.energyPerTick = level.getEnergyPerTick();
    } else {
        // 如果方块类型意外不匹配（理论上不应发生），回退到最低等级
        this.maxEnergy = SolarBatteryLevel.I.getMaxEnergy();
        this.energyPerTick = SolarBatteryLevel.I.getEnergyPerTick();
    }
}
```

> 🎯 **关键决策**：`maxEnergy` / `energyPerTick` 为什么**不存盘**？
>
> 因为这两个值由等级决定，如果把它们写进 NBT，会产生两个问题：
> 1. 开发期调整了等级数值 → 旧存档的方块仍然使用老数值
> 2. 存档数据冗余：方块 id 已经能推导出这两个值

#### 4.3 NBT 读写（`saveAdditional` / `loadAdditional`）

**MC 官方源码** `BlockEntity.saveAdditional` / `loadAdditional`：

```java
// 基类版本默认是空实现（仅处理 NeoForgeData 和 Attachments）
protected void saveAdditional(ValueOutput output) {
    if (this.customPersistentData != null)
        output.store("NeoForgeData", CompoundTag.CODEC, this.customPersistentData.copy());
    // ...
}

protected void loadAdditional(ValueInput input) {
    input.read("NeoForgeData", CompoundTag.CODEC).ifPresent(neoData -> this.customPersistentData = neoData);
    // ...
}
```

**子类需要覆盖并加入自己的字段**：

```java
private static final String TAG_ENERGY = "Energy";

@Override
protected void saveAdditional(@NotNull ValueOutput output) {
    super.saveAdditional(output);  // 先调父类：保存 NeoForgeData / Attachments
    // 写入我们的自定义数据：使用嵌套 CompoundTag
    CompoundTag tag = new CompoundTag();
    tag.putLong(TAG_ENERGY, energy);
    output.store("SolarBatteryData", CompoundTag.CODEC, tag);
}

@Override
protected void loadAdditional(@NotNull ValueInput input) {
    super.loadAdditional(input);  // 先调父类：读 NeoForgeData / Attachments
    // 读取我们的自定义数据
    CompoundTag tag = input.read("SolarBatteryData", CompoundTag.CODEC)
            .orElse(new CompoundTag());
    if (tag.contains(TAG_ENERGY)) {
        this.energy = tag.getLongOr(TAG_ENERGY, 0L);
    }
}
```

**ValueInput / ValueOutput API 要点**：

```java
// 写数据：output.store(key, codec, value)
output.store("Energy", Codec.INT, energy);

// 读数据：input.read(key, codec) → Optional<V>
input.read("Energy", Codec.INT).ifPresent(val -> this.energy = val);
```

> 💡 **关于 `super.saveAdditional(output)`**：虽然当前版本的父类实现似乎只处理 `customPersistentData` 和 `attachments`，但**保持 `super` 调用是良好实践**。MC 未来版本可能会在基类中加入新字段，不调 super 就会丢失。

### 第五步：注册 BlockEntityType

**教学目的**：使用 RegistryLib 的 `blockEntity` API 完成注册，并通过 `validBlock` 绑定方块。

#### 5.1 完整的注册代码

**源码位置**：`src/main/java/com/solar_grimoire/common/block/SolarBlockRegistration.java`

```java
// ① 注册 3 个等级的方块（在 blockEntity 之前注册，因为 validBlock 需要它们）
public static final BlockEntry<SolarBatteryBlock> SOLAR_BATTERY_I = REGISTRY
        .block("solar_battery_i", props -> new SolarBatteryBlock(SolarBatteryLevel.I, props))
        .langCn("太阳能量电池 I")
        .lang("Solar Energy Battery I")
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(p -> p.strength(3.0F, 6.0F).sound(SoundType.METAL).lightLevel((_) -> 8))
        .defaultItemTab(TAB_SOLAR_GRIMOIRE.getKey())
        .defaultLoot()
        .simpleItem()
        .register();

// SOLAR_BATTERY_II 和 SOLAR_BATTERY_III 类似 ...

// ② 注册 BlockEntityType，并绑定 3 个方块
public static final BlockEntityTypeEntry<SolarBatteryBlockEntity> BLOCK_ENTITY_SOLAR_BATTERY =
        REGISTRY.blockEntity(REGISTRY, "solar_battery",
                // 工厂函数：MC 需要一个能创建 BlockEntity 的工厂（带 pos+state 参数）
                // 注意这里使用 fallback 构造器（pos, state），因为 MC 不知道等级参数
                (_, p, s) -> new SolarBatteryBlockEntity(p, s))
            // validBlock 把 3 个方块都绑定到同一 BlockEntityType
            .validBlock(SOLAR_BATTERY_I)
            .validBlock(SOLAR_BATTERY_II)
            .validBlock(SOLAR_BATTERY_III)
            .register();
```

#### 5.2 为什么工厂函数是 `(_, p, s) -> new SolarBatteryBlockEntity(p, s)`？

```text
MC 在两个地方会调用这个工厂：

1. 玩家放置方块时：
   Level.setBlock → 通过方块的 BlockEntityType 创建新实体
   → 调用 factory(BlockEntityType, BlockPos, BlockState)
   → 我们返回 new SolarBatteryBlockEntity(pos, state)

2. 从存档加载区块时：
   ChunkSerializer 读取 NBT → 从 NBT 中找到 BlockEntityType id
   → 通过 type.create(pos, state) 创建实体
   → 同样走我们的 fallback 构造器

这两种情况 MC 都**不直接知道具体的等级参数**，所以使用 fallback 构造器，
由我们的 initializeFromBlock(state) 从方块状态推断等级。
```

> 🎯 **关于 validBlock**：MC 的 BlockEntityType 有一个 `validBlocks` 集合。当你尝试在某个方块位置放置该类型的 BlockEntity 时，MC 会检查方块是否在 validBlocks 中。通过 `.validBlock(X)` 把 3 个方块都加进去。

### 第六步：绑定方块与方块实体 — `newBlockEntity`

**教学目的**：理解 `newBlockEntity` 的作用，为什么放在 Block 而不是 BlockEntity 中。

在 `SolarBatteryBlock` 中：

```java
@Override
public BlockEntity newBlockEntity(@NonNull BlockPos pos, @NonNull BlockState state) {
    // 方块知道自己的等级，所以能调用直接注入参数的构造器 B
    return new SolarBatteryBlockEntity(pos, state, level);
}
```

**为什么放在 Block 里？** 因为 `newBlockEntity` 是 `EntityBlock` 接口的方法。MC 的流程是：**先决定方块（BlockState）→ 然后问方块"你需要什么实体"**。这个顺序决定了绑定位置必须在 Block 中。

```text
放置流程：
  Level.setBlock(...) → 放置方块到位置
    ↓
  检查方块是否实现 EntityBlock（即继承 BaseEntityBlock 或类似）
    ↓
  调用 block.newBlockEntity(pos, state) → 获取 BlockEntity
    ↓
  调用 level.setBlockEntity(blockEntity) → 实体与方块位置绑定
```

### 第七步：`setChanged()` 的重要性

**教学目的**：理解"修改了 BlockEntity 的字段后必须做什么"。

在 BlockEntity 中修改任何字段后：

```java
energy += energyPerTick;
setChanged();  // ← 必须调用！
```

**`setChanged()` 的三条职责链**：

```text
1. level.blockEntityChanged(worldPosition)
   → 标记方块"脏了"，服务端会在合适时机把数据写回磁盘
   → 触发 getUpdatePacket() 创建同步数据包，发送给附近客户端

2. level.updateNeighbourForOutputSignal(...)
   → 如果方块被红石比较器等"输出信号探测器"探测，通知它们刷新信号
   → 这是比较器能"读取方块内部状态"的机制（虽然我们当前电池不使用）

3. 通知 NeoForge 能力系统：数据可能已变化，如有需要同步能力数据
```

> ⚠️ **不要漏写 `setChanged()`**：如果修改了字段但忘了调用，结果是"服务端计算正确，重启游戏后能量回到老值"。这是新手最常犯的错误之一。

---

## 完整代码清单（可复制粘贴）

### SolarBatteryLevel.java（等级枚举）

```java
public enum SolarBatteryLevel {
    I(50000, 1),
    II(600000, 3),
    III(20000000, 5);

    @Getter
    private final long maxEnergy;
    @Getter
    private final long energyPerTick;

    SolarBatteryLevel(long maxEnergy, long energyPerTick) {
        this.maxEnergy = maxEnergy;
        this.energyPerTick = energyPerTick;
    }
}
```

### SolarBatteryBlock.java（方块类）

```java
/**
 * 太阳能量电池方块。
 * ----------------------------------------------------------------------------
 * 一种无需环境条件即可自动充能的储能方块，共有 3 个等级（I / II / III）。
 * 与 SolarEnergyAccumulatorBlock 不同，电池不依赖白天、露天或晴朗天气。
 * 方块继承于 BaseDirectionBlock，具有全向朝向属性。
 * ----------------------------------------------------------------------------
 */
public class SolarBatteryBlock extends BaseDirectionBlock {

    private final SolarBatteryLevel level;

    public SolarBatteryBlock(SolarBatteryLevel level, Properties properties) {
        super(properties);
        this.level = level;
    }

    private static final MapCodec<SolarBatteryBlock> CODEC = simpleCodec(
            props -> new SolarBatteryBlock(SolarBatteryLevel.I, props));

    @Override
    protected @NonNull MapCodec<? extends BaseDirectionBlock> codec() {
        return CODEC;
    }

    public SolarBatteryLevel getBatteryLevel() {
        return level;
    }

    @Override
    public BlockEntity newBlockEntity(@NonNull BlockPos pos, @NonNull BlockState state) {
        return new SolarBatteryBlockEntity(pos, state, level);
    }

    /**
     * 方块 tick 调度器：只在服务端调度，客户端不参与能量计算。
     */
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, @NonNull BlockState state, @NonNull BlockEntityType<T> type) {
        if (level.isClientSide()) return null;
        return (_, _, _, entity) -> {
            if (entity instanceof SolarBatteryBlockEntity batteryEntity) {
                batteryEntity.tick();
            }
        };
    }
}
```

### SolarBatteryBlockEntity.java（方块实体类）

```java
/**
 * 太阳能量电池方块实体。
 * ----------------------------------------------------------------------------
 * 保存电池的当前能量值，并在服务端每 tick 检查环境条件后累积能量。
 * 能量上限与每 tick 增量由 SolarBatteryLevel 派生，不单独存盘。
 * <p>
 * 产能特点：与聚能器不同，电池不依赖天气/昼夜/遮挡条件。
 * ----------------------------------------------------------------------------
 */
public class SolarBatteryBlockEntity extends BaseBlockEntity {

    /** NBT 键名：当前能量值（唯一需要持久化的字段） */
    private static final String TAG_ENERGY = "Energy";

    /** 天空光照阈值（0-15，达到该值才显示充能粒子效果） */
    private static final int SKY_BRIGHTNESS_THRESHOLD = 10;

    /** 粒子生成间隔（每 N 个 tick 生成一次） */
    private static final long PARTICLE_INTERVAL = 5L;

    /** 融冰检查间隔（每 N 个 tick 检查一次） */
    private static final long MELT_CHECK_INTERVAL = 80L;

    /** 融冰半径上限 */
    private static final int MAX_MELT_RADIUS = 6;

    @Getter
    private long energy;

    @Getter
    private long maxEnergy = -1L;

    @Getter
    private long energyPerTick;

    /** 兼容 BlockEntityType.Builder 的通用构造器（fallback 路径） */
    public SolarBatteryBlockEntity(BlockPos pos, BlockState state) {
        super(SolarBlockRegistration.BLOCK_ENTITY_SOLAR_BATTERY.get(), pos, state);
    }

    /** 带等级参数构造器（由 Block.newBlockEntity 调用，直接注入等级参数） */
    public SolarBatteryBlockEntity(BlockPos pos, BlockState state, SolarBatteryLevel level) {
        super(SolarBlockRegistration.BLOCK_ENTITY_SOLAR_BATTERY.get(), pos, state);
        this.maxEnergy = level.getMaxEnergy();
        this.energyPerTick = level.getEnergyPerTick();
    }

    /**
     * 从当前方块状态重新派生等级参数（用于 fallback 路径加载存档后）。
     * 如果方块不在世界中或类型不匹配，回退到最低等级 I。
     */
    private void ensureInitialized() {
        if (level != null) {
            BlockState currentState = level.getBlockState(worldPosition);
            if (currentState.getBlock() instanceof SolarBatteryBlock block) {
                SolarBatteryLevel lvl = block.getBatteryLevel();
                this.maxEnergy = lvl.getMaxEnergy();
                this.energyPerTick = lvl.getEnergyPerTick();
                return;
            }
        }
        this.maxEnergy = SolarBatteryLevel.I.getMaxEnergy();
        this.energyPerTick = SolarBatteryLevel.I.getEnergyPerTick();
    }

    /**
     * 保存自定义数据到磁盘，只保存 energy，等级参数由方块状态推断。
     */
    @Override
    protected void saveAdditional(@NonNull ValueOutput output) {
        super.saveAdditional(output);
        CompoundTag tag = new CompoundTag();
        tag.putLong(TAG_ENERGY, energy);
        output.store("SolarBatteryData", CompoundTag.CODEC, tag);
    }

    /**
     * 从磁盘读取自定义数据，加载后若 maxEnergy 无效则重新派生等级参数。
     */
    @Override
    protected void loadAdditional(@NonNull ValueInput input) {
        super.loadAdditional(input);
        CompoundTag tag = input.read("SolarBatteryData", CompoundTag.CODEC)
                .orElse(new CompoundTag());
        this.energy = tag.getLongOr(TAG_ENERGY, 0L);
        if (maxEnergy <= 0) ensureInitialized();
    }
}
```

### SolarBlockRegistration.java（注册代码）

```java
// 3 个等级的方块（仅展示 I，II/III 同理）
public static final BlockEntry<SolarBatteryBlock> SOLAR_BATTERY_I = REGISTRY
        .block("solar_battery_i", props -> new SolarBatteryBlock(SolarBatteryLevel.I, props))
        .langCn("太阳能量电池 I")
        .lang("Solar Energy Battery I")
        .initialProperties(() -> Blocks.IRON_BLOCK)
        .properties(p -> p.strength(3.0F, 6.0F).sound(SoundType.METAL).lightLevel((_) -> 8))
        .defaultItemTab(TAB_SOLAR_GRIMOIRE.getKey())
        .defaultLoot()
        .simpleItem()
        .register();

// BlockEntityType 注册
public static final BlockEntityTypeEntry<SolarBatteryBlockEntity> BLOCK_ENTITY_SOLAR_BATTERY =
        REGISTRY.blockEntity(REGISTRY, "solar_battery",
                (_, p, s) -> new SolarBatteryBlockEntity(p, s))
            .validBlock(SOLAR_BATTERY_I)
            .validBlock(SOLAR_BATTERY_II)
            .validBlock(SOLAR_BATTERY_III)
            .register();
```

---

## 避坑清单

| # | 坑点 | 说明 | 如何避免 |
|---|---|---|---|
| 1 | `setChanged()` 漏写 | 修改字段后忘了调用 setChanged，导致不存档/不同步 | 修改后立即调用 |
| 2 | 在 Block 中存动态数据 | Block 是单例，所有方块位置共享同一个字段值 | 始终把动态数据放在 BlockEntity 中 |
| 3 | `maxEnergy` 等配置值存盘 | 配置值由等级决定，存盘后修改等级对旧存档无效 | 从方块状态推断，不写入 NBT |
| 4 | 忘记 `super.saveAdditional` | 基类可能处理 NeoForgeData/Attachments | 始终第一行先调 `super` |
| 5 | 一个方块 → 一个 BlockEntityType | 3 个等级共用一个 Type 更简洁 | 用 `validBlock(X)` 多重绑定 |
| 6 | 在构造器中访问 `level` | BlockEntity 刚创建时 `level` 还是 `null` | 构造器只做字段初始化；如需访问 level，用 `onLoad()` 或 `tick()` |
| 7 | 忘记实现 `codec()` | `BaseEntityBlock` 要求提供 MapCodec | 返回一个 `simpleCodec(props -> ...)` 即可 |

---

## 下集预告（A11）

本集我们完成了 BlockEntity 的**注册 + 数据存储**，但方块实体还**不会动**。下集 A11 我们将通过 `getTicker` + `tick()` 让方块"活起来"：每秒自动恢复能量、根据能量比例生成粒子效果、融化附近的冰块。

```text
本集完成的拼图：
  ┌─ Block 注册（已有） ── BlockEntity 注册（本集新增）
  └─ newBlockEntity 绑定（本集新增）

下集完成：
  ┌─ getTicker 注册（A11 新增） ── tick() 动态逻辑（A11 新增）
  └─ level.addParticle 粒子效果（A11 新增）
     level.setBlock 融化冰块（A11 新增）
```