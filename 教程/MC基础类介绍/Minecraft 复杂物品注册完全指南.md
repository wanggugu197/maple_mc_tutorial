# Minecraft 复杂物品注册完全指南

## 一、前言

欢迎来到 Minecraft 模组开发的物品系统世界！本指南将带你从零开始，深入理解如何创建和注册复杂物品。我们将从基础的 `Item.Properties` 配置开始，逐步深入到 `ComponentItem` 组件化系统，帮助你构建高效、可复用的物品代码。

---

## 二、Item.Properties 详解

### 2.1 什么是 Item.Properties

`Item.Properties` 是 Minecraft 物品创建的配置类，采用 **Builder 模式** 设计，通过链式调用为物品设置各种属性。

```java
// 典型使用方式
new Item(new Item.Properties()
    .stacksTo(64)
    .rarity(Rarity.RARE)
    .fireResistant());
```

### 2.2 核心配置方法

#### 2.2.1 基础属性

| 方法 | 作用 | 示例 |
|------|------|------|
| `stacksTo(int max)` | 设置最大堆叠数 | `.stacksTo(64)` |
| `durability(int max)` | 设置耐久值（自动设为不可堆叠） | `.durability(100)` |
| `rarity(Rarity)` | 设置稀有度 | `.rarity(Rarity.EPIC)` |

**稀有度等级**：
- `COMMON`（白色）→ `UNCOMMON`（黄色）→ `RARE`（蓝色）→ `EPIC`（紫色）

#### 2.2.2 交互属性

```java
// 右键使用后转换为其他物品
.usingConvertsTo(Items.STICK)

// 设置使用冷却时间（秒）
.useCooldown(2.0F)

// 防火属性（不会被火焰/岩浆销毁）
.fireResistant()
```

#### 2.2.3 修复与附魔

```java
// 设置可附魔等级
.enchantable(10)

// 设置修复材料（单个物品）
.repairable(Items.IRON_INGOT)

// 设置修复材料（标签组）
.repairable(ItemTags.PLANKS)
```

#### 2.2.4 装备系统

```java
// 可装备到指定槽位
.equippable(EquipmentSlot.MAINHAND)

// 可装备但不可切换（如绑定物品）
.equippableUnswappable(EquipmentSlot.CHEST)
```

### 2.3 工具与武器配置

#### 2.3.1 基础工具

```java
// 创建镐子
.pickaxe(ToolMaterial.IRON, 1.0F, -2.8F)

// 创建剑
.sword(ToolMaterial.DIAMOND, 3.0F, -2.4F)

// 创建斧头
.axe(ToolMaterial.NETHERITE, 5.0F, -3.1F)
```

**工具材质属性表**：

| 材质 | 耐久 | 挖掘速度 | 攻击伤害加成 |
|------|------|----------|--------------|
| `WOOD` | 59 | 2.0 | 0 |
| `STONE` | 131 | 4.0 | 1 |
| `IRON` | 250 | 6.0 | 2 |
| `DIAMOND` | 1561 | 8.0 | 3 |
| `NETHERITE` | 2031 | 9.0 | 4 |

#### 2.3.2 食物配置

```java
.food(new FoodProperties.Builder()
    .nutrition(5)           // 恢复5点饥饿值
    .saturationMod(0.6F)    // 饱和度系数
    .meat()                 // 标记为肉类（狗可食用）
    .alwaysEdible()         // 即使饱食度满也可食用
    .effect(new MobEffectInstance(MobEffects.REGENERATION, 200), 1.0F)  // 食用后获得效果
    .build())
```

### 2.4 完整示例：创建自定义工具

```java
public static final RegistryObject<Item> MY_TOOL = ITEMS.register("my_tool",
    () -> new Item(new Item.Properties()
        .stacksTo(1)
        .durability(500)
        .rarity(Rarity.RARE)
        .enchantable(15)
        .repairable(Items.DIAMOND)
        .fireResistant()));
```

---

## 三、Item 类关键函数

### 3.1 交互类方法

#### 3.1.1 useOn - 右键点击方块

```java
@Override
public InteractionResult useOn(UseOnContext context) {
    // context包含：点击位置、目标方块、玩家、手持物品、交互手等信息
    BlockPos pos = context.getClickedPos();
    Player player = context.getPlayer();
    Level level = context.getLevel();
    
    // 示例：右键放置方块时播放音效
    if (!level.isClientSide()) {
        level.playSound(null, pos, SoundEvents.BLOCK_STONE_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
    }
    
    return InteractionResult.SUCCESS;
}
```

#### 3.1.2 use - 右键点击空气

```java
@Override
public InteractionResult use(Level level, Player player, InteractionHand hand) {
    ItemStack stack = player.getItemInHand(hand);
    
    // 示例：发送系统消息
    if (!level.isClientSide()) {
        player.sendSystemMessage(Component.literal("你使用了物品！"));
    }
    
    // 消耗物品
    stack.shrink(1);
    
    return InteractionResult.SUCCESS;
}
```

### 3.2 耐久条显示方法

#### 3.2.1 isBarVisible - 是否显示进度条

```java
@Override
public boolean isBarVisible(ItemStack stack) {
    // 默认：有耐久损坏时显示
    return stack.isDamaged();
    
    // 自定义：能量条显示条件
    // return stack.getOrCreateTag().getInt("Energy") > 0;
}
```

#### 3.2.2 getBarWidth - 进度条宽度

```java
@Override
public int getBarWidth(ItemStack stack) {
    // 默认：耐久条计算
    return Mth.clamp(Math.round(13.0F - stack.getDamageValue() * 13.0F / stack.getMaxDamage()), 0, 13);
    
    // 自定义：能量条计算
    // return (int) (13.0F * currentEnergy / maxEnergy);
}
```

#### 3.2.3 getBarColor - 进度条颜色

```java
@Override
public int getBarColor(ItemStack stack) {
    // 默认：红→黄→绿渐变
    int maxDamage = stack.getMaxDamage();
    float healthPercentage = Math.max(0.0F, ((float)maxDamage - stack.getDamageValue()) / maxDamage);
    return Mth.hsvToRgb(healthPercentage / 3.0F, 1.0F, 1.0F);
    
    // 自定义颜色
    // return 0x00FF00; // 绿色
}
```

### 3.3 物品更新方法

#### 3.3.1 inventoryTick - 物品栏每刻更新

```java
@Override
public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, 
                          int slotId, boolean isSelected) {
    // 每游戏刻（20次/秒）执行
    if (!level.isClientSide() && entity instanceof Player player) {
        // 示例：每秒恢复1点耐久
        if (level.getGameTime() % 20 == 0 && stack.isDamaged()) {
            stack.setDamageValue(stack.getDamageValue() - 1);
        }
    }
}
```

### 3.4 工具提示方法

#### 3.4.1 appendHoverText - 添加提示信息

```java
@Override
public void appendHoverText(ItemStack stack, @Nullable Level level, 
                           List<Component> tooltip, TooltipFlag flag) {
    super.appendHoverText(stack, level, tooltip, flag);
    
    // 添加自定义提示行
    tooltip.add(Component.literal("这是一个自定义物品"));
    tooltip.add(Component.literal("右键使用可以获得特殊效果"));
}
```

---

## 四、ComponentItem 组件化系统

### 4.1 为什么需要 ComponentItem

传统物品开发存在以下问题：

| 问题 | 传统方式 | ComponentItem 方式 |
|------|----------|-------------------|
| 代码复用 | 通过继承实现，导致继承层级过深 | 通过附件组合，高复用性 |
| 扩展性 | 新增行为需修改现有类 | 只需添加新附件 |
| 耦合度 | 高耦合，修改影响大 | 低耦合，独立开发测试 |

### 4.2 核心概念

#### 4.2.1 IComponentItem 接口

定义可挂载附件的物品契约：

```java
public interface IComponentItem<T extends IComponentItem<T>> {
    void attachAttachment(ItemAttachment<T> attachment);
    List<ItemAttachment<T>> getAttachments();
}
```

#### 4.2.2 ItemAttachment 基类

所有行为附件的父类，提供三类回调接口：

**1. 短路类（交互类）**
- 按顺序调用，首个返回非 `PASS` 的结果即为最终结果
- `useOn()` - 右键点击方块
- `use()` - 右键点击空气

**2. 首命中类（显示类）**
- 按顺序调用，首个返回非 `null` 的结果即为最终结果
- `isBarVisible()` - 控制进度条显示
- `getBarWidth()` - 返回进度条宽度
- `getBarColor()` - 返回进度条颜色

**3. 累加类（更新/提示类）**
- 所有实现该方法的附件都会被调用
- `collectTooltipNodes()` - 添加提示信息
- `inventoryTick()` - 物品栏每刻更新

### 4.3 创建自定义附件

#### 4.3.1 示例1：右键发送消息附件

```java
public class MessageOnUseAttachment extends ItemAttachment<ComponentItem> {
    private final String message;

    public MessageOnUseAttachment(String message) {
        this.message = message;
    }

    @Override
    public InteractionResult use(ComponentItem item, Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide) {
            player.sendSystemMessage(Component.literal(message));
        }
        return InteractionResult.SUCCESS;  // 短路，不再调用后续附件
    }
}
```

#### 4.3.2 示例2：能量条显示附件

```java
public class EnergyBarAttachment extends ItemAttachment<ComponentItem> {
    private static final int MAX_ENERGY = 1000;

    @Override
    public Boolean isBarVisible(ComponentItem item, ItemStack stack) {
        return stack.getOrCreateTag().getInt("Energy") > 0;
    }

    @Override
    public Integer getBarWidth(ComponentItem item, ItemStack stack) {
        return (int) (13.0F * stack.getOrCreateTag().getInt("Energy") / MAX_ENERGY);
    }

    @Override
    public Integer getBarColor(ComponentItem item, ItemStack stack) {
        return 0x00FF00;  // 绿色
    }
}
```

#### 4.3.3 示例3：能量充能附件

```java
public class EnergyRechargeAttachment extends ItemAttachment<ComponentItem> {
    private static final int MAX_ENERGY = 1000;
    private static final int RECHARGE_PER_TICK = 1;

    @Override
    public void inventoryTick(ComponentItem item, ItemStack stack, ServerLevel level, 
                            Entity entity, EquipmentSlot slot) {
        int currentEnergy = stack.getOrCreateTag().getInt("Energy");
        if (currentEnergy < MAX_ENERGY) {
            stack.getOrCreateTag().putInt("Energy", Math.min(currentEnergy + RECHARGE_PER_TICK, MAX_ENERGY));
        }
    }
}
```

### 4.4 创建组合物品

```java
public class ComponentItem extends Item implements IComponentItem<ComponentItem> {
    private final List<ItemAttachment<ComponentItem>> attachments = new ArrayList<>();
    
    public ComponentItem(Properties properties) {
        super(properties);
    }
    
    @Override
    public void attachAttachment(ItemAttachment<ComponentItem> attachment) {
        attachments.add(attachment);
    }
    
    @Override
    public List<ItemAttachment<ComponentItem>> getAttachments() {
        return attachments;
    }
    
    // 自动分发事件到所有附件
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        for (ItemAttachment<ComponentItem> attachment : attachments) {
            InteractionResult result = attachment.use(this, level, player, hand);
            if (result != InteractionResult.PASS) {
                return result;  // 短路返回
            }
        }
        return super.use(level, player, hand);
    }
    
    // 其他方法类似...
}
```

---

## 五、完整注册流程

### 5.1 步骤概览

```
1. 创建附件类（继承 ItemAttachment）
        ↓
2. 创建 ComponentItem 实例
        ↓
3. 挂载附件到物品
        ↓
4. 使用 DeferredRegister 注册
```

### 5.2 完整代码示例

```java
// 1. 定义附件
public class MyToolAttachment extends ItemAttachment<ComponentItem> {
    @Override
    public InteractionResult use(ComponentItem item, Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide()) {
            // 发射粒子效果
            level.addParticle(ParticleTypes.FLAME, 
                player.getX(), player.getY() + 1, player.getZ(), 
                0, 0.5, 0);
            player.sendSystemMessage(Component.literal("工具激活！"));
        }
        return InteractionResult.SUCCESS;
    }
    
    @Override
    public void collectTooltipNodes(ComponentItem item, ItemStack stack, TooltipNodeCollector collector) {
        collector.add(Component.literal("右键激活特殊能力"));
        collector.add(Component.literal("§7能量: " + stack.getOrCreateTag().getInt("Energy")));
    }
}

// 2. 注册物品
public class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "mymod");
    
    // 普通物品
    public static final DeferredItem<Item> SIMPLE_ITEM = ITEMS.register("simple_item",
        () -> new Item(new Item.Properties().stacksTo(64)));
    
    // 工具物品
    public static final DeferredItem<Item> MY_TOOL = ITEMS.register("my_tool",
        () -> new Item(new Item.Properties()
            .stacksTo(1)
            .durability(1000)
            .rarity(Rarity.RARE)
            .enchantable(15)));
    
    // 组件化物品
    public static final DeferredItem<ComponentItem> COMPONENT_TOOL = ITEMS.register("component_tool",
        () -> {
            ComponentItem item = new ComponentItem(new Item.Properties()
                .stacksTo(1)
                .rarity(Rarity.EPIC));
            
            // 挂载多个附件
            item.attachAttachment(new MessageOnUseAttachment("欢迎使用组件化工具！"));
            item.attachAttachment(new EnergyBarAttachment());
            item.attachAttachment(new EnergyRechargeAttachment());
            item.attachAttachment(new MyToolAttachment());
            
            return item;
        });
}
```

### 5.3 在 Mod 主类中注册

```java
@Mod("mymod")
public class MyMod {
    public MyMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        
        // 注册物品
        ModItems.ITEMS.register(bus);
        
        // 其他注册...
    }
}
```

---

## 六、ComponentItem 性能优势

### 6.1 位掩码优化

ComponentItem 内部使用位掩码自动跳过未覆盖的空方法：

```java
// 伪代码演示位掩码机制
public class ComponentItem {
    private int coveredMethods = 0;
    
    public void attachAttachment(ItemAttachment<?> attachment) {
        // 检测附件覆盖了哪些方法
        if (attachment.overridesUse()) coveredMethods |= 0x01;
        if (attachment.overridesUseOn()) coveredMethods |= 0x02;
        if (attachment.overridesInventoryTick()) coveredMethods |= 0x04;
        // ...
    }
    
    public void inventoryTick(...) {
        // 只有当有附件覆盖此方法时才遍历
        if ((coveredMethods & 0x04) == 0) return;
        
        for (var attachment : attachments) {
            attachment.inventoryTick(...);
        }
    }
}
```

### 6.2 反射检测优化

反射检测仅在注册时执行一次，运行时零开销：

```java
// 附件基类中的自动检测
public abstract class ItemAttachment<T> {
    private boolean overridesUse;
    
    public ItemAttachment() {
        // 注册时检测一次
        try {
            overridesUse = !getClass().getMethod("use", ...).getDeclaringClass().equals(ItemAttachment.class);
        } catch (NoSuchMethodException e) {
            overridesUse = false;
        }
    }
}
```

---

## 七、最佳实践建议

### 7.1 附件设计原则

1. **单一职责**：每个附件只负责一个功能
2. **可复用性**：设计通用附件，可在多个物品间共享
3. **无状态优先**：尽量使用无状态附件，避免线程安全问题

### 7.2 附件命名规范

```java
// 好的命名
public class EnergyBarAttachment  // 明确表示功能
public class FireEffectAttachment

// 避免的命名
public class MyAttachment          // 不明确
public class Attachment1           // 无意义编号
```

### 7.3 调试技巧

```java
// 在附件中添加日志
@Override
public InteractionResult use(ComponentItem item, Level level, Player player, InteractionHand hand) {
    // 调试：打印调用日志
    if (level.isClientSide) {
        Minecraft.getInstance().getChatComponent().addMessage(
            Component.literal("[DEBUG] MessageOnUseAttachment.use() called"));
    }
    // ...
}
```

---

## 八、总结

通过本指南，你已经学习了：

1. **Item.Properties**：配置物品基础属性的核心工具
2. **Item 关键方法**：交互、显示、更新等核心逻辑
3. **ComponentItem**：组件化设计模式，解决继承泛滥问题
4. **Attachment**：可插拔的行为单元，实现高复用性

现在你可以：
- 创建简单物品和复杂工具
- 使用组件化方式构建可扩展的物品系统
- 通过附件组合实现代码复用

**开始你的模组开发之旅吧！** 🚀
        