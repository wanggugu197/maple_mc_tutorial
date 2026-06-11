# ComponentItem 物品组件化系统开发教程

> 基于 **炎阳秘典 · Solar Grimoire** 模组中「太阳矿石扩散器」与「太阳法杖」两大系列的完整开发实录
>
> 本教程将引导你掌握 **ComponentItem + ItemAttachment** 体系的核心设计思维：
> 如何将一个物品的需求拆分为独立组件，如何让组件被多个物品复用，最终构建出可维护、可扩展的物品系统。

---

## 目录

1. [引言：为什么需要 ComponentItem？](#1-引言为什么需要-componentitem)
2. [第一步：需求分析 — 拆解物品的能力清单](#2-第一步需求分析--拆解物品的能力清单)
3. [第二步：组件设计 — 将能力拆分为独立的 Attachment](#3-第二步组件设计--将能力拆分为独立的-attachment)
4. [第三步：组件复用 — 让 Attachment 被多个物品共享](#4-第三步组件复用--让-attachment-被多个物品共享)
5. [第四步：参数化 — 用枚举驱动等级差异化](#5-第四步参数化--用枚举驱动等级差异化)
6. [第五步：组件通信 — Attachment 之间如何协作](#6-第五步组件通信--attachment-之间如何协作)
7. [第六步：装配注册 — 将组件组合成最终物品](#7-第六步装配注册--将组件组合成最终物品)
8. [实战：从零构建一个 ComponentItem 物品](#8-实战从零构建一个-componentitem-物品)
9. [扩展练习：设计你自己的组件化物品](#9-扩展练习设计你自己的组件化物品)
10. [总结：ComponentItem 设计哲学](#10-总结componentitem-设计哲学)

---

## 1. 引言：为什么需要 ComponentItem？

### 1.1 传统方式的痛点

在 Minecraft 模组开发中，创建一个有特殊行为的物品，传统做法是继承 `Item` 类并重写方法：

```java
// 传统方式：太阳矿石扩散器
public class SolarOreDiffuserItem extends Item {
    @Override
    public InteractionResult useOn(UseOnContext context) {
        // 能量检查 + 区域扫描 + 方块转换...（200 行代码）
    }
}

// 传统方式：太阳法杖 —— 需要重复实现能量逻辑！
public class SolarWandItem extends Item {
    @Override
    public InteractionResult use(Level world, Player player, InteractionHand hand) {
        // 又一遍能量检查 + 发射火球...（150 行代码，能量逻辑重复！）
    }
}
```

**问题显而易见**：

| 痛点 | 具体表现 |
|------|----------|
| **代码重复** | 能量存储/恢复/显示逻辑在两个类中各自实现一遍 |
| **难以扩展** | 新增 III 级需要新建类，或靠 if-else 堆砌 |
| **不可组合** | 无法将"能量系统"和"右键行为"自由搭配 |
| **维护噩梦** | 修改能量逻辑需要改 N 个类 |

### 1.2 ComponentItem 的解决方案

`ComponentItem` 是注册库（`com.gto.registrylib`）提供的一种**可装配物品类**。它本身是一个"空壳"，不包含任何行为逻辑。所有行为通过 `attach()` 方法挂载 `ItemAttachment` 组件来实现。

```
传统方式（继承）:
┌──────────────────────────┐
│  SolarOreDiffuserItem    │  ← 能量 + 扩散逻辑 混在一起
│  extends Item            │
└──────────────────────────┘

ComponentItem 方式（组合）:
┌──────────────────────────┐
│  ComponentItem (空壳)    │  ← 宿主，不包含任何逻辑
│                          │
│  ├── attach(EnergyCore)  │  ← 能量存储/恢复/显示（可复用！）
│  └── attach(OreDiffuser) │  ← 右键方块行为
└──────────────────────────┘
```

### 1.3 本教程的最终目标

你将学会用下面**六个步骤**，系统性地设计任何 ComponentItem 物品：

```
① 需求分析 → ② 组件设计 → ③ 组件复用 → ④ 参数化 → ⑤ 组件通信 → ⑥ 装配注册
```

每一步都有具体的方法论和代码示例，跟着走完就能独立设计自己的组件化物品。

---

## 2. 第一步：需求分析 — 拆解物品的能力清单

> **核心问题**：这个物品需要哪些**独立的能力**？

### 2.1 能力清单法

在写任何代码之前，先列出物品需要的能力。以"太阳矿石扩散器"为例：

| 编号 | 能力描述 | 属于什么类型？ |
|------|----------|---------------|
| ① | 存储能量值 | 数据持久化 |
| ② | 在白天露天时自动恢复能量 | 持续状态更新 |
| ③ | 物品栏下方显示能量条 | UI 显示 |
| ④ | Tooltip 显示当前能量/最大能量 | UI 显示 |
| ⑤ | 右键矿石方块时触发扩散 | 交互行为 |
| ⑥ | Tooltip 显示扩散范围和消耗 | UI 显示 |

再列出"太阳法杖"的能力清单：

| 编号 | 能力描述 | 与扩散器对比 |
|------|----------|-------------|
| ① | 存储能量值 | **完全一致** |
| ② | 在白天露天时自动恢复能量 | **完全一致** |
| ③ | 物品栏下方显示能量条 | **完全一致** |
| ④ | Tooltip 显示当前能量/最大能量 | **完全一致** |
| ⑤ | 右键空气时发射火球 | **不同** |
| ⑥ | Tooltip 显示火球数量和消耗 | **不同** |

### 2.2 找出"共性"与"差异"

```
                 矿石扩散器           太阳法杖
                 ──────────          ────────
能力①~④：        相同                相同        ← 这是"共性"，可以提取为共享组件
能力⑤~⑥：        不同                不同        ← 这是"差异"，各自独立实现
```

### 2.3 设计决策：第一步

> **将"共性"提取为一个独立的 Attachment，让两个物品共享。**

这就引出了我们的第一个组件：`SolarEnergyCoreAttachment`（太阳能量核心）。

---

## 3. 第二步：组件设计 — 将能力拆分为独立的 Attachment

> **核心问题**：每个 Attachment 应该承担什么职责？边界在哪里？

### 3.1 单一职责原则

每个 Attachment **只做一件事**，并且**做好这件事**。判断标准：

> 如果你无法用一句话描述这个 Attachment 的职责，说明它需要拆分。

| Attachment | 一句话职责 |
|------------|-----------|
| `SolarEnergyCoreAttachment` | 管理太阳能量的存储、恢复和显示 |
| `SolarOreDiffuserAttachment` | 处理右键矿石时的区域扩散行为 |
| `SolarWandAttachment` | 处理右键空气时的火球发射行为 |

### 3.2 组件分类：基础设施 vs 行为模块

Attachment 按职责可以分为两类：

```
┌─────────────────────────────────────────────────────┐
│                    基础设施组件                       │
│  · 提供数据存储和状态管理                            │
│  · 被多个行为组件依赖                                │
│  · 例：SolarEnergyCoreAttachment                    │
│  · 提供 UI 显示（能量条、Tooltip 基础信息）           │
└──────────────────────┬──────────────────────────────┘
                       │ 通过静态方法暴露接口
        ┌──────────────┼──────────────┐
        ▼              ▼              ▼
┌──────────────┐ ┌──────────────┐ ┌──────────────┐
│  行为模块 A   │ │  行为模块 B   │ │  行为模块 C   │
│  (扩散器)     │ │  (法杖)      │ │  (未来扩展)   │
│              │ │              │ │              │
│ · 响应交互   │ │ · 响应交互   │ │ · 响应交互   │
│ · 消耗能量   │ │ · 消耗能量   │ │ · 消耗能量   │
│ · Tooltip    │ │ · Tooltip    │ │ · Tooltip    │
└──────────────┘ └──────────────┘ └──────────────┘
```

### 3.3 设计原则：行为组件不负责数据管理

**错误设计** ❌：在扩散器 Attachment 中直接读写 NBT

```java
// 错误：行为组件直接操作数据存储
public class SolarOreDiffuserAttachment extends ItemAttachment<ComponentItem> {
    @Override
    public InteractionResult useOn(ComponentItem item, UseOnContext context) {
        // 直接读写 NBT —— 耦合了存储细节！
        CompoundTag tag = stack.getOrDefault(...).copyTag();
        int energy = tag.getIntOr("SolarEnergy", 0);
        if (energy < cost) return InteractionResult.FAIL;
        tag.putInt("SolarEnergy", energy - cost);
        // ...
    }
}
```

**正确设计** ✅：通过静态方法调用基础设施组件

```java
// 正确：行为组件只调用接口，不关心底层存储
public class SolarOreDiffuserAttachment extends ItemAttachment<ComponentItem> {
    @Override
    public InteractionResult useOn(ComponentItem item, UseOnContext context) {
        ItemStack stack = context.getItemInHand();
        // 只需调用一行，不关心能量如何存储
        if (!SolarEnergyCoreAttachment.consumeEnergy(stack, level.getDiffuseCost())) {
            return InteractionResult.FAIL;
        }
        // ... 执行扩散逻辑
    }
}
```

### 3.4 ComponentItem 与 Attachment 的协作模型

`ComponentItem` 作为宿主，负责将 Attachment 的回调串联起来。理解其生命周期至关重要：

```
                    ┌─────────────────────┐
                    │   ComponentItem     │
                    │   (调度中心)         │
                    └──────────┬──────────┘
                               │
            ┌──────────────────┼──────────────────┐
            ▼                  ▼                  ▼
   ┌────────────────┐ ┌────────────────┐ ┌────────────────┐
   │  Attachment 1  │ │  Attachment 2  │ │  Attachment 3  │
   │  (EnergyCore)  │ │  (OreDiffuser) │ │  (SolarWand)   │
   │                │ │                │ │                │
   │ inventoryTick  │ │     useOn      │ │      use       │
   │ isBarVisible   │ │ collectTooltip │ │ collectTooltip │
   │ getBarWidth    │ │                │ │                │
   │ getBarColor    │ │                │ │                │
   │ collectTooltip │ │                │ │                │
   └────────────────┘ └────────────────┘ └────────────────┘
```

> **关键机制**：`inventoryTick`、`collectTooltipNodes`、UI 回调等**汇聚类回调**会依次调用所有 Attachment。`use`、`useOn` 等**短路类回调**按挂载顺序调用，第一个返回非 `PASS` 的结果终止后续调用。

---

## 4. 第三步：组件复用 — 让 Attachment 被多个物品共享

> **核心问题**：一个 Attachment 写好后，如何让它被多个不同的物品使用？

### 4.1 复用模式一：基础设施组件

**场景**：能量系统被多个物品共享。

```
SolarEnergyCoreAttachment (写一次)
    │
    ├── 被矿石扩散器 I/II/III 使用
    ├── 被太阳法杖 I/II/III 使用
    └── 被未来任何需要能量的物品使用
```

**实现方式**：通过构造函数传入不同等级枚举，让同一个 Attachment 类服务于不同配置。

```java
// 同一个 Attachment 类，不同的等级参数
new SolarEnergyCoreAttachment(SolarCoreLevel.I)    // 1000 上限
new SolarEnergyCoreAttachment(SolarCoreLevel.II)   // 2500 上限
new SolarEnergyCoreAttachment(SolarCoreLevel.III)  // 5000 上限
```

### 4.2 复用模式二：行为组件 + 不同宿主

**场景**：同一个行为组件可以挂载到不同的 ComponentItem 上。

```java
// 同一个 OreDiffuser Attachment，被三个不同物品使用
SOLAR_ORE_DIFFUSER_I   = attach(EnergyCore.I)  + attach(OreDiffuser.I)
SOLAR_ORE_DIFFUSER_II  = attach(EnergyCore.II) + attach(OreDiffuser.II)
SOLAR_ORE_DIFFUSER_III = attach(EnergyCore.III)+ attach(OreDiffuser.III)
```

### 4.3 复用模式三：自由组合

**场景**：一个物品可以同时拥有基础设施和多种行为。

```
ComponentItem "全能太阳工具"
    ├── attach(SolarEnergyCoreAttachment)     ← 能量系统
    ├── attach(SolarOreDiffuserAttachment)    ← 右键方块：扩散矿石
    └── attach(SolarWandAttachment)           ← 右键空气：发射火球
```

> 注意：`use` 和 `useOn` 是短路回调，因此同一物品上通常只挂一个行为 Attachment。如果需要多种行为，可以考虑用 sneaking（潜行）区分，或设计一个"模式切换" Attachment。

### 4.4 复用检查清单

在设计一个新 Attachment 时，问自己：

| 问题 | 目的 |
|------|------|
| 这个 Attachment 能独立运作吗？ | 确保不依赖特定宿主 |
| 其他物品可能也需要这个能力吗？ | 识别复用潜力 |
| 参数化了吗？（通过枚举/构造函数） | 确保可配置 |
| 对外暴露了清晰的静态接口吗？ | 允许其他组件协作 |

---

## 5. 第四步：参数化 — 用枚举驱动等级差异化

> **核心问题**：多个等级的物品，如何避免为每个等级写一个 Attachment 类？

### 5.1 枚举驱动的设计模式

将等级相关的所有数值参数集中到一个枚举中，Attachment 通过 `level.getXxx()` 读取：

```
枚举定义参数 ──→ Attachment 读参数 ──→ 行为按参数执行
```

### 5.2 能量核心：SolarCoreLevel

```java
public enum SolarCoreLevel {
    I(1000, 2),      // 1000 上限, 每 tick 恢复 2
    II(2500, 4),     // 2500 上限, 每 tick 恢复 4
    III(5000, 8);    // 5000 上限, 每 tick 恢复 8

    @Getter private final int maxEnergy;
    @Getter private final int rechargeRate;
}
```

Attachment 中使用：

```java
public class SolarEnergyCoreAttachment extends ItemAttachment<ComponentItem> {
    private final SolarCoreLevel level;

    public SolarEnergyCoreAttachment(SolarCoreLevel level) {
        this.level = level;
    }

    @Override
    public void inventoryTick(...) {
        // 同一套逻辑，不同等级有不同的恢复速率
        int newEnergy = Math.min(currentEnergy + level.getRechargeRate(), level.getMaxEnergy());
        // ...
    }
}
```

### 5.3 矿石扩散器：SolarDiffuserLevel

```java
public enum SolarDiffuserLevel {
    I(200, 2, 4, 3),     // 消耗200, 2~4个, 范围3
    II(300, 4, 8, 5),    // 消耗300, 4~8个, 范围5
    III(400, 8, 16, 7);  // 消耗400, 8~16个, 范围7

    @Getter private final int diffuseCost;
    @Getter private final int diffuseMinCount;
    @Getter private final int diffuseMaxCount;
    @Getter private final int diffuseRange;
}
```

### 5.4 太阳法杖：SolarWandLevel

```java
public enum SolarWandLevel {
    I(50, 60, 1),        // 消耗50, 3秒燃烧, 1个火球
    II(100, 100, 5),     // 消耗100, 5秒燃烧, 5个火球
    III(200, 160, 13);   // 消耗200, 8秒燃烧, 13个火球

    @Getter private final int wandCost;
    @Getter private final int wandFireDuration;
    @Getter private final int fireballCount;
}
```

### 5.5 枚举驱动的威力：新增 IV 级只需三步

```java
// 步骤 1：在枚举中添加一行
IV(10000, 16),    // SolarCoreLevel
IV(600, 16, 32, 9),  // SolarDiffuserLevel

// 步骤 2：注册物品时传入新等级
SOLAR_ORE_DIFFUSER_IV = REGISTRY
    .componentItem("solar_ore_diffuser_iv")
    .attach(new SolarEnergyCoreAttachment(SolarCoreLevel.IV))
    .attach(new SolarOreDiffuserAttachment(SolarDiffuserLevel.IV))
    .register();

// 步骤 3：完成！Attachment 代码零修改！
```

**Attachment 类不需要任何修改**，因为所有行为逻辑都通过 `level.getXxx()` 读取枚举参数。

---

## 6. 第五步：组件通信 — Attachment 之间如何协作

> **核心问题**：行为 Attachment 如何调用基础设施 Attachment 的能力，而不产生紧耦合？

### 6.1 静态方法接口模式

基础设施 Attachment 向外暴露 `public static` 方法，行为 Attachment 直接调用：

```java
// SolarEnergyCoreAttachment 暴露的静态接口
public static int getEnergy(ItemStack stack) { ... }
public static void setEnergy(ItemStack stack, int energy) { ... }
public static boolean consumeEnergy(ItemStack stack, int amount) { ... }
```

### 6.2 为什么用静态方法？

| 方案 | 优点 | 缺点 |
|------|------|------|
| 静态方法 | 无需持有实例引用，调用简单 | 无法多态 |
| 实例注入 | 可替换实现 | 增加复杂度 |
| 事件总线 | 完全解耦 | 调试困难，性能开销 |

对于能量系统这种**只存在唯一实现**的场景，静态方法是最佳选择。

### 6.3 通信协议设计原则

```java
// 原则 1：无副作用失败
// 能量不足时返回 false，不修改任何数据
public static boolean consumeEnergy(ItemStack stack, int amount) {
    int energy = getEnergy(stack);
    if (energy < amount) return false;   // 不足 → 无副作用
    setEnergy(stack, energy - amount);   // 充足 → 扣除
    return true;
}

// 原则 2：通过 ItemStack 传递数据
// 所有组件通过 ItemStack 的 CustomData 组件共享数据
// 不依赖全局状态或单例
```

### 6.4 完整通信流程图

```
SolarOreDiffuserAttachment.useOn()
    │
    ├─ 1. 获取 ItemStack（从 context 中取出）
    │
    ├─ 2. 调用 SolarEnergyCoreAttachment.consumeEnergy(stack, cost)
    │      │
    │      ├─ 内部调用 getEnergy(stack)  → 从 NBT 读取
    │      ├─ 判断能量是否充足
    │      └─ 调用 setEnergy(stack, newValue) → 写入 NBT
    │
    ├─ 3. 如果返回 false → 终止，返回 FAIL
    │
    └─ 4. 如果返回 true → 继续执行扩散逻辑
```

---

## 7. 第六步：装配注册 — 将组件组合成最终物品

> **核心问题**：如何将设计好的 Attachment 组装成一个可用的物品？

### 7.1 注册流水线

```java
// 文件位置：SolarItemRegistration.java

public static final ItemEntry<ComponentItem> SOLAR_ORE_DIFFUSER_I = REGISTRY
    .componentItem("solar_ore_diffuser_i")                          // ① 创建 ComponentItem 宿主
    .langCn("太阳矿石扩散器 I")                                      // ② 设置中文名
    .lang("Solar Ore Diffuser I")                                   // ③ 设置英文名
    .addTab(TAB_SOLAR_GRIMOIRE.getKey())                            // ④ 添加到创造模式标签页
    .attach(new SolarEnergyCoreAttachment(SolarCoreLevel.I))        // ⑤ 挂载基础设施组件
    .attach(new SolarOreDiffuserAttachment(SolarDiffuserLevel.I))   // ⑥ 挂载行为组件
    .register();                                                    // ⑦ 完成注册
```

### 7.2 六个物品的完整装配矩阵

```
太阳矿石扩散器 I  ─── EnergyCore(I)  + OreDiffuser(I)
太阳矿石扩散器 II ─── EnergyCore(II) + OreDiffuser(II)
太阳矿石扩散器 III ─── EnergyCore(III)+ OreDiffuser(III)

太阳法杖 I      ─── EnergyCore(I)  + SolarWand(I)
太阳法杖 II     ─── EnergyCore(II) + SolarWand(II)
太阳法杖 III    ─── EnergyCore(III)+ SolarWand(III)
```

### 7.3 装配顺序的考量

```java
.attach(new SolarEnergyCoreAttachment(SolarCoreLevel.I))   // ① 基础设施先挂载
.attach(new SolarOreDiffuserAttachment(SolarDiffuserLevel.I)) // ② 行为组件后挂载
```

基础设施先挂载确保：
- `inventoryTick` 中能量恢复在其他组件逻辑之前执行
- UI 回调（能量条、基础 Tooltip）在行为组件的信息之前渲染

---

## 8. 实战：从零构建一个 ComponentItem 物品

> 现在我们按六个步骤，完整走一遍"太阳矿石扩散器"的设计过程。

### 步骤①：需求分析

列出矿石扩散器需要的所有能力，标注"共性"和"差异"：

| 能力 | 分类 | 处理方式 |
|------|------|----------|
| 存储能量值 | 共性（法杖也需要） | 提取为 EnergyCore |
| 白天露天恢复能量 | 共性 | 提取为 EnergyCore |
| 能量条 UI 显示 | 共性 | 提取为 EnergyCore |
| 能量信息 Tooltip | 共性 | 提取为 EnergyCore |
| 右键矿石扩散 | 差异（仅扩散器） | 独立为 OreDiffuser |
| 扩散器参数 Tooltip | 差异 | 独立为 OreDiffuser |

### 步骤②：组件设计

**组件 1**：`SolarEnergyCoreAttachment`（基础设施）

```
职责：能量存储、恢复、UI 显示、基础 Tooltip
接口：getEnergy() / setEnergy() / consumeEnergy()（静态）
```

**组件 2**：`SolarOreDiffuserAttachment`（行为模块）

```
职责：响应右键矿石 → 扫描区域 → 转换方块 → 显示参数 Tooltip
依赖：SolarEnergyCoreAttachment.consumeEnergy()
```

### 步骤③：组件复用

确认 `SolarEnergyCoreAttachment` 可以被其他物品复用：

```
✅ 太阳法杖 I/II/III 也会用到
✅ 未来任何需要能量的物品都可以用它
```

### 步骤④：参数化

```java
// 扩散器专属枚举
public enum SolarDiffuserLevel {
    I(200, 2, 4, 3),     // 消耗200, 2~4个, 范围半径3
    II(300, 4, 8, 5),    // 消耗300, 4~8个, 范围半径5
    III(400, 8, 16, 7);  // 消耗400, 8~16个, 范围半径7
}
```

### 步骤⑤：组件通信

`SolarOreDiffuserAttachment` 通过静态方法调用能量系统：

```java
@Override
public InteractionResult useOn(ComponentItem item, UseOnContext context) {
    // 1. 客户端直接返回
    if (context.getLevel().isClientSide()) return InteractionResult.SUCCESS;

    // 2. 检查点击的是否为矿石
    BlockState clickedState = context.getLevel().getBlockState(context.getClickedPos());
    if (!isOreBlock(clickedState)) return InteractionResult.PASS;

    // 3. 消耗能量（通过静态接口）
    ItemStack stack = context.getItemInHand();
    if (!SolarEnergyCoreAttachment.consumeEnergy(stack, level.getDiffuseCost())) {
        return InteractionResult.FAIL;
    }

    // 4. 扫描范围内可转换方块
    List<BlockPos> convertible = scanConvertibleBlocks(context);

    // 5. 随机抽取并替换
    Collections.shuffle(convertible);
    int count = Math.min(
        context.getLevel().getRandom().nextIntBetweenInclusive(
            level.getDiffuseMinCount(), level.getDiffuseMaxCount()),
        convertible.size()
    );
    ServerLevel serverLevel = (ServerLevel) context.getLevel();
    for (int i = 0; i < count; i++) {
        serverLevel.setBlock(convertible.get(i), clickedState, Block.UPDATE_ALL);
    }
    return InteractionResult.SUCCESS;
}
```

### 步骤⑥：装配注册

```java
SOLAR_ORE_DIFFUSER_I = REGISTRY
    .componentItem("solar_ore_diffuser_i")
    .langCn("太阳矿石扩散器 I")
    .lang("Solar Ore Diffuser I")
    .addTab(TAB_SOLAR_GRIMOIRE.getKey())
    .attach(new SolarEnergyCoreAttachment(SolarCoreLevel.I))
    .attach(new SolarOreDiffuserAttachment(SolarDiffuserLevel.I))
    .register();
```

---

## 9. 扩展练习：设计你自己的组件化物品

现在轮到你了。按照六个步骤，设计一个**「太阳治愈法杖」**——右键生物消耗能量恢复生命值。

### 练习指引

**步骤① 需求分析**：列出所有能力，标注共性/差异。

<details>
<summary>点击查看参考答案</summary>

| 能力 | 分类 |
|------|------|
| 存储能量值 | 共性 → 复用 EnergyCore |
| 白天露天恢复能量 | 共性 → 复用 EnergyCore |
| 能量条 UI 显示 | 共性 → 复用 EnergyCore |
| 右键生物恢复生命值 | 差异 → 新建 HealAttachment |
| 治愈参数 Tooltip | 差异 → 在 HealAttachment 中实现 |

</details>

**步骤② 组件设计**：新建 `SolarHealAttachment`，只负责治愈逻辑。

**步骤③ 组件复用**：确认复用 `SolarEnergyCoreAttachment`。

**步骤④ 参数化**：定义 `SolarHealLevel` 枚举。

<details>
<summary>点击查看参考答案</summary>

```java
public enum SolarHealLevel {
    I(100, 4.0),    // 消耗 100 能量，恢复 2 心
    II(250, 10.0),  // 消耗 250 能量，恢复 5 心
    III(500, 20.0); // 消耗 500 能量，恢复 10 心

    @Getter private final int healCost;
    @Getter private final double healAmount;
}
```

</details>

**步骤⑤ 组件通信**：通过 `SolarEnergyCoreAttachment.consumeEnergy()` 消耗能量。

**步骤⑥ 装配注册**：用 `attach()` 组装物品。

<details>
<summary>点击查看完整参考答案</summary>

```java
// SolarHealAttachment.java
public class SolarHealAttachment extends ItemAttachment<ComponentItem> {
    private final SolarHealLevel level;

    public SolarHealAttachment(SolarHealLevel level) {
        this.level = level;
    }

    @Override
    public InteractionResult interactLivingEntity(ComponentItem item, Player player,
                                                   LivingEntity target, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!SolarEnergyCoreAttachment.consumeEnergy(stack, level.getHealCost())) {
            return InteractionResult.FAIL;
        }
        if (!player.level().isClientSide()) {
            target.heal((float) level.getHealAmount());
        }
        return InteractionResult.SUCCESS;
    }
}

// SolarItemRegistration.java
SOLAR_HEAL_WAND_I = REGISTRY
    .componentItem("solar_heal_wand_i")
    .langCn("太阳治愈法杖 I")
    .attach(new SolarEnergyCoreAttachment(SolarCoreLevel.I))
    .attach(new SolarHealAttachment(SolarHealLevel.I))
    .register();
```

</details>

### 进阶练习：设计一个"复合工具"

> 设计一个同时拥有**扩散矿石**和**发射火球**两种行为的物品（通过潜行切换模式）。

提示：需要新建一个 `ModeSwitchAttachment` 作为模式管理器，它处理 `use`/`useOn` 回调，根据当前模式委托给对应的子 Attachment。

---

## 10. 总结：ComponentItem 设计哲学

### 10.1 六个步骤回顾

```
① 需求分析 ──→ ② 组件设计 ──→ ③ 组件复用
                                   │
                                   ▼
⑥ 装配注册 ←── ⑤ 组件通信 ←── ④ 参数化
```

| 步骤 | 核心问题 | 产出物 |
|------|----------|--------|
| ① 需求分析 | 物品需要哪些能力？ | 能力清单（标注共性/差异） |
| ② 组件设计 | 每个 Attachment 的职责边界？ | Attachment 类 |
| ③ 组件复用 | 哪些 Attachment 可被共享？ | 复用矩阵 |
| ④ 参数化 | 如何用枚举消除重复？ | Level 枚举 |
| ⑤ 组件通信 | Attachment 之间如何协作？ | 静态接口方法 |
| ⑥ 装配注册 | 如何组合成最终物品？ | 注册代码 |

### 10.2 四大设计原则

```
┌─────────────────────────────────────────────────────────┐
│                   ComponentItem                         │
│                   （空壳宿主）                            │
│                                                         │
│   ┌─────────────┐  ┌──────────────┐  ┌──────────────┐  │
│   │ EnergyCore  │  │ OreDiffuser  │  │  SolarWand   │  │
│   │ Attachment  │  │ Attachment   │  │  Attachment  │  │
│   │             │  │              │  │              │  │
│   │ · 能量存储  │  │ · 右键方块   │  │ · 右键空气   │  │
│   │ · 能量恢复  │  │ · 区域扫描   │  │ · 扇形散射   │  │
│   │ · UI 显示   │  │ · 方块转换   │  │ · 火球实体   │  │
│   │ · Tooltip   │  │ · Tooltip    │  │ · 音效反馈   │  │
│   └──────┬──────┘  └──────┬───────┘  └──────┬───────┘  │
│          │                │                  │          │
│          └────────┬───────┘──────────────────┘          │
│                   │                                      │
│           consumeEnergy() 静态方法                        │
│           （跨 Attachment 通信）                          │
└─────────────────────────────────────────────────────────┘
```

1. **单一职责**：每个 Attachment 只做一件事，能量归能量，行为归行为
2. **开闭原则**：新增物品等级只需修改枚举，Attachment 代码对扩展开放、对修改封闭
3. **依赖倒置**：行为 Attachment 依赖静态接口，而非具体实现
4. **组合优于继承**：物品的能力通过 `attach()` 组合获得，而非继承链

### 10.3 对比传统方式

| 维度 | 传统继承方式 | ComponentItem + Attachment |
|------|-------------|---------------------------|
| 代码复用 | 需抽取公共父类，多继承无法实现 | 每个 Attachment 独立可复用 |
| 新增物品 | 新建类 + 重写方法 | 枚举加一行 + attach 一行 |
| 功能组合 | 受限单继承 | 可自由组合任意 Attachment |
| 维护成本 | 修改基类影响所有子类 | 修改单个 Attachment 不影响其他 |
| 测试难度 | 需构造完整物品实例 | 可单独测试每个 Attachment |
| 新增等级 | 需要新建类或堆砌 if-else | 枚举加一行，零代码改动 |

---

> 本教程基于 **Solar Grimoire（炎阳秘典）** 模组的实际代码撰写，通过六个步骤系统地引导你掌握 ComponentItem + ItemAttachment 体系的设计方法。核心思想只有一句话：**先拆分，再组合，让每个组件只做一件事，并做到极致。**