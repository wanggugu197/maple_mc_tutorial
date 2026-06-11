# Minecraft Block 类深度分析

## 一、类定义与继承体系

### 1.1 类签名

```java
public class Block extends BlockBehaviour implements ItemLike, net.neoforged.neoforge.common.extensions.IBlockExtension
```

### 1.2 继承与接口实现

| 类型 | 名称 | 作用 |
|------|------|------|
| 父类 | `BlockBehaviour` | 提供方块行为基础属性（硬度、抗性、材质等） |
| 接口 | `ItemLike` | 提供 `asItem()` 方法，返回对应的方块物品 |
| 接口 | `IBlockExtension` | NeoForge 扩展接口，提供额外功能 |

### 1.3 类层次结构

```
BlockBehaviour (抽象基类)
    └── Block (核心方块类)
            ├── FallingBlock (下落方块)
            ├── LiquidBlock (流体方块)
            ├── DoorBlock (门方块)
            ├── SlabBlock (台阶方块)
            ├── StairsBlock (楼梯方块)
            ├── ... (其他子类)
```

---

## 二、静态字段与常量

### 2.1 编解码器与注册表

```java
public static final MapCodec<Block> CODEC = simpleCodec(Block::new);
public static final IdMapper<BlockState> BLOCK_STATE_REGISTRY = net.neoforged.neoforge.registries.GameData.getBlockStateIDMap();
private static final Logger LOGGER = LogUtils.getLogger();
```

### 2.2 碰撞形状缓存

```java
private static final LoadingCache<VoxelShape, Boolean> SHAPE_FULL_BLOCK_CACHE = CacheBuilder.newBuilder()
    .maximumSize(512L)
    .weakKeys()
    .build(new CacheLoader<VoxelShape, Boolean>() {
        public Boolean load(VoxelShape shape) {
            return !Shapes.joinIsNotEmpty(Shapes.block(), shape, BooleanOp.NOT_SAME);
        }
    });
```

**设计意图**：缓存方块形状是否为完整方块的判断结果，提升渲染性能。

### 2.3 更新标志常量

| 常量 | 值 | 二进制 | 说明 |
|------|-----|--------|------|
| `UPDATE_NEIGHBORS` | 1 | 0001 | 更新相邻方块 |
| `UPDATE_CLIENTS` | 2 | 0010 | 通知客户端 |
| `UPDATE_INVISIBLE` | 4 | 0100 | 不可见更新 |
| `UPDATE_IMMEDIATE` | 8 | 1000 | 立即更新 |
| `UPDATE_KNOWN_SHAPE` | 16 | 10000 | 更新已知形状 |
| `UPDATE_SUPPRESS_DROPS` | 32 | 100000 | 禁止掉落 |
| `UPDATE_MOVE_BY_PISTON` | 64 | 1000000 | 活塞移动 |
| `UPDATE_SKIP_SHAPE_UPDATE_ON_WIRE` | 128 | 10000000 | 跳过红石线形状更新 |
| `UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS` | 256 | 100000000 | 跳过方块实体副作用 |
| `UPDATE_SKIP_ON_PLACE` | 512 | 1000000000 | 放置时跳过 |

### 2.4 组合更新标志

| 常量 | 值 | 说明 |
|------|-----|------|
| `UPDATE_NONE` | 260 | 无更新（256 + 4） |
| `UPDATE_ALL` | 3 | 更新邻居和客户端 |
| `UPDATE_ALL_IMMEDIATE` | 11 | 立即更新所有 |
| `UPDATE_SKIP_ALL_SIDEEFFECTS` | 816 | 跳过所有副作用 |

### 2.5 硬度常量

| 常量 | 值 | 说明 |
|------|-----|------|
| `INDESTRUCTIBLE` | -1.0F | 不可破坏（如基岩） |
| `INSTANT` | 0.0F | 瞬间破坏（如空气） |
| `UPDATE_LIMIT` | 512 | 更新递归深度限制 |

---

## 三、实例字段

```java
protected final StateDefinition<Block, BlockState> stateDefinition;
private BlockState defaultBlockState;
private @Nullable Item item;
private final Holder.Reference<Block> builtInRegistryHolder = BuiltInRegistries.BLOCK.createIntrusiveHolder(this);
```

| 字段 | 类型 | 说明 |
|------|------|------|
| `stateDefinition` | `StateDefinition<Block, BlockState>` | 方块状态定义，包含所有可能的属性组合 |
| `defaultBlockState` | `BlockState` | 默认方块状态 |
| `item` | `Item` | 对应的方块物品（懒加载） |
| `builtInRegistryHolder` | `Holder.Reference<Block>` | 注册表持有者 |

### 3.1 遮挡缓存（线程局部）

```java
private static final int CACHE_SIZE = 256;
private static final ThreadLocal<Object2ByteLinkedOpenHashMap<Block.ShapePairKey>> OCCLUSION_CACHE = ThreadLocal.withInitial(() -> {
    Object2ByteLinkedOpenHashMap<Block.ShapePairKey> map = new Object2ByteLinkedOpenHashMap<>(256, 0.25F) {
        @Override
        protected void rehash(int newN) { }  // 禁用重哈希，提升性能
    };
    map.defaultReturnValue((byte)127);
    return map;
});
```

**设计亮点**：使用 ThreadLocal 保证线程安全，禁用重哈希避免性能抖动，默认返回 127 表示未缓存。

---

## 四、构造函数

```java
public Block(BlockBehaviour.Properties properties) {
    super(properties);
    StateDefinition.Builder<Block, BlockState> builder = new StateDefinition.Builder<>(this);
    this.createBlockStateDefinition(builder);
    this.stateDefinition = builder.create(Block::defaultBlockState, BlockState::new);
    this.registerDefaultState(this.stateDefinition.any());
    if (SharedConstants.IS_RUNNING_IN_IDE && false) {
        String className = this.getClass().getSimpleName();
        if (!className.endsWith("Block")) {
            LOGGER.error("Block classes should end with Block and {} doesn't.", className);
        }
    }
}
```

**初始化流程**：
1. 调用父类构造函数，初始化行为属性
2. 创建状态定义构建器
3. 调用 `createBlockStateDefinition()` 让子类添加属性
4. 构建状态定义
5. 注册默认状态

---

## 五、核心方法详解

### 5.1 状态管理

#### 获取/注册状态

```java
protected final void registerDefaultState(BlockState state) {
    this.defaultBlockState = state;
}

public final BlockState defaultBlockState() {
    return this.defaultBlockState;
}

public StateDefinition<Block, BlockState> getStateDefinition() {
    return this.stateDefinition;
}
```

#### 状态属性复制

```java
public final BlockState withPropertiesOf(BlockState source) {
    BlockState result = this.defaultBlockState();
    for (Property<?> property : source.getBlock().getStateDefinition().getProperties()) {
        if (result.hasProperty(property)) {
            result = copyProperty(source, result, property);
        }
    }
    return result;
}
```

### 5.2 方块状态ID转换

```java
public static int getId(@Nullable BlockState blockState) {
    if (blockState == null) {
        return 0;
    } else {
        int id = BLOCK_STATE_REGISTRY.getId(blockState);
        return id == -1 ? 0 : id;
    }
}

public static BlockState stateById(int idWithData) {
    BlockState state = BLOCK_STATE_REGISTRY.byId(idWithData);
    return state == null ? Blocks.AIR.defaultBlockState() : state;
}
```

### 5.3 物品转换

```java
@Override
public Item asItem() {
    if (this.item == null) {
        this.item = Item.byBlock(this);
    }
    return this.item;
}

public static Block byItem(@Nullable Item item) {
    return item instanceof BlockItem ? ((BlockItem)item).getBlock() : Blocks.AIR;
}
```

### 5.4 形状辅助方法

| 方法 | 功能 |
|------|------|
| `box(double minX, double minY, double minZ, double maxX, double maxY, double maxZ)` | 创建方块形状（1/16 单位） |
| `boxes(int endInclusive, IntFunction<VoxelShape>)` | 创建形状数组 |
| `cube(double size)` | 创建立方体形状 |
| `cube(double sizeX, double sizeY, double sizeZ)` | 创建指定尺寸立方体 |
| `column(double sizeXZ, double minY, double maxY)` | 创建柱体形状 |
| `boxZ(double sizeXY, double minZ, double maxZ)` | 创建 Z 轴方向的盒子 |

### 5.5 渲染判断

```java
public static boolean shouldRenderFace(BlockGetter level, BlockPos pos, BlockState state, BlockState neighborState, Direction direction) {
    VoxelShape occluder = neighborState.getFaceOcclusionShape(direction.getOpposite());
    if (occluder == Shapes.block()) {
        return false;  // 完全遮挡
    } else if (state.skipRendering(neighborState, direction)) {
        return false;  // 跳过渲染
    } else if (neighborState.hidesNeighborFace(...) && state.supportsExternalFaceHiding()) {
        return false;  // 隐藏相邻面
    } else if (occluder == Shapes.empty()) {
        return true;   // 完全透明
    } else {
        // 使用缓存判断
        Block.ShapePairKey key = new Block.ShapePairKey(shape, occluder);
        // ... 缓存查找逻辑
    }
}
```

**渲染优化策略**：使用 `OCCLUSION_CACHE` 缓存形状对的遮挡判断结果，避免重复计算。

### 5.6 掉落系统

#### 获取掉落物

```java
public static List<ItemStack> getDrops(BlockState state, ServerLevel level, BlockPos pos, @Nullable BlockEntity blockEntity) {
    LootParams.Builder params = new LootParams.Builder(level)
        .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
        .withParameter(LootContextParams.TOOL, ItemStack.EMPTY)
        .withOptionalParameter(LootContextParams.BLOCK_ENTITY, blockEntity);
    return state.getDrops(params);
}

public static List<ItemStack> getDrops(
    BlockState state, ServerLevel level, BlockPos pos, @Nullable BlockEntity blockEntity, 
    @Nullable Entity breaker, ItemInstance tool
) {
    // 带工具和破坏者信息的版本
}
```

#### 掉落资源

```java
public static void dropResources(BlockState state, Level level, BlockPos pos, 
    @Nullable BlockEntity blockEntity, @Nullable Entity breaker, ItemStack tool) {
    if (level instanceof ServerLevel serverLevel) {
        beginCapturingDrops();
        getDrops(state, serverLevel, pos, blockEntity, breaker, tool)
            .forEach(stack -> popResource(level, pos, stack));
        List<ItemEntity> captured = stopCapturingDrops();
        net.neoforged.neoforge.common.CommonHooks.handleBlockDrops(...);
    }
}
```

**NeoForge 集成**：通过 `beginCapturingDrops()` / `stopCapturingDrops()` 捕获掉落物，允许钩子修改掉落行为。

#### 弹出物品

```java
public static void popResource(Level level, BlockPos pos, ItemStack itemStack) {
    double halfHeight = EntityType.ITEM.getHeight() / 2.0;
    RandomSource random = level.getRandom();
    double x = pos.getX() + 0.5 + Mth.nextDouble(random, -0.25, 0.25);
    double y = pos.getY() + 0.5 + Mth.nextDouble(random, -0.25, 0.25) - halfHeight;
    double z = pos.getZ() + 0.5 + Mth.nextDouble(random, -0.25, 0.25);
    popResource(level, () -> new ItemEntity(level, x, y, z, itemStack), itemStack);
}
```

### 5.7 经验掉落

```java
public void popExperience(ServerLevel level, BlockPos pos, int amount) {
    if (level.getGameRules().get(GameRules.BLOCK_DROPS) && !level.restoringBlockSnapshots) {
        ExperienceOrb.award(level, Vec3.atCenterOf(pos), amount);
    }
}

protected void tryDropExperience(ServerLevel level, BlockPos pos, ItemStack tool, IntProvider xpRange) {
    int experience = EnchantmentHelper.processBlockExperience(level, tool, xpRange.sample(level.getRandom()));
    if (experience > 0) {
        this.popExperience(level, pos, experience);
    }
}
```

### 5.8 方块更新

```java
public static BlockState updateFromNeighbourShapes(BlockState state, LevelAccessor level, BlockPos pos) {
    BlockState newState = state;
    BlockPos.MutableBlockPos neighbourPos = new BlockPos.MutableBlockPos();
    for (Direction direction : UPDATE_SHAPE_ORDER) {
        neighbourPos.setWithOffset(pos, direction);
        newState = newState.updateShape(level, level, pos, direction, neighbourPos, 
            level.getBlockState(neighbourPos), level.getRandom());
    }
    return newState;
}

public static void updateOrDestroy(BlockState blockState, BlockState newState, 
    LevelAccessor level, BlockPos blockPos, @Block.UpdateFlags int updateFlags, int updateLimit) {
    if (newState != blockState) {
        if (newState.isAir()) {
            if (!level.isClientSide()) {
                level.destroyBlock(blockPos, (updateFlags & 32) == 0, null, updateLimit);
            }
        } else {
            level.setBlock(blockPos, newState, updateFlags & -33, updateLimit);
        }
    }
}
```

### 5.9 玩家交互

```java
public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state, 
    @Nullable BlockEntity blockEntity, ItemStack destroyedWith) {
    player.awardStat(Stats.BLOCK_MINED.get(this));
    player.causeFoodExhaustion(0.005F);
    dropResources(state, level, pos, blockEntity, player, destroyedWith);
}

public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
    this.spawnDestroyParticles(level, player, pos, state);
    if (state.is(BlockTags.GUARDED_BY_PIGLINS) && level instanceof ServerLevel serverLevel) {
        PiglinAi.angerNearbyPiglins(serverLevel, player, false);
    }
    level.gameEvent(GameEvent.BLOCK_DESTROY, pos, GameEvent.Context.of(player, state));
    return state;
}
```

### 5.10 实体交互

```java
public void stepOn(Level level, BlockPos pos, BlockState onState, Entity entity) {
    // 实体踩上方块时调用
}

public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, double fallDistance) {
    entity.causeFallDamage(fallDistance, 1.0F, entity.damageSources().fall());
}

public void updateEntityMovementAfterFallOn(BlockGetter level, Entity entity) {
    entity.setDeltaMovement(entity.getDeltaMovement().multiply(1.0, 0.0, 1.0));
}
```

### 5.11 属性获取

```java
public float getFriction() {
    return this.friction;
}

public float getSpeedFactor() {
    return this.speedFactor;
}

public float getJumpFactor() {
    return this.jumpFactor;
}

public boolean hasDynamicShape() {
    return this.dynamicShape;
}
```

---

## 六、内部类

### 6.1 ShapePairKey（记录类）

```java
private record ShapePairKey(VoxelShape first, VoxelShape second) {
    @Override
    public boolean equals(Object o) {
        return o instanceof Block.ShapePairKey that 
            && this.first == that.first 
            && this.second == that.second;
    }

    @Override
    public int hashCode() {
        return System.identityHashCode(this.first) * 31 + System.identityHashCode(this.second);
    }
}
```

**设计特点**：使用引用相等性判断（`==`）而非值相等性，配合弱引用缓存使用。

### 6.2 UpdateFlags（注解）

```java
@Retention(RetentionPolicy.CLASS)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.LOCAL_VARIABLE, 
         ElementType.METHOD, ElementType.TYPE_USE})
public @interface UpdateFlags {
}
```

**用途**：标记更新标志参数，用于静态分析和文档生成。

---

## 七、BlockBehaviour.Properties 内部类

### 7.1 核心属性

`BlockBehaviour.Properties` 是方块属性的配置类，继承自 `BlockBehaviour.BaseProperties`。

| 属性 | 类型 | 说明 |
|------|------|------|
| `soundType` | `SoundType` | 方块音效类型 |
| `lightEmission` | `IntSupplier` | 发光强度（0-15） |
| `friction` | `float` | 摩擦系数 |
| `speedFactor` | `float` | 移动速度系数 |
| `jumpFactor` | `float` | 跳跃高度系数 |
| `dynamicShape` | `boolean` | 是否动态形状 |
| `noCollission` | `boolean` | 是否无碰撞 |
| `instabreak` | `boolean` | 是否瞬间破坏 |
| `requiresCorrectToolForDrops` | `boolean` | 是否需要正确工具才能掉落 |

### 7.2 常用配置方法

```java
// 设置硬度和抗性
Properties strength(float hardness, float resistance)

// 设置硬度（抗性 = 硬度 * 5）
Properties strength(float hardness)

// 不可破坏（硬度=-1，抗性=-1）
Properties noOcclusion()

// 设置发光强度
Properties lightLevel(IntSupplier emission)

// 设置音效类型
Properties sound(SoundType soundType)

// 设置摩擦系数
Properties friction(float friction)

// 设置速度系数
Properties speedFactor(float speedFactor)

// 设置跳跃系数
Properties jumpFactor(float jumpFactor)

// 动态形状
Properties dynamicShape()

// 无碰撞
Properties noCollission()

// 需要正确工具
Properties requiresCorrectToolForDrops()
```

### 7.3 创建方块示例

```java
// 创建普通石头方块
new Block(BlockBehaviour.Properties.of()
    .strength(1.5F, 6.0F)
    .sound(SoundType.STONE));

// 创建发光方块
new Block(BlockBehaviour.Properties.of()
    .strength(0.5F)
    .lightLevel(state -> 15)  // 最大亮度
    .sound(SoundType.GLASS));

// 创建无碰撞方块
new Block(BlockBehaviour.Properties.of()
    .noCollission()
    .instabreak()
    .sound(SoundType.WOOD));
```

---

## 八、架构设计亮点

### 8.1 状态模式

方块状态通过 `StateDefinition` 管理，支持多种属性组合：

```java
// 台阶方块可能的状态
// - half: TOP / BOTTOM
// - waterlogged: true / false
// - facing: NORTH / SOUTH / EAST / WEST
```

### 8.2 缓存优化

- **形状缓存**：`SHAPE_FULL_BLOCK_CACHE` 缓存完整方块判断
- **遮挡缓存**：`OCCLUSION_CACHE` 缓存面遮挡判断，线程局部存储

### 8.3 组合优于继承

通过 `BlockBehaviour.Properties` 配置属性，避免大量子类重复代码。

### 8.4 NeoForge 集成

- `IBlockExtension` 接口提供 Forge 扩展
- 掉落捕获机制允许钩子修改掉落行为

---

## 九、典型使用场景

### 9.1 创建自定义方块

```java
public static final RegistryObject<Block> EXAMPLE_BLOCK = BLOCKS.register("example_block",
    () -> new Block(BlockBehaviour.Properties.of(Material.STONE)
        .strength(2.0F, 10.0F)
        .sound(SoundType.STONE)));
```

### 9.2 创建带状态的方块

```java
public class CustomSlabBlock extends SlabBlock {
    public CustomSlabBlock() {
        super(BlockBehaviour.Properties.of(Material.WOOD)
            .strength(2.0F)
            .sound(SoundType.WOOD));
    }
    
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(TYPE, WATERLOGGED, FACING);  // 添加状态属性
    }
}
```

### 9.3 处理方块破坏

```java
@Override
public void playerDestroy(Level level, Player player, BlockPos pos, 
    BlockState state, @Nullable BlockEntity blockEntity, ItemStack destroyedWith) {
    super.playerDestroy(level, player, pos, state, blockEntity, destroyedWith);
    
    // 自定义掉落逻辑
    if (player.getItemInHand(EquipmentSlot.MAINHAND).is(Items.DIAMOND_PICKAXE)) {
        popResource(level, pos, new ItemStack(Items.DIAMOND));
    }
}
```

---

## 十、总结

`Block` 类是 Minecraft 方块系统的核心，通过以下设计实现了高灵活性和性能：

1. **状态管理**：`StateDefinition` 支持多种属性组合
2. **缓存策略**：形状和遮挡判断的多级缓存
3. **配置化**：`Properties` 类提供灵活的属性配置
4. **可扩展性**：通过继承和组合实现自定义方块
5. **NeoForge 兼容**：无缝集成 Forge 扩展系统

这种架构使得开发者可以轻松创建各种自定义方块，从简单的静态方块到复杂的动态交互方块。