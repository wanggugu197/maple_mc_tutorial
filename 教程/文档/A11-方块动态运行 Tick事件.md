# A11 · 方块动态运行（Tick 事件） — 让方块"活起来"

> **适用版本**: NeoForge 26.1.x
> **关联前集**: A10（BlockEntity 注册与数据存储）

---

## 需求分析

```text
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
原始描述："重写 getTicker 方法，理解服务端 Tick 与客户端表现的职责差异，
实现自动生成粒子效果，实现自动融化冰块功能，测试 Tick 更新逻辑、
性能边界与稳定性"

├─ 集编号：A11
├─ 核心主题：方块的动态运行逻辑（Tick 机制）+ 粒子效果 + 世界修改
├─ 预期受众：已完成 A10，掌握 BlockEntity NBT 读写
├─ 前置知识：BlockEntity NBT 读写、Level API、服务端/客户端分离模型
├─ 技术难度：★★★★☆（中上）
│   - 需要建立"每秒 20 tick"的频率概念
│   - 需要掌握服务端/客户端的逻辑分工
│   - 需要理解粒子系统的服务端生成机制
│   - 需要理解修改世界方块（融冰）的性能考量
├─ 预期时长：8-10 分钟
├─ 前置条件：已完成 A10，方块实体已正确注册并能存储数据
├─ 已有素材：SolarEnergyAccumulatorBlockEntity（天空光照检测 + 融冰 + 粒子）
│           SolarBatteryBlockEntity（无条件自动恢复 + 粒子 + 融冰）
└─ 交付目标：图文内容稿（本文件）+ 两个完整的 tick 实现示例
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
```

---

## 教学目标

```text
【A11 集 教学目标】
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
知识目标：
  ✓ 理解 MC 的 Tick 频率模型（20 tick/秒）
  ✓ 掌握 getTicker 方法的作用：注册一个 tick 监听器
  ✓ 理解为什么 tick 逻辑必须运行在服务端
  ✓ 理解客户端渲染与服务端数据的分工边界
  ✓ 掌握 level.addParticle 的粒子生成机制
  ✓ 掌握 level.setBlock 修改世界方块的方法

能力目标：
  ✓ 能为方块实体重写正确的 getTicker + tick() 组合
  ✓ 能通过 level.getGameTime() % N 实现"降频执行"
  ✓ 能使用 level.addParticle 生成粒子效果
  ✓ 能通过 BlockPos.betweenClosed 遍历区域并修改方块
  ✓ 能在 tick 中平衡功能与性能开销

情感目标：
  ✓ 建立"服务端是权威，客户端是表现"的架构认知
  ✓ 理解"每 tick 都做 → 卡顿"的性能边界意识
  ✓ 为后续能量输出（与其他模组对接）和容器界面（A12）打基础
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
```

---

## 知识点图谱

```text
【A11 集 知识点图谱】
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
一级目录                        二级目录                          三级目录
───────────────────────────────────────────────────────────────────────────────
1. Tick 机制原理              1.1 MC 的 tick 频率模型           1.1.1 20 tick / 秒
    （理论基础）               1.2 为什么需要 getTicker         1.1.2 BlockEntity 不是自动 tick
                              1.3 getTicker vs tick() 的关系   1.2.1 getTicker 注册 ticker
                                                                 1.2.2 tick() 是每次 tick 的回调
                                                                 1.3.1 Level.blockEntityTick 调度

2. 服务端/客户端分工           2.1 为什么 tick 必须在服务端     2.1.1 客户端 tick 会导致数据不同步
    （关键架构认知）           2.2 服务端能做 / 不能做          2.2.1 服务端：写数据、改世界、广播
                                                                 2.2.2 客户端：只渲染
                              2.3 level.addParticle 的意义    2.3.1 服务端生成 → 自动广播给客户端

3. getTicker 的正确写法       3.1 BaseEntityBlock.createTickerHelper 3.1.1 类型安全检查
    （SolarEnergyAccumulator 3.2 手动实现 getTicker           3.2.1 检查 BlockEntityType
     Block）                   3.3 为什么 getTicker 要 null 检查 3.3.1 level.isClientSide 过滤客户端
                                                                 3.3.2 方块类型错误时返回 null

4. tick() 能量累积逻辑         4.1 每 tick 能量累积（电池）     4.1.1 energy += energyPerTick
    （两种累积策略）           4.2 按秒累积（聚能器）           4.1.2 setChanged() 标记脏数据
                                                                 4.2.1 level.getGameTime() % 20 == 0
                                                                 4.2.2 energyPerTick * 20 的语义
                                                                 4.2.3 为什么不每 tick 做检测

5. 粒子效果实现               5.1 ParticleTypes 常用粒子类型   5.1.1 END_ROD：末地烛
    （level.addParticle）     5.2 位置与速度参数               5.1.2 SMALL_FLAME：小火焰
                                                                 5.2.1 x + 0.5 中心化
                                                                 5.2.2 粒子速度/偏移量
                              5.3 降频生成（避免每 tick 生成） 5.3.1 PARTICLE_INTERVAL = 5
                                                                 5.3.2 随机偏移的视觉感

6. 融冰逻辑实现               6.1 能量比例 → 融冰半径          6.1.1 radius = 1 + (energy / maxEnergy) * MAX
    （level.setBlock）         6.2 BlockPos.betweenClosed      6.2.1 从 min 到 max 的遍历
                              6.3 state.is(Blocks.ICE) 检查   6.3.1 只处理 ICE / FROSTED_ICE
                              6.4 level.setBlock 设置水        6.4.1 flag 参数含义
                              6.5 为什么每 40 tick 检查一次    6.5.1 融冰不需要秒级响应
                                                                 6.5.2 降低遍历开销

7. 性能边界与稳定性           7.1 每 tick 能做的事有限         7.1.1 大量方块 tick → TPS 下降
    （性能优化）               7.2 降频策略总结                7.2.1 tick 频率降为每秒一次
                                                                 7.2.2 融冰检查间隔降为 40 tick
                                                                 7.2.3 粒子降为每 5 tick 一次
                              7.3 如何调试 TPS 问题           7.3.1 /tick 命令查看各区域耗时
                                                                 7.3.2 Spark profiler 定位热点
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
```

---

## 主体内容

---

### 第一步：Tick 机制原理 — 让方块"活"起来

**教学目的**：理解为什么需要 `getTicker`，以及它与 `tick()` 的关系。

BlockEntity 被创建后，**MC 不会自动调用它的任何方法**。要让方块"动"起来，你需要告诉 MC：

> "这个方块实体每 tick 需要被调用一次"

MC 的 Tick 频率是 **20 tick / 秒**，意味着理想情况下你的 `tick()` 方法会被调用 20 次 / 秒。

```text
【MC 的 Tick 调度】
Level.tick()
    ↓
Level.blockEntityTick()    ← 遍历所有 chunk 中的 BlockEntity
    ↓
对每个有 ticker 的实体：
    ticker.tick(level, pos, state, entity)    ← 调用我们的 tick 逻辑
```

**关键问题：MC 怎么知道"这个实体需要 tick"？**

答案：通过方块的 `getTicker()` 方法。它返回一个 `BlockEntityTicker`——告诉 MC "这个实体需要 tick"。如果返回 `null`，MC 就跳过它。

```text
┌──────────────────────────────────────────────────────────────────┐
│  方块（Block）             方块实体（BlockEntity）                │
│                                                               │
│  getTicker() ── 返回 ──► BlockEntityTicker                     │
│                                    │                           │
│                                    ▼                           │
│                                tick() 回调                      │
│                                                               │
│  【职责】注册 ticker            【职责】每 tick 的业务逻辑         │
│  【频率】仅注册一次             【频率】每秒 20 次                 │
└──────────────────────────────────────────────────────────────────┘
```

### 第二步：服务端 / 客户端分工 — 为什么 tick 必须在服务端

**教学目的**：建立"服务端是权威数据来源，客户端只负责渲染"的架构认知。

MC 是一个**客户端-服务器架构**的游戏。哪怕你单人游戏，MC 内部也运行着一个内嵌的服务端。

```text
【双实例模型】
          ┌──────────────── 服务端（权威） ────────────────┐
          │  · 持有所有实体的真实数据                        │
          │  · 可以写入数据、修改世界、广播数据包              │
          │  · 是"真相"的来源                                │
          └──────────────────┬────────────────────────────┘
                             │  网络同步（通过 getUpdatePacket /
                             │  区块加载时的 getUpdateTag）
                             ▼
          ┌──────────────── 客户端（表现） ────────────────┐
          │  · 只持有数据的"只读快照"                        │
          │  · 负责渲染粒子、播放音效、处理输入                │
          │  · 不能写入存档，不能作为"真相"来源                │
          └──────────────────────────────────────────────────┘
```

**所以 tick 逻辑必须写在服务端**：

```java
// 在 SolarEnergyAccumulatorBlock.getTicker 中：
public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
        Level level, @NonNull BlockState state, @NonNull BlockEntityType<T> type) {

    // ① 过滤客户端：客户端侧不 tick，让服务端统一处理
    if (level.isClientSide()) return null;

    // ② 校验 BlockEntityType：确保是我们的实体
    if (type != SolarBlockRegistration.BLOCK_ENTITY_SOLAR_ACCUMULATOR.get()) return null;

    // ③ 返回 ticker：每 tick 调用一次 entity.tick()
    return (_, _, _, entity) -> {
        if (entity instanceof SolarEnergyAccumulatorBlockEntity coreEntity) {
            coreEntity.tick();
        }
    };
}
```

**关于 `BaseEntityBlock.createTickerHelper`**：

MC 官方提供了一个辅助方法简化上面的步骤：

```java
// 官方版本：类型安全 + 自动校验
return createTickerHelper(
    type,                                      // 实际传入的 type
    SolarBlockRegistration.BLOCK_ENTITY_SOLAR_ACCUMULATOR.get(),  // 期望的 type
    (lv, _, _, entity) -> ((SolarEnergyAccumulatorBlockEntity)entity).tick()
);
```

**两种写法的效果一致**：在 `level.isClientSide()` 为 false 时返回一个 ticker。选择哪种取决于个人风格。

### 第三步：tick() 的三种典型逻辑 — 能量累积 / 粒子 / 融冰

**教学目的**：三个独立的功能模块分别讲解，然后组合成完整的 `tick()` 方法。

#### 3.1 能量累积：两种策略

**策略 A：每 tick 累积（电池模式）**

```java
// 电池：不管环境，只要不满就持续加能量
public void tick() {
    if (level == null) return;
    if (energy >= maxEnergy) return;

    long gained = Math.min(energyPerTick, maxEnergy - energy);
    if (gained > 0) {
        energy += gained;
        setChanged();
    }
}
```

**策略 B：按秒累积 + 环境检测（聚能器模式）**

```java
// 聚能器：必须能"看到天空"，并且每 20 tick（1 秒）累积一次
public void tick() {
    if (level == null) return;
    if (energy >= maxEnergy) return;

    // 按秒执行：gameTime % 20 == 0 时才检测天空、累积能量
    if (level.getGameTime() % 20 == 0L) {
        // 必须能看到天空（直接看到阳光）
        BlockPos skyPos = worldPosition.above();
        if (level.canSeeSky(skyPos)) {
            long gained = Math.min(energyPerTick * 20, maxEnergy - energy);
            if (gained > 0) {
                energy += gained;
                spawnAccumulatorParticles();   // 有能量增加时生成粒子
                setChanged();
            }
        }
    }
}
```

**为什么聚能器用"按秒"而电池用"每 tick"？**

| 维度 | 聚能器（每秒一次） | 电池（每 tick 一次） |
|---|---|---|
| 环境检测 | 需要检查 `canSeeSky` —— 相对 expensive | 不需要 |
| 逻辑意图 | "吸收阳光"是一个"慢动作"的概念 | "自动缓慢充电"是微秒级的概念 |
| 性能考量 | 环境检测开销大，降频减少 CPU 占用 | 逻辑简单（只需一个加法），每 tick 也 OK |
| 粒子频率 | 每秒一次粒子刚刚好（视觉明显 + 不卡顿） | 每 5 tick 一次粒子（避免"刷屏"） |

> 🎯 **关于 `energyPerTick * 20` 的理解**：在按秒累积的模式下，`energyPerTick` 实际上是"每 tick 的基础能量"，乘以 20 得到每秒的能量。如果觉得这个命名混乱，可以将字段改名为 `energyPerSecond`，直接在 tick 中使用 `energyPerSecond` 而不需要乘 20。两种写法结果等价。

#### 3.2 粒子效果：`level.addParticle`

**教学目的**：理解粒子生成的服务端广播机制。

```java
// 在 SolarEnergyAccumulatorBlockEntity 中：
private void spawnAccumulatorParticles() {
    double x = worldPosition.getX() + 0.5;  // +0.5 中心化到方块中心
    double y = worldPosition.getY() + 0.8;  // 偏顶部，让粒子向上飘散
    double z = worldPosition.getZ() + 0.5;

    // END_ROD：末地烛粒子——向四周缓慢散开，体现"吸收"的感觉
    Random rand = new Random();
    for (int i = 0; i < 10; i++) {
        double ox = (rand.nextDouble() - 0.5) * 0.4;
        double oz = (rand.nextDouble() - 0.5) * 0.4;
        double vy = rand.nextDouble() * 0.05 + 0.02;
        level.addParticle(
            ParticleTypes.END_ROD,    // 粒子类型
            x + ox, y, z + oz,        // 生成位置（x, y, z）
            ox * 0.3, vy, oz * 0.3    // 粒子速度（xd, yd, zd）
        );
    }

    // INSTANT_EFFECT：闪光粒子——点缀"能量集中"的视觉感
    for (int i = 0; i < 2; i++) {
        level.addParticle(ParticleTypes.INSTANT_EFFECT, x, y, z,
            (rand.nextDouble() - 0.5) * 0.2,
            rand.nextDouble() * 0.1,
            (rand.nextDouble() - 0.5) * 0.2);
    }
}
```

**`addParticle` 的七个参数**：

```java
level.addParticle(
    ParticleOptions particle,   // 粒子类型：END_ROD / SMALL_FLAME / 等
    double x, double y, double z,  // 生成位置（方块中心用 pos+0.5）
    double xd, double yd, double zd // 粒子的速度/偏移（每 tick 移动多少格）
);
```

**为什么粒子要"降频"生成？**

- 如果每 tick 都生成粒子 → 1 秒 20 次 × 12 粒子 = 240 粒子/秒 → 客户端渲染卡顿
- 降频到每 5 tick 生成一次 → 4 次/秒 × 12 粒子 = 48 粒子/秒 → 仍然有视觉感但开销小 5 倍

```java
// 降频示例：在电池 tick 中，每 5 tick 生成一次粒子
if (level.getGameTime() % 5 == 0L) {
    spawnBatteryParticles();
}
```

**常用粒子类型**：

| 类型 | 视觉感 | 适用场景 |
|---|---|---|
| `END_ROD` | 末地烛 — 紫色/白色长条，向一个方向缓慢飘散 | 能量、魔法、吸收 |
| `SMALL_FLAME` | 小火焰 — 橘红色，向上飘动 | 发热、燃烧 |
| `INSTANT_EFFECT` | 闪光 — 白色星状，瞬间消失 | 能量集中、完成 |
| `EXPLOSION` | 爆炸 — 白色膨胀球 | 大型特效（谨慎使用） |
| `DRIPPING_WATER` / `DRIPPING_LAVA` | 滴落 | 液体相关 |
| `ENCHANTED_HIT` | 附魔打击 — 紫色光点 | 武器/魔法 |

#### 3.3 融冰逻辑：修改世界方块

**教学目的**：理解 `level.setBlock` 的正确用法 + 性能考量。

```java
// 在 SolarEnergyAccumulatorBlockEntity 中：
private static final long MELT_CHECK_INTERVAL = 40L;   // 每 2 秒检查一次
private static final int MAX_MELT_RADIUS = 4;          // 满能量时的融冰半径

// 在 tick() 中：if (level.getGameTime() % MELT_CHECK_INTERVAL == 0L && energy > 0) meltNearbyIce();

private void meltNearbyIce() {
    // ── 1. 根据能量比例计算融冰半径 ──
    //    energy = 0     → radius = 1（只融相邻方块）
    //    energy = max   → radius = 1 + MAX_MELT_RADIUS = 5（大范围融冰）
    int radius = 1 + (int) ((energy / (double) maxEnergy) * MAX_MELT_RADIUS);
    if (radius < 1) radius = 1;

    // ── 2. 计算遍历范围 ──
    BlockPos min = worldPosition.offset(-radius, -radius, -radius);
    BlockPos max = worldPosition.offset(radius, radius, radius);

    // ── 3. 遍历区域并处理冰块 ──
    for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
        BlockState state = level.getBlockState(pos);
        if (state.is(Blocks.ICE)) {
            level.setBlock(pos, Blocks.WATER.defaultBlockState(), 3);
        } else if (state.is(Blocks.FROSTED_ICE)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        }
    }
}
```

**`level.setBlock(pos, state, flags)` 的 flag 参数**：

| 值 | 含义 | 说明 |
|---|---|---|
| `1` | 更新邻居 | 通知相邻方块"我变了" |
| `2` | 发送到客户端 | 让客户端知道方块变化（用于渲染） |
| `4` | 禁止重新放置 | 防止某些方块"自我重置" |
| `3` = `1 + 2` | 最常用 | 更新邻居 + 通知客户端 |

**为什么融冰要"每 40 tick 检查一次"？**

融冰是一个"慢变化"——不需要每 tick 都检查。每 2 秒（40 tick）检查一次，视觉上完全足够，性能开销降低 20 倍。

**半径计算公式的意义**：

```text
当 energy = 0:      radius = 1
当 energy = 50%:    radius = 1 + 0.5 * 4 = 3
当 energy = 100%:   radius = 1 + 1 * 4 = 5

→ 能量越多，融冰范围越大，符合"越热融化越多"的直觉

电池的 MAX_MELT_RADIUS = 6（因为电池能量上限更高）
聚能器的 MAX_MELT_RADIUS = 4
```

---

### 第四步：完整 tick() 方法 — 三个逻辑组合

**教学目的**：把能量累积 + 粒子 + 融冰组合成一个完整的 tick 方法。

#### 4.1 聚能器（按秒累积 + 天空检测）

```java
// 每 tick 都被调用（因为 getTicker 已经过滤了客户端）
public void tick() {
    if (level == null) return;

    // ── 融冰检查：每 MELT_CHECK_INTERVAL（40 tick）执行一次 ──
    if (level.getGameTime() % MELT_CHECK_INTERVAL == 0L && energy > 0) {
        meltNearbyIce();
    }

    // 能量已满：退出
    if (energy >= maxEnergy) return;

    // ── 能量累积：每秒一次（每 20 tick） ──
    if (level.getGameTime() % 20 == 0L) {
        // 天空检测：必须能看到天空才能聚能
        BlockPos skyPos = worldPosition.above();
        if (level.canSeeSky(skyPos)) {
            long gained = Math.min(energyPerTick * 20, maxEnergy - energy);
            if (gained > 0) {
                energy += gained;
                spawnAccumulatorParticles();   // 有能量增加时生成粒子
                setChanged();
            }
        }
    }
}
```

#### 4.2 电池（每 tick 累积 + 粒子降频）

```java
public void tick() {
    if (level == null) return;

    // ── 融冰检查 ──
    if (level.getGameTime() % MELT_CHECK_INTERVAL == 0L && energy > 0) {
        meltNearbyIce();
    }

    if (energy >= maxEnergy) return;

    // ── 能量累积：每 tick 都加（因为电池能量很小，不检测环境） ──
    long gained = Math.min(energyPerTick, maxEnergy - energy);
    if (gained > 0) {
        energy += gained;
        // 粒子降频生成：每 5 tick 一次
        if (level.getGameTime() % PARTICLE_INTERVAL == 0L) {
            spawnBatteryParticles();
        }
        setChanged();
    }
}
```

---

### 第五步：性能边界与稳定性

**教学目的**：理解"大量方块 tick 会拖慢 TPS"，以及如何监控和优化。

#### 5.1 TPS 与 Tick 时间预算

```text
20 tick / 秒 意味着：
  每 tick 可用时间 = 1000 ms / 20 = 50 ms

如果某个 tick 中，所有方块实体的 tick() 总耗时 > 50 ms → TPS 下降

例：你在世界中放了 1000 个聚能器
    每个 tick 做的事：检查天空 + 粒子 + 融冰遍历
    → 很可能超过 50 ms 的时间预算
    → TPS 从 20 下降到 15、10、更低
```

#### 5.2 我们项目中使用的降频策略总结

| 逻辑 | 频率 | 相对开销 |
|---|---|---|
| 能量累积（电池） | 20 / 秒 | 1×（每 tick 一个加法） |
| 能量累积（聚能器） | 1 / 秒 | 0.05×（每秒一次天空检测） |
| 粒子效果（两者） | 4 / 秒 | 0.2×（每 5 tick 一次） |
| 融冰检查（两者） | 0.5 / 秒 | 0.025×（每 40 tick 一次） |

#### 5.3 进一步的优化方向（可选，供拓展）

```text
1. 方块非激活区块跳过：
   level.shouldTickBlocksAt(pos) → 被玩家卸载的区块自动不 tick
   （MC 内部已经实现）

2. 使用 Random 分散 tick 起点：
   (level.getGameTime() + pos.hashCode() % 20) % 20 == 0
   避免"同一时刻所有方块一起 tick"造成的尖峰

3. 限制同时融冰的方块数：
   在 for 循环中加计数器，达到上限后 break
   （当前实现没有这个问题，因为融冰范围小）

4. 能量已满时快速 return：
   if (energy >= maxEnergy) return;  // 已在代码中实现
   避免不必要的世界操作
```

#### 5.4 调试工具

| 工具 | 用法 | 能看到什么 |
|---|---|---|
| `/tick` | 原版命令 | 查看各区域的 tick 耗时、TPS |
| `/spark profiler` | Spark 模组 | 精确定位 tick 中的性能热点 |
| `/debug start` / `stop` | 原版 | 生成调试报告，含 tick 统计 |

---

## 完整代码清单（可复制粘贴）

### SolarEnergyAccumulatorBlock.java（getTicker 部分）

```java
@Override
public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
        Level level, @NonNull BlockState state, @NonNull BlockEntityType<T> type) {
    // 只在服务端 tick
    if (level.isClientSide()) return null;
    // 只对正确的 BlockEntityType 返回 ticker
    if (type != SolarBlockRegistration.BLOCK_ENTITY_SOLAR_ACCUMULATOR.get()) return null;
    // 返回 ticker
    return (_, _, _, entity) -> {
        if (entity instanceof SolarEnergyAccumulatorBlockEntity coreEntity) {
            coreEntity.tick();
        }
    };
}
```

### SolarEnergyAccumulatorBlockEntity.java（tick + 粒子 + 融冰）

```java
public class SolarEnergyAccumulatorBlockEntity extends BaseBlockEntity {

    private static final String TAG_ENERGY = "Energy";
    private static final long PARTICLE_INTERVAL = 5L;
    private static final long MELT_CHECK_INTERVAL = 40L;
    private static final int MAX_MELT_RADIUS = 4;

    @Getter private long energy;
    @Getter private long maxEnergy;
    @Getter private long energyPerTick;

    // 构造器、NBT 读写（见 A10）...

    public void tick() {
        if (level == null) return;

        if (level.getGameTime() % MELT_CHECK_INTERVAL == 0L && energy > 0) {
            meltNearbyIce();
        }

        if (energy >= maxEnergy) return;

        if (level.getGameTime() % 20 == 0L) {
            BlockPos skyPos = worldPosition.above();
            if (level.canSeeSky(skyPos)) {
                long gained = Math.min(energyPerTick * 20, maxEnergy - energy);
                if (gained > 0) {
                    energy += gained;
                    spawnAccumulatorParticles();
                    setChanged();
                }
            }
        }
    }

    private void spawnAccumulatorParticles() {
        double x = worldPosition.getX() + 0.5;
        double y = worldPosition.getY() + 0.8;
        double z = worldPosition.getZ() + 0.5;
        Random rand = new Random();
        for (int i = 0; i < 10; i++) {
            double ox = (rand.nextDouble() - 0.5) * 0.4;
            double oz = (rand.nextDouble() - 0.5) * 0.4;
            double vy = rand.nextDouble() * 0.05 + 0.02;
            level.addParticle(ParticleTypes.END_ROD, x + ox, y, z + oz,
                    ox * 0.3, vy, oz * 0.3);
        }
        for (int i = 0; i < 2; i++) {
            level.addParticle(ParticleTypes.INSTANT_EFFECT, x, y, z,
                    (rand.nextDouble() - 0.5) * 0.2,
                    rand.nextDouble() * 0.1,
                    (rand.nextDouble() - 0.5) * 0.2);
        }
    }

    private void meltNearbyIce() {
        int radius = 1 + (int) ((energy / (double) maxEnergy) * MAX_MELT_RADIUS);
        if (radius < 1) radius = 1;
        BlockPos min = worldPosition.offset(-radius, -radius, -radius);
        BlockPos max = worldPosition.offset(radius, radius, radius);
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            BlockState state = level.getBlockState(pos);
            if (state.is(Blocks.ICE)) {
                level.setBlock(pos, Blocks.WATER.defaultBlockState(), 3);
            } else if (state.is(Blocks.FROSTED_ICE)) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            }
        }
    }
}
```

### SolarBatteryBlockEntity.java（tick + 粒子 + 融冰）

```java
public class SolarBatteryBlockEntity extends BaseBlockEntity {

    private static final String TAG_ENERGY = "Energy";
    private static final long PARTICLE_INTERVAL = 5L;
    private static final long MELT_CHECK_INTERVAL = 40L;
    private static final int MAX_MELT_RADIUS = 6;

    @Getter private long energy;
    @Getter private long maxEnergy;
    @Getter private long energyPerTick;

    // 构造器、NBT 读写（见 A10）...

    public void tick() {
        if (level == null) return;

        if (level.getGameTime() % MELT_CHECK_INTERVAL == 0L && energy > 0) {
            meltNearbyIce();
        }

        if (energy >= maxEnergy) return;

        long gained = Math.min(energyPerTick, maxEnergy - energy);
        if (gained > 0) {
            energy += gained;
            if (level.getGameTime() % PARTICLE_INTERVAL == 0L) {
                spawnBatteryParticles();
            }
            setChanged();
        }
    }

    private void spawnBatteryParticles() {
        double x = worldPosition.getX() + 0.5;
        double y = worldPosition.getY() + 0.5;
        double z = worldPosition.getZ() + 0.5;
        Random rand = new Random();
        for (int i = 0; i < 4; i++) {
            double ox = (rand.nextDouble() - 0.5) * 0.3;
            double oz = (rand.nextDouble() - 0.5) * 0.3;
            level.addParticle(ParticleTypes.SMALL_FLAME, x + ox, y, z + oz,
                    ox * 0.1, 0.03, oz * 0.1);
        }
        for (int i = 0; i < 2; i++) {
            double ox = (rand.nextDouble() - 0.5) * 0.3;
            double oz = (rand.nextDouble() - 0.5) * 0.3;
            level.addParticle(ParticleTypes.END_ROD, x + ox, y, z + oz,
                    ox * 0.05, 0.02, oz * 0.05);
        }
    }

    private void meltNearbyIce() {
        int radius = 1 + (int) ((energy / (double) maxEnergy) * MAX_MELT_RADIUS);
        if (radius < 1) radius = 1;
        BlockPos min = worldPosition.offset(-radius, -radius, -radius);
        BlockPos max = worldPosition.offset(radius, radius, radius);
        for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
            BlockState state = level.getBlockState(pos);
            if (state.is(Blocks.ICE)) {
                level.setBlock(pos, Blocks.WATER.defaultBlockState(), 3);
            } else if (state.is(Blocks.FROSTED_ICE)) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            }
        }
    }
}
```

---

## 避坑清单

| # | 坑点 | 说明 | 如何避免 |
|---|---|---|---|
| 1 | 忘了 `level.isClientSide()` 过滤 | 客户端 tick 会做重复计算，且数据不同步 | 在 `getTicker` 第一行判断并 `return null` |
| 2 | 每 tick 都做昂贵操作 | `canSeeSky` / 遍历融冰范围 → 大量方块时卡顿 | 用 `getGameTime() % N == 0` 降频 |
| 3 | 每 tick 都生成粒子 | 粒子数爆炸 → 客户端渲染卡顿 | `PARTICLE_INTERVAL` 降频 + 限制粒子数 |
| 4 | 融冰范围太大 | 半径 10 → 每 2 秒遍历 21³ = 9261 个位置 | 限制 `MAX_MELT_RADIUS`，用能量比例控制 |
| 5 | `setChanged()` 漏写 | 粒子/融冰都没问题，但重启游戏能量没了 | 每次修改 energy 后必须调用 |
| 6 | 在客户端调用 `level.setBlock` | 客户端修改不会同步到服务端 → 视觉幻觉 + 重置 | `getTicker` 已过滤，确保只在服务端改世界 |
| 7 | 粒子类型拼写错误 | 找不到粒子 → 编译错误或运行时 NPE | 使用 IDE 自动补全，参照 `ParticleTypes` 常量 |
| 8 | 忘了 `level == null` 判断 | BlockEntity 在某些时刻 level 可能是 null | tick 方法第一行 `if (level == null) return;` |

---

## 下集预告（A12）

A10 + A11 我们完成了 BlockEntity 的"静态数据存储 + 动态 tick 逻辑"拼图。但玩家还**不能与方块交互**——不能把物品放进去、不能通过界面查看能量、不能与能量管道/机器对接。

A12 我们将引入 **容器界面**（`Menu` + `Screen`）：

```text
当前完成：
  ┌─ 能量存储（NBT）         ── 能量累积（tick）
  └─ 粒子效果 + 融冰（视觉） ──

A12 完成：
  ┌─ 容器界面（Menu + Screen）
  ├─ 能量显示（可视化进度条）
  └─ 物品槽 + 能量交换（与其他模组对接）
```