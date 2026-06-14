# A9 · DataComponent 与 ItemAttachment：数据 vs 行为 — 双轨架构详解

> **适用版本**: NeoForge 26.1.x
> **关联前集**: A7（ComponentItem 组件化）、A8（Item.Properties 与 DataComponent）

---

## 需求分析

```text
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
原始描述："讲解 DataComponent 与 ItemAttachment 的功能差异，分析部分二者都可以实现、
部分 DataComponent 实现更好、部分 ItemAttachment 实现更好的场景"

├─ 集编号：A9
├─ 核心主题：DataComponent（数据组件）vs ItemAttachment（行为附件）的定位差异与协作方案
├─ 预期受众：已完成 A7（ComponentItem）和 A8（Properties/DataComponent）的模组开发者
├─ 前置知识：Item.Properties 配置体系、ComponentItem + Attachment 挂载机制
├─ 技术难度：★★★☆☆（中级）
│   - 需要理解两套系统的设计思路
│   - 需要建立"数据 vs 行为"的分层架构认知
├─ 预期时长：5-7 分钟
├─ 前置条件：已完成 A7 和 A8，理解 ComponentItem 的 attach 机制和 DataComponent 原型-补丁模型
├─ 已有素材：代码示例、对比表格、协作架构图
└─ 交付目标：图文内容稿（本文件）
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
```

---

## 教学目标

```text
【A9 集 教学目标】
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
知识目标：
  ✓ 理解 DataComponent 的"数据容器"定位与 ItemAttachment 的"行为扩展器"定位
  ✓ 掌握两套系统的核心差异：序列化能力、运行机制、扩展方式
  ✓ 理解"二者都能实现"场景下的正确选型原则
  ✓ 理解哪些场景 DataComponent 做得更好、哪些 ItemAttachment 做得更好

能力目标：
  ✓ 能够根据需求场景，正确判断使用 DataComponent 还是 ItemAttachment
  ✓ 能够在实际项目中合理分工：数据归 DataComponent，行为归 Attachment
  ✓ 能够正确实现二选一场景下的两种方案，并理解各自的优劣
  ✓ 能够设计出 DataComponent + Attachment 分层协作的高质量代码

情感目标：
  ✓ 建立"数据与行为分离"的架构设计理念
  ✓ 理解"没有万能方案，只有适合场景的方案"的设计哲学
  ✓ 为后续自定义 DataComponent 类型和复杂 Attachment 开发打下理论基础
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
```

---

## 知识点图谱

```text
【A9 集 知识点图谱】
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
一级目录                        二级目录                          三级目录
───────────────────────────────────────────────────────────────────────────────
1. 系统定位对比                1.1 DataComponent 的定位          1.1.1 数据载体
                                   (源自 A8)                    1.1.2 属性配置表
                                                                 1.1.3 持久化 & 网络同步
                              1.2 ItemAttachment 的定位         1.2.1 行为/逻辑载体
                                   (源自 A7)                    1.2.2 事件处理器
                                                                 1.2.3 纯内存逻辑
                              1.3 核心结论                      1.3.1 互补而非竞争
                                                                 1.3.2 分层而非替代

2. 全维度详细对比              2.1 核心定位与承载内容
                              2.2 初始化时机与生命周期
                              2.3 扩展方式与约束
                              2.4 序列化与网络同步能力
                              2.5 性能开销

3. 场景一：二者都可以实现        3.1 挖掘速度的两种实现            3.1.1 DataComponent: TOOL 组件
                                                                 3.1.2 Attachment: getDestroySpeed
                              3.2 右键交互的两种实现             3.2.1 DataComponent: CONSUMABLE
                                                                 3.2.2 Attachment: use / useOn
                              3.3 选型原则                      3.3.1 静态配置 → DataComponent
                                                                 3.3.2 动态逻辑 → Attachment

4. 场景二：DataComponent 更好   4.1 需要存档/联机的数据
                              4.2 物品固有属性
                              4.3 大批量物品的默认值管理
                              4.4 总结：DataComponent 的优势区间

5. 场景三：ItemAttachment 更好  5.1 复杂交互逻辑
                              5.2 多物品复用的行为模块
                              5.3 动态运行时覆写
                              5.4 事件回调与特效
                              5.5 总结：ItemAttachment 的优势区间

6. 协作方案与最佳实践          6.1 强制分工原则
                              6.2 实战组合案例
                              6.3 综合示例：自定义斧头
                              6.4 避坑清单
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
```

---

## 主体内容

---

### 第一步：引入 — 从 A7 和 A8 出发，引出新问题

> **教学目的**：串联前两集知识，引出"两套系统如何选择"的核心问题。

通过 A7 我们学习了 ComponentItem + ItemAttachment —— 一个将行为逻辑拆分为独立附件的框架。通过 A8 我们深入了 Item.Properties 和 DataComponent —— 一个统一管理物品数据的组件系统。

这两集分别介绍了两套强大的系统，但大家有没有想过——

**它们之间是什么关系？**

```
A7 学的 ComponentItem → 负责"行为"：右键做什么、交互时触发什么效果
A8 学的 DataComponent → 负责"数据"：物品有什么属性、能堆叠多少、耐久多少
```

- 能不能用 DataComponent 来实现行为？
- 能不能用 Attachment 来存储数据？
- 有些功能好像两套都能做，到底该用哪个？

**本集我们就来系统对比这两套系统，理清各自的定位、优势与协作方式。**

---

### 第二步：两套系统的定位差异

> **教学目的**：先建立"本质不同"的认知，再展开具体对比。

#### 2.1 DataComponent — 数据载体

DataComponent 的核心定位是 **物品的"属性表"**：

- 存放**静态/动态属性、配置、状态数据**
- 所有数据自带 `Codec` 和 `StreamCodec`，自动处理存档和网络同步
- 由 MC 原版官方体系强力管控，类型安全、自动序列化

```java
// DataComponent = 定义物品"是什么"
new Item.Properties()
    .component(DataComponents.MAX_STACK_SIZE, 16)   // 可堆叠 16 个
    .component(DataComponents.RARITY, Rarity.EPIC)   // 稀有度是史诗
    .component(DataComponents.TOOL, toolComponent)   // 工具属性
```

#### 2.2 ItemAttachment — 行为/逻辑载体

ItemAttachment 的核心定位是 **物品的"事件处理器"**：

- 接管 `Item` 的方法回调、交互事件、运行时自定义逻辑
- **纯内存逻辑**，不写入存档、不参与网络同步
- 由自研框架管理，纯 Java 继承 + 方法重写

```java
// ItemAttachment = 定义物品"做什么"
new SolarOreDiffuserAttachment(level)
    // 重写 useOn() → 右键矿石时执行区域扩散逻辑
    // 重写 inventoryTick() → 每 tick 检查是否需要充能
```

#### 2.3 核心结论

两套系统**定位完全不同、互补而非冲突**：

| 系统 | 定位 | 核心角色 |
|------|------|----------|
| **DataComponent** | **数据载体** | 物品的「属性表」—— 存放静态/动态属性、配置、状态 |
| **ItemAttachment** | **行为/逻辑载体** | 物品的「事件处理器」—— 接管方法回调、交互事件、运行时自定义逻辑 |

> 💡 **理解关键**：DataComponent 管"数据是什么"，Attachment 管"数据怎么用"。

---

### 第三步：全维度详细对比

> **教学目的**：系统梳理两套系统在所有关键维度上的差异。

| 对比维度 | DataComponent | ItemAttachment |
|----------|---------------|----------------|
| **核心定位** | 数据容器、属性配置表 | 逻辑容器、事件处理器、方法委托器 |
| **承载内容** | 数值、状态、配置、标记 | 函数、回调、交互逻辑、事件处理 |
| **操作对象** | `Item`（原型）、`ItemStack`（实例） | `ExtComponentItem`（物品实例） |
| **初始化时机** | 物品注册阶段（`Item.Properties`）构造时确定 | 物品实例构造后通过 `attach()` 动态挂载 |
| **扩展方式** | 注册 `DataComponentType`，遵循 MC 编解码规范 | 继承 `ExtItemAttachment`，重写接口方法 |
| **运行触发** | 被动：原生 Item 方法主动读取组件数据 | 主动：拦截 Item 原生方法，执行附件回调 |
| **同类型数量** | 同类型组件唯一，不可重复 | 支持多个同功能附件叠加 |
| **序列化/存档** | ✅ **完全支持** — 内置 Codec 自动处理 | ❌ **不支持** — 纯内存逻辑 |
| **网络同步** | ✅ **原生支持** — StreamCodec 自动同步 | ❌ **不参与同步** |
| **官方支持** | MC 原生核心体系，持续维护 | 自研框架，需开发者维护 |
| **性能开销** | 极低：纯键值对读取 | 中等：反射检测（初始化一次）+ 运行时遍历 |
| **生命周期** | 跟随 `Item`/`ItemStack` 全程 | 跟随 `ExtComponentItem` 实例 |
| **设计约束** | 强约束：类型、编解码、注册表受 MC 管控 | 弱约束：纯 Java 代码，自由编写 |
| **典型用途** | 定义物品「是什么、有什么属性」 | 定义物品「做什么、交互时触发什么效果」 |

> ⚠️ **关注"序列化"这一行**：这是在模组开发中最常踩的坑。用 Attachment 存储需要存档的数据 → 联机/重启后数据丢失。

---

### 第四步：二者都可以实现的场景

> **教学目的**：通过具体功能场景对比，理解"选哪个"的原则。

有些功能**两套系统都能实现**，但实现方式和适用场景不同。

#### 4.1 场景：挖掘速度

**方案 A：用 DataComponent（TOOL 组件）**

```java
// 在 Properties 中配置固定挖掘速度
new Item.Properties()
    .tool(material, BlockTags.MINEABLE_WITH_PICKAXE, 1.0F, -2.8F, 0.0F)
```

- 效果：物品对指定标签的方块有固定的挖掘速度
- **优点**：数据自动存档、网络同步，性能最优
- **缺点**：速度固定，无法根据运行时状态动态变化

**方案 B：用 ItemAttachment（重写 getDestroySpeed）**

```java
public class MyAttachment extends ItemAttachment<ComponentItem> {
    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        // 可以根据玩家状态动态调整速度
        if (player.isInWater()) return 2.0F;  // 水下加速
        return super.getDestroySpeed(stack, state);
    }
}
```

- 效果：挖掘速度可以动态变化（如根据玩家状态）
- **优点**：灵活，可写任意逻辑
- **缺点**：不参与网络同步，仅在服务端有效

**选型原则**：

| 需求场景 | 推荐方案 | 原因 |
|----------|----------|------|
| 固定挖掘速度，所有玩家一致 | **DataComponent** | 自动同步，性能最佳 |
| 需要根据状态动态变化 | **ItemAttachment** | 灵活，可按需实现复杂逻辑 |

#### 4.2 场景：右键交互行为

**方案 A：用 DataComponent（CONSUMABLE + FOOD）**

```java
new Item.Properties()
    .food(new FoodProperties.Builder().nutrition(5).saturationMod(0.6F).build())
```

- 原版 `Item.use()` 方法检测到 `CONSUMABLE` 组件后自动执行食用逻辑
- **优点**：零代码实现食用功能，自动处理动画、音效、消耗
- **缺点**：只能执行原版规定的行为，无法自定义

**方案 B：用 ItemAttachment（重写 use / useOn）**

```java
public class MyAttachment extends ItemAttachment<ComponentItem> {
    @Override
    public InteractionResult use(ComponentItem item, Level level, Player player, InteractionHand hand) {
        // 可以写任意交互逻辑
        if (player.isShiftKeyDown()) {
            // 潜行右键 → 打开 GUI
            return InteractionResult.SUCCESS;
        }
        // 普通右键 → 发射火球
        return InteractionResult.PASS;
    }
}
```

- **优点**：可编写任意复杂的交互逻辑
- **缺点**：需自行处理同步、动画等细节

**选型原则**：

| 需求场景 | 推荐方案 | 原因 |
|----------|----------|------|
| 标准食用/饮用行为 | **DataComponent** | 零代码，官方自动处理 |
| 复杂的自定义交互（如打开 GUI、发射实体） | **ItemAttachment** | 灵活性压倒性优势 |

#### 4.3 选型口诀（场景一）

> **能用 DataComponent 搞定的标准行为，优先用 DataComponent。**
> **需要自定义逻辑、动态判断、复杂交互的，用 ItemAttachment。**

---

### 第五步：DataComponent 做得更好的场景

> **教学目的**：明确 DataComponent 不可替代的优势区间。

#### 5.1 需要存档/联机同步的数据

这是 DataComponent **最大的不可替代性**。

```java
// ✅ 正确：用 DataComponent 存储需要持久化的数据
new Item.Properties()
    .component(DataComponents.MAX_DAMAGE, 1561)    // 耐久 → 自动存档
    .component(DataComponents.ENCHANTABLE, 15)     // 附魔能力 → 联机同步
    .component(DataComponents.ATTRIBUTE_MODIFIERS, modifiers)  // 属性修饰符

// ❌ 错误：用 Attachment 存持久化数据
// Attachment 纯内存 → 重启后数据丢失、联机时其他玩家看不到
```

**DataComponent 自动处理的流程**：
- 存档时：`DataComponentPatch.CODEC` 自动将差异补丁编码到 NBT
- 加载时：自动解码 NBT 恢复补丁
- 网络同步：`DataComponentPatch.STREAM_CODEC` 自动编码到网络包

#### 5.2 物品固有属性

所有物品**天生就应该有**的基础属性，天然属于 DataComponent：

| 属性 | DataComponent | 为什么不推荐用 Attachment |
|------|---------------|------------------------|
| 最大堆叠数 | `MAX_STACK_SIZE` | 基板逻辑，无需动态变化 |
| 最大耐久 | `MAX_DAMAGE` | 需要持久化，联机需同步 |
| 稀有度 | `RARITY` | 静态配置，无动态变化的必要 |
| 工具挖掘速度 | `TOOL` | 固定属性，用组件更高效 |
| 食物属性 | `FOOD` + `CONSUMABLE` | 原版已有完整支持 |
| 装备属性 | `EQUIPPABLE` | 需同步到客户端显示模型 |

#### 5.3 大批量物品的默认值管理

回顾 A8 中学到的**原型-补丁模型**：

```
1000 把未使用的钻石剑：
  DataComponent 方式：
    1 个 Item 原型（~1KB） + 1000 个空补丁（~几十字节每个）
  
  如果用 Attachment 模拟：
    每个 ItemStack 都要额外存储完整数据（~1KB × 1000）
```

DataComponent 的原型-补丁模型在大批量场景下具有显著的内存优势。

#### 5.4 总结：DataComponent 的优势区间

```
DataComponent 不可替代的场景：
  ✅ 需要存档（重启不丢失）
  ✅ 需要联机同步（多玩家数据一致）
  ✅ 物品固有静态属性
  ✅ 大批量物品的默认值管理
  ✅ 需要 Codec 自动序列化的复杂数据结构
```

#### 5.5 进阶：自定义持久化数据 — DataComponent 完胜 CUSTOM_DATA NBT

在实际开发中，有一个**Antipattern（反模式）**非常常见：在 Attachment 中通过 `CUSTOM_DATA` NBT 手动存储持久化数据。

```java
// ❌ 反模式：用 CUSTOM_DATA NBT 在 Attachment 中手写持久化
public static int getEnergy(ItemStack stack) {
    CustomData data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
    return data.copyTag().getIntOr("SolarEnergy", 0);  // 字符串 key，易写错
}

public static void setEnergy(ItemStack stack, int energy) {
    CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    tag.putInt("SolarEnergy", energy);                 // 手动 NBT 操作
    stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
}
```

**问题**：
- 字符串 key 无编译期检查，拼写错误只在运行时暴露
- 与其他 mod 的 CUSTOM_DATA 键可能冲突
- 手动 CompoundTag 操作繁琐且易出错
- 代码量大（`get` 3 行 + `set` 4 行）

**正确做法**：抽取为独立的 `DataComponentType`，配合 `RegistryLib` 注册。

##### Step 1：注册 DataComponentType

```java
// ✅ 使用 RegistryLib.dataComponentTypeEntry() 一行式注册
public class SolarEnergyDataComponent {
    public static void init() {}

    public static final DataComponentTypeEntry<Integer> SOLAR_ENERGY =
        RegistryLib.dataComponentTypeEntry(
            "solar_energy",
            builder -> builder.persistent(ExtraCodecs.NON_NEGATIVE_INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT)
        );
}
```

| 特性 | 说明 |
|------|------|
| `RegistryLib.dataComponentTypeEntry()` | 专用 API，一行完成注册，返回 `DataComponentTypeEntry<T>` |
| `builder.persistent(...)` | 指定 Codec → 自动存档/读档 |
| `builder.networkSynchronized(...)` | 指定 StreamCodec → 自动网络同步 |
| 返回 `DataComponentTypeEntry<Integer>` | 自带 `getOrDefault(stack, 0)` / `set(stack, energy)` 便捷读写方法 |

##### Step 2：Attachment 中读写数据 — 从 7 行缩减到 2 行

```java
// ✅ 用 DataComponentTypeEntry 读写
public static int getEnergy(ItemStack stack) {
    return SolarEnergyDataComponent.SOLAR_ENERGY.getOrDefault(stack, 0);  // 1 行
}

public static void setEnergy(ItemStack stack, int energy) {
    SolarEnergyDataComponent.SOLAR_ENERGY.set(stack, energy);             // 1 行
}
```

##### Step 3：Attachment 专注行为，不再操心数据

```java
// SolarEnergyCoreAttachment: 数据交给 DataComponent，自己只负责业务逻辑
@Override
public void inventoryTick(ComponentItem item, ItemStack stack,
                          ServerLevel serverLevel, Entity entity, EquipmentSlot slot) {
    if (!isDaytime(serverLevel) || !isSkyVisible(serverLevel, entity)) return;

    int current = getEnergy(stack);            // ← 读取 DataComponent
    if (current >= level.getMaxEnergy()) return;

    int next = Math.min(current + level.getRechargeRate(), level.getMaxEnergy());
    setEnergy(stack, next);                    // ← 写入 DataComponent
}
```

##### 对比总结

| 维度 | 旧方案（CUSTOM_DATA NBT） | 新方案（独立 DataComponent） |
|------|--------------------------|------------------------------|
| 注册方式 | 无需注册（寄生在 CUSTOM_DATA） | `RegistryLib.dataComponentTypeEntry()` 一行 |
| 读数据 | `data.copyTag().getIntOr("key", 0)` | `ENTRY.getOrDefault(stack, 0)` |
| 写数据 | CompoundTag 手动 put + set | `ENTRY.set(stack, value)` |
| 网络同步 | ❌ 不参与 | ✅ 自动同步 |
| 编译期安全 | ❌ 字符串 key | ✅ 类型安全 |
| key 冲突 | ⚠️ 可能与其他 mod 冲突 | ✅ 独立命名空间 |
| 推荐度 | ❌ 应迁移 | ✅ 推荐 |

> 💡 **一句话总结**：需要持久化的自定义数据，不要手写 NBT，用 `RegistryLib.dataComponentTypeEntry()` 注册一个独立 DataComponent，数据持久化、网络同步、类型安全全自动搞定。

---

### 第六步：ItemAttachment 做得更好的场景

> **教学目的**：明确 Attachment 不可替代的优势区间。

#### 6.1 复杂交互逻辑

当右键行为涉及多步判断、状态机、外部系统调用时，Attachment 是唯一选择。

```java
public class SolarOreDiffuserAttachment extends ItemAttachment<ComponentItem> {
    private final SolarDiffuserLevel level;

    @Override
    public InteractionResult useOn(ComponentItem item, UseOnContext context) {
        // 1. 检查客户端/服务端
        if (context.getLevel().isClientSide()) return InteractionResult.SUCCESS;

        // 2. 检查点击的是否为矿石
        BlockState clickedState = context.getLevel().getBlockState(context.getClickedPos());
        if (!isOreBlock(clickedState)) return InteractionResult.PASS;

        // 3. 消耗能量（通过静态接口调用基础设施组件）
        ItemStack stack = context.getItemInHand();
        if (!SolarEnergyCoreAttachment.consumeEnergy(stack, level.getDiffuseCost())) {
            return InteractionResult.FAIL;  // 能量不足
        }

        // 4. 扫描范围内可转换方块
        List<BlockPos> convertible = scanConvertibleBlocks(context);

        // 5. 随机抽取并替换
        Collections.shuffle(convertible);
        int count = Math.min(context.getLevel().getRandom()
            .nextIntBetweenInclusive(level.getDiffuseMinCount(), level.getDiffuseMaxCount()),
            convertible.size());
        for (int i = 0; i < count; i++) {
            ((ServerLevel) context.getLevel()).setBlock(
                convertible.get(i), clickedState, Block.UPDATE_ALL);
        }
        return InteractionResult.SUCCESS;
    }
}
```

> 这种多步判断 + 能量系统交互 + 区域扫描的逻辑，无法用 DataComponent 的静态配置实现。

#### 6.2 多物品复用的行为模块

Attachment 最大的优势之一：**一套行为逻辑，挂载到任意多个物品上**。

```java
// 同一个 SolarEnergyCoreAttachment 被 6 个物品复用
SOLAR_ORE_DIFFUSER_I   .attach(new SolarEnergyCoreAttachment(SolarCoreLevel.I))
SOLAR_ORE_DIFFUSER_II  .attach(new SolarEnergyCoreAttachment(SolarCoreLevel.II))
SOLAR_ORE_DIFFUSER_III .attach(new SolarEnergyCoreAttachment(SolarCoreLevel.III))
SOLAR_WAND_I           .attach(new SolarEnergyCoreAttachment(SolarCoreLevel.I))
SOLAR_WAND_II          .attach(new SolarEnergyCoreAttachment(SolarCoreLevel.II))
SOLAR_WAND_III         .attach(new SolarEnergyCoreAttachment(SolarCoreLevel.III))
```

如果用 DataComponent 实现同样的行为复用，需要：
- 新建自定义 `DataComponentType`（涉及 Codec、StreamCodec、注册）
- 在每个 `Item` 子类中读取组件并编写行为逻辑
- 行为逻辑仍然是硬编码在 `Item` 子类中

**结论**：Attachment 在行为复用方面有天然优势。

#### 6.3 动态运行时覆写

需要根据运行时状态动态改变行为时，Attachment 是唯一方案：

```java
public class DynamicDamageAttachment extends ItemAttachment<ComponentItem> {
    @Override
    public float getAttackDamageBonus(ItemStack stack, Entity target,
                                       float baseDamage, DamageType damageType) {
        // 根据目标血量动态增加伤害
        if (target instanceof LivingEntity living) {
            float healthRatio = living.getHealth() / living.getMaxHealth();
            if (healthRatio < 0.2F) {
                return baseDamage * 2.0F;  // 处决效果：低血量双倍伤害
            }
        }
        return baseDamage;
    }
}
```

这种"根据目标血量动态调整伤害"的逻辑，DataComponent 无法实现——因为组件是静态数据，不包含逻辑。

#### 6.4 事件回调与特效

| 场景 | DataComponent | Attachment |
|------|---------------|------------|
| 攻击时播放粒子 | ❌ 无法实现 | ✅ `hurtEnemy` 回调 |
| 挖掘时触发音效 | ❌ 无法实现 | ✅ `mineBlock` 回调 |
| 物品栏每 tick 更新 | ❌ 无法实现（除非自定义组件+逻辑） | ✅ `inventoryTick` 回调 |
| 合成后触发效果 | ❌ 无法实现 | ✅ `onCraftedBy` 回调 |

#### 6.5 总结：ItemAttachment 的优势区间

```
ItemAttachment 不可替代的场景：
  ✅ 复杂交互逻辑（多步判断、状态机、外部系统调用）
  ✅ 多物品复用的行为模块（一套逻辑挂载 N 个物品）
  ✅ 动态运行时覆写（根据上下文改变行为）
  ✅ 事件回调与特效（攻击、挖掘、Tick、合成等）
  ✅ 行为组合（一个物品挂载多个附件，功能叠加）
```

---

### 第七步：协作方案与最佳实践

> **教学目的**：给出清晰的规则和实战示例，让学习者能直接应用到项目中。

#### 7.1 强制分工原则

两套系统**不是二选一，而是分层协作**：

```
┌─────────────────────────────────────────────────┐
│                  应用层                           │
│  ComponentItem + ItemAttachment                  │
│  (行为/逻辑/事件处理器)                            │
│  · 右键交互 · 攻击特效 · 动态覆写 · 事件回调        │
├─────────────────────────────────────────────────┤
│                  数据层                           │
│  DataComponent (Item.Properties 配置)             │
│  (数据/属性/持久化/网络同步)                        │
│  · 堆叠数 · 耐久 · 工具属性 · 食物 · 装备          │
└─────────────────────────────────────────────────┘
```

**分工规则**：

| 规则 | 说明 |
|------|------|
| ✅ DataComponent 管数据 | 所有需要持久化、联机同步的属性 |
| ✅ Attachment 管行为 | 交互逻辑、事件回调、动态覆写、特效 |
| ✅ 基础属性优先 Properties | 堆叠、耐久、工具、食物等全部在 Properties 中配置 |
| ❌ 禁止用 Attachment 存数据 | 存档/联机必丢数据 |
| ❌ 禁止在 Attachment 中修改核心组件 | 容易和原生逻辑冲突 |

#### 7.2 实战组合案例

上面都是理论，来看三个具体案例。

##### 案例 1：自定义斧头（基础属性 + 攻击特效）

```java
// DataComponent（基础属性）— 在 Item.Properties 中配置
new Item.Properties()
    .axe(ToolMaterial.IRON, 5.0F, -3.1F)
    .durability(250)
    .enchantable(15)

// Attachment（行为扩展）— 通过 attach() 挂载
new AttackEffectAttachment()  // 重写 hurtEnemy：攻击时播放爆炸粒子
```

**为什么这样分工？**
- 斧头的挖掘速度、耐久、附魔能力是**固有属性**，需要持久化 → DataComponent
- 攻击时的粒子效果是**纯客户端特效**，无需存档 → Attachment

##### 案例 2：自定义食物（食用规则 + 吃完奖励）

```java
// DataComponent（数据层）
new Item.Properties()
    .food(new FoodProperties.Builder()
        .nutrition(5).saturationMod(0.6F).build())

// Attachment（行为层）
new AfterEatBuffAttachment()  // 重写 finishUsingItem：吃完后给予临时速度提升
```

**为什么这样分工？**
- 食物的营养值、饱食度是**数据**，需要被原版系统读取 → DataComponent
- 吃完后给予额外 buff 是**附加行为**，不影响原版逻辑 → Attachment

##### 案例 3：自定义武器（基础攻击 + 动态加成）

```java
// DataComponent（数据层）
new Item.Properties()
    .component(DataComponents.ATTRIBUTE_MODIFIERS, modifiers)
    .durability(500)
    .enchantable(20)

// Attachment（行为层）
new DynamicDamageAttachment()  // 重写 getAttackDamageBonus：根据目标血量加倍伤害
```

**为什么这样分工？**
- 基础攻击力、耐久是**固定数据**，联机需要同步 → DataComponent
- "低血量双倍伤害"是**动态逻辑**，需要运行时判断 → Attachment

#### 7.3 综合示例：从 A7 的太阳工具看两套系统的协作（含 DataComponent 重构）

以 A7 的太阳矿石扩散器为基础，经过 DataComponent 重构后的完整架构如下：

##### 7.3.1 自定义 DataComponent 注册

```java
// 能量数据 → 独立 DataComponent（自动存档 + 联机同步）
public class SolarEnergyDataComponent {
    public static void init() {}

    public static final DataComponentTypeEntry<Integer> SOLAR_ENERGY =
        RegistryLib.dataComponentTypeEntry(
            "solar_energy",
            builder -> builder.persistent(ExtraCodecs.NON_NEGATIVE_INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT)
        );
}
```

##### 7.3.2 物品注册 — DataComponent + Attachment 分层

```java
SOLAR_ORE_DIFFUSER_I = REGISTRY
    .componentItem("solar_ore_diffuser_i")          // ① ComponentItem 宿主
    .properties(new Item.Properties()                // ② DataComponent 层
        .stacksTo(1)
        .durability(256)
        .rarity(Rarity.UNCOMMON)
        .component(DataComponents.ENCHANTABLE, 15)
    )
    .attach(new SolarEnergyCoreAttachment(SolarCoreLevel.I))   // ③ 基础设施附件
    .attach(new SolarOreDiffuserAttachment(SolarDiffuserLevel.I))  // ④ 行为附件
    .register();
```

##### 7.3.3 能量核心附件 — 数据交给 DataComponent，逻辑留在 Attachment

```java
public class SolarEnergyCoreAttachment extends ItemAttachment<ComponentItem> {
    private final SolarCoreLevel level;

    // ─── 数据读写：通过 DataComponentTypeEntry 操作 ───
    public static int getEnergy(ItemStack stack) {
        return SolarEnergyDataComponent.SOLAR_ENERGY.getOrDefault(stack, 0);
    }
    public static void setEnergy(ItemStack stack, int energy) {
        SolarEnergyDataComponent.SOLAR_ENERGY.set(stack, energy);
    }
    public static boolean consumeEnergy(ItemStack stack, int amount) {
        int energy = getEnergy(stack);
        if (energy < amount) return false;
        setEnergy(stack, energy - amount);
        return true;
    }

    // ─── 行为逻辑：inventoryTick 充能 ───
    @Override
    public void inventoryTick(ComponentItem item, ItemStack stack,
                              ServerLevel serverLevel, Entity entity, EquipmentSlot slot) {
        if (dayTime >= DAYTIME_END || !serverLevel.canSeeSky(entity.blockPosition())) return;

        int current = getEnergy(stack);
        if (current >= level.getMaxEnergy()) return;
        setEnergy(stack, Math.min(current + level.getRechargeRate(), level.getMaxEnergy()));
    }

    // ─── 行为逻辑：能量条显示 ───
    @Override public Boolean isBarVisible(ComponentItem item, ItemStack stack) {
        return getEnergy(stack) > 0;
    }
    @Override public Integer getBarWidth(ComponentItem item, ItemStack stack) {
        return (int) (13 * (float) getEnergy(stack) / level.getMaxEnergy());
    }
    // ... tooltip 等
}
```

##### 7.3.4 分层架构图

```
SOLAR_ORE_DIFFUSER_I
  ├── DataComponent 层（数据持久化 + 网络同步）
  │     ├── stacksTo(1), durability(256), rarity(UNCOMMON), enchantable(15)
  │     │     → 原版属性，自动存档/同步
  │     └── SOLAR_ENERGY: DataComponentTypeEntry<Integer>
  │           → 自定义属性，Codec 自动序列化
  │
  ├── SolarEnergyCoreAttachment（基础设施附件）
  │     ├── 数据读写 → 委托给 SOLAR_ENERGY DataComponent
  │     ├── inventoryTick → 每 tick 充能逻辑
  │     ├── isBarVisible / getBarWidth / getBarColor → 能量条 UI
  │     └── expose: consumeEnergy() / getEnergy() / setEnergy() → 供其他附件调用
  │
  └── SolarOreDiffuserAttachment（行为附件）
        ├── useOn → 右键矿石 → consumeEnergy() → 区域扩散
        └── 不直接操作数据，通过 SolarEnergyCoreAttachment 静态方法通信
```

##### 7.3.5 重构前后对比

| 维度 | 重构前（CUSTOM_DATA NBT） | 重构后（独立 DataComponent） |
|------|--------------------------|------------------------------|
| 能量存储 | CUSTOM_DATA 中手写 NBT 键 | `SOLAR_ENERGY` DataComponent |
| 读写 API | `copyTag().getIntOr("SolarEnergy", 0)` | `SOLAR_ENERGY.getOrDefault(stack, 0)` |
| 网络同步 | ❌ 不同步 | ✅ 自动同步 |
| 分层清晰度 | 数据与行为混在 Attachment 中 | 数据归 DataComponent，行为归 Attachment |
| 代码量（get+set） | 7 行 | 2 行 |

> 💡 **关键洞察**：这个重构完美展示了教程的核心思想 — 把"数据"从 Attachment 中剥离出来交给 DataComponent，Attachment 只保留"行为逻辑"。数据层获得了自动持久化和网络同步能力，行为层变得更加轻量和专注。

#### 7.4 选型口诀

> **定属性、存状态、要联机、要存档 → 用 DataComponent**
>
> **写交互、做特效、拼功能、复用逻辑 → 用 ItemAttachment**

#### 7.5 避坑清单

| 行为 | 是否允许 | 原因 |
|------|----------|------|
| 用 Attachment 模拟持久化属性 | ❌ **禁止** | 联机/存档必丢数据 |
| 在 Attachment 中修改 ItemStack 核心组件 | ❌ **禁止** | 容易和原生逻辑冲突 |
| Attachment 只做后置补充、拦截、特效、事件响应 | ✅ **推荐** | 基础规则交给 DataComponent |
| 复杂交互逻辑用 Attachment | ✅ **推荐** | 灵活、可复用 |
| 静态固有属性用 DataComponent | ✅ **推荐** | 自动处理序列化 |

---

## 总结

### 核心结论

```
两套系统不是"二选一"，而是"分层协作"
─────────────────────────────────────
DataComponent    ===  物品的"属性表"
ItemAttachment   ===  物品的"事件处理器"

DataComponent 做的好的：属性持久化、网络同步、静态配置、大批量默认值
ItemAttachment 做的好的：复杂交互、行为复用、动态覆写、事件回调、特效
二者都能做的：以不同方式实现，根据需求选型
```

### 架构总览

```
┌─────────────────────────────────────────────────────────┐
│                  应用层（你的模组代码）                    │
│                                                         │
│  ComponentItem（空壳宿主）                                │
│    ├── 数据层: Item.Properties → DataComponent            │
│    │          (堆叠、耐久、工具、食物、属性修饰符 ...)       │
│    └── 行为层: attach(Attachment) × N                     │
│               (交互逻辑、事件回调、特效、动态覆写 ...)       │
│                                                         │
│  ↔ 通过 consumeEnergy() 等静态方法通信                    │
│  ↔ Attachment 读取/修改 DataComponent 里的数据            │
└─────────────────────────────────────────────────────────┘
```

### 与原版 Minecraft 开发知识的关联

| 你在本集学到的 | 对应 Minecraft 机制 | 实际应用场景 |
|--------------|-------------------|------------|
| DataComponent 的数据定位 | 物品的固有属性系统 | 定义物品的基础配置 |
| ItemAttachment 的行为定位 | Item 的方法回调体系 | 实现物品的交互逻辑 |
| 挖掘速度的两种实现 | `getDestroySpeed()` | 工具类物品开发 |
| 右键交互的两种实现 | `use()` / `useOn()` | 功能类物品开发 |
| 分层协作架构 | DataComponent + 方法覆写 | 任何自定义物品 |

### 下集预告

本集我们对比了 DataComponent 和 ItemAttachment 的定位与协作。下两集将进入**方块实体（BlockEntity）** 的世界——

- **A10**：注册方块实体 —— 让你的方块拥有独立的 NBT 数据存储
- **A11**：方块动态运行（Tick 事件）—— 让方块每 tick 自动执行逻辑

---

> **文档版本 v1.0 · 教学内容优化版**
>
> 基于《文案大纲制作流程说明书》阶段二完成：
> - ✅ 需求分析（1.1）
> - ✅ 教学目标设定（2.1）
> - ✅ 知识点结构梳理（2.2）
> - ✅ 教学逻辑设计（2.3）：引入 → 定位对比 → 二者皆可 → DataComponent优势 → Attachment优势 → 协作实战 → 总结