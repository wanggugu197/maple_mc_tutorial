# ComponentItem 物品组件化系统说明书
**适用版本**: Minecraft 1.26.2 + NeoForge

## 一、系统概述
基于组合模式的物品行为扩展框架，将物品的交互、显示、更新等行为拆分为独立可插拔的**附件(Attachment)**，通过统一宿主管理和分发事件，彻底解决传统物品开发中"继承泛滥"、代码复用性差的问题。

## 二、核心优势
- **高复用性**: 通用行为（如充电、耐久、右键GUI）封装为附件，可在任意物品间共享
- **开闭原则**: 新增行为无需修改现有物品类，仅需添加新附件
- **极致性能**: 位掩码机制自动跳过未覆盖的空方法，反射检测仅在注册时执行一次
- **低耦合**: 附件独立开发、测试和维护，修改单一行为不影响其他功能
- **类型安全**: 泛型设计确保宿主与附件类型匹配，避免运行时类型转换错误

## 三、核心组件
1. **IComponentItem接口**  
   定义可挂载附件的物品契约，提供类型安全的自引用和附件管理基础方法。

2. **ItemAttachment基类**  
   所有行为附件的父类，提供三类共7个标准回调接口，内置自动覆盖检测和缓存机制，无需手动配置。

   ### 回调接口详细说明
   #### 短路类（交互类）
   执行策略：按附件挂载顺序调用，首个返回非`PASS`结果的方法立即终止后续调用，结果作为最终返回值

   | 方法 | 作用 | 调用时机 | 输入信息 |
   |------|------|----------|----------|
   | `useOn(T item, UseOnContext context)` | 处理玩家右键点击方块的交互 | 玩家手持物品右键点击方块时 | `item`: 宿主物品实例<br>`context`: 交互上下文，包含点击位置、目标方块、玩家、手持物品、交互手等完整信息 |
   | `use(T item, Level level, Player player, InteractionHand hand)` | 处理玩家右键点击空气的交互 | 玩家手持物品右键点击空气时 | `item`: 宿主物品实例<br>`level`: 当前世界实例<br>`player`: 执行交互的玩家<br>`hand`: 使用的手（主手/副手） |

   #### 首命中类（显示类）
   执行策略：按附件挂载顺序调用，首个返回非`null`结果的方法立即终止后续调用，结果作为最终返回值

   | 方法 | 作用 | 调用时机 | 输入信息 |
   |------|------|----------|----------|
   | `isBarVisible(T item, ItemStack stack)` | 控制物品栏下方进度条是否显示 | 物品在物品栏中渲染时 | `item`: 宿主物品实例<br>`stack`: 具体的物品栈实例 |
   | `getBarWidth(T item, ItemStack stack)` | 返回进度条的宽度（0-13像素） | 物品在物品栏中渲染且进度条可见时 | `item`: 宿主物品实例<br>`stack`: 具体的物品栈实例 |
   | `getBarColor(T item, ItemStack stack)` | 返回进度条的颜色（RGB整数） | 物品在物品栏中渲染且进度条可见时 | `item`: 宿主物品实例<br>`stack`: 具体的物品栈实例 |

   #### 累加类（更新/提示类）
   执行策略：所有实现该方法的附件都会被调用，无短路机制

   | 方法 | 作用 | 调用时机 | 输入信息 |
   |------|------|----------|----------|
   | `collectTooltipNodes(T item, ItemStack stack, TooltipNodeCollector collector)` | 为物品提示框添加自定义内容 | 鼠标悬停在物品上显示提示时 | `item`: 宿主物品实例<br>`stack`: 具体的物品栈实例<br>`collector`: 提示节点收集器，用于添加自定义提示行 |
   | `inventoryTick(T item, ItemStack stack, ServerLevel level, Entity entity, EquipmentSlot slot)` | 物品在物品栏中每游戏刻执行的逻辑 | 服务器端每游戏刻（20次/秒） | `item`: 宿主物品实例<br>`stack`: 具体的物品栈实例<br>`level`: 服务器端世界实例<br>`entity`: 持有该物品的实体<br>`slot`: 物品所在的装备槽位 |

3. **ComponentItem类**  
   继承自原生Item，实现IComponentItem接口，负责：
    - 附件的挂载和管理
    - 按上述策略自动分发所有物品事件
    - 维护合并位掩码，优化事件分发性能

## 四、使用步骤
1. **定义行为附件**：继承ItemAttachment，重写所需回调方法
2. **创建组合物品**：实例化ComponentItem，挂载所需附件
3. **注册物品**：使用NeoForge DeferredRegister完成注册

## 五、使用示例
### 1. 定义右键发送消息附件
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
        return InteractionResult.SUCCESS;
    }
}
```

### 2. 定义能量条显示附件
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
        return 0x00FF00; // 绿色
    }
}
```

### 3. 创建并注册组合物品
```java
public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "modid");

public static final DeferredItem<ComponentItem> MY_ITEM = ITEMS.register("my_item",
        () -> {
            ComponentItem item = new ComponentItem(new Item.Properties().stacksTo(1));
            item.attachAttachment(new MessageOnUseAttachment("使用成功！"));
            item.attachAttachment(new EnergyBarAttachment());
            return item;
        }
);
```