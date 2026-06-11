package com.solar_grimoire.common.item.attachment;

import com.solar_grimoire.common.item.enums.SolarDiffuserLevel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import com.gto.registrylib.composite.ComponentItem;
import com.gto.registrylib.composite.ItemAttachment;
import com.gto.registrylib.tooltip.SubNode;
import com.gto.registrylib.tooltip.TooltipNodeCollector;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static com.solar_grimoire.common.block.SolarBlockTags.ORE_DIFFUSIBLE;

/**
 * 太阳矿石扩散器附件
 * ----------------------------------------------------------------------------
 * 核心行为：玩家手持该物品右键点击任意矿石方块，消耗能量，将周围一定
 * 范围内的普通岩石方块替换为被点击的矿石方块（矿物扩散效果）。
 * <p>
 * 执行流程：
 * 1. 检测当前点击的方块是否为矿石（通过 c:ores 标签判断）
 * 2. 检查并消耗能量（通过 SolarEnergyCoreAttachment.consumeEnergy()）
 * 3. 以点击位置为中心，扫描 3D 立方体范围内所有被标记为 ore_diffusible 的方块
 * 4. 从候选列表中随机选择若干块替换为被点击的矿石本身
 * <p>
 * 性能注意：扫描范围越大，需遍历的方块数越多，因此：
 * - 使用 BlockPos.MutableBlockPos 复用对象避免频繁 GC
 * - 候选列表采用 ArrayList 而非复杂结构
 * ----------------------------------------------------------------------------
 */
public class SolarOreDiffuserAttachment extends ItemAttachment<ComponentItem> {

    /** 该附件绑定的矿石扩散器等级，决定消耗、转换数量与范围 */
    private final SolarDiffuserLevel level;

    /**
     * Convention 矿石标签（c:ores），用于判断一个方块是否为矿石。
     * 该标签由模组开发惯例（Convention Tags）统一管理，无需在本模组中单独定义。
     */
    private static final TagKey<Block> ORES_TAG = TagKey.create(
            Registries.BLOCK,
            Identifier.fromNamespaceAndPath("c", "ores"));

    /** Minecraft 方块更新标志：触发所有邻居更新与渲染刷新 */
    private static final int BLOCK_UPDATE_FLAGS = Block.UPDATE_ALL;

    /**
     * 构造函数
     *
     * @param level 矿石扩散器等级枚举，提供消耗、范围、转换数量等参数
     */
    public SolarOreDiffuserAttachment(SolarDiffuserLevel level) {
        this.level = level;
    }

    /**
     * 处理玩家右键点击方块的交互逻辑。
     * <p>
     * 【短路类回调】：按附件挂载顺序调用，首个返回非 PASS 的方法将终止后续调用。
     * <p>
     * 行为变更说明：
     * - 被点击的方块必须属于 c:ores 标签才能触发扩散
     * - 扩散时，范围内被标记为 ore_diffusible 的方块将被替换为被点击矿石本身
     *
     * @param item    宿主物品（ComponentItem 实例）
     * @param context 交互上下文，包含点击位置、点击方块、玩家、手持物品等信息
     * @return InteractionResult：
     *         - SUCCESS：成功转换矿石（消耗了能量）
     *         - FAIL：能量不足 / 范围内无可转换方块
     *         - PASS：不处理该点击（由其他附件或原生逻辑接管）
     */
    @Override
    public InteractionResult useOn(ComponentItem item, UseOnContext context) {
        Level world = context.getLevel();

        // 客户端只返回 SUCCESS 以保证动作流程（真实逻辑只在服务器端执行）
        if (world.isClientSide()) return InteractionResult.SUCCESS;

        // 读取被点击的方块位置与方块状态
        BlockPos clickedPos = context.getClickedPos();
        BlockState clickedState = world.getBlockState(clickedPos);

        // 被点击的方块不是矿石（不在 c:ores 标签中）→ 不接管本次点击
        if (!isOreBlock(clickedState)) return InteractionResult.PASS;

        // 尝试消耗能量：能量不足则返回 FAIL，玩家可见提示动作被中止
        ItemStack stack = context.getItemInHand();

        // 若挂载了模式切换器且当前模式非 DIFFUSE，不接管
        if (SolarModeSwitchAttachment.hasModeSwitcher(stack) && SolarModeSwitchAttachment.getMode(stack) != SolarModeSwitchAttachment.MODE_DIFFUSE) {
            return InteractionResult.PASS;
        }

        if (!SolarEnergyCoreAttachment.consumeEnergy(stack, level.getDiffuseCost())) {
            return InteractionResult.FAIL;
        }

        // ====================================================================
        // 阶段 1：扫描指定范围，收集所有可被转换的方块位置
        // ====================================================================

        int range = level.getDiffuseRange();
        List<BlockPos> convertible = new ArrayList<>();   // 候选转换位置列表
        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();

        // 三重循环：x / y / z 三个维度，步长从 -range 到 +range（含端点）
        for (int x = -range; x <= range; x++) {
            for (int y = -range; y <= range; y++) {
                for (int z = -range; z <= range; z++) {
                    // 跳过被点击的中心方块（避免直接替换玩家瞄准的矿石）
                    if (x == 0 && y == 0 && z == 0) continue;

                    // 将 mutable 定位到当前被扫描的方块
                    mutable.set(
                            clickedPos.getX() + x,
                            clickedPos.getY() + y,
                            clickedPos.getZ() + z);

                    // 如果当前方块在 ore_diffusible 标签中，则将其位置以不可变形式加入候选列表
                    BlockState state = world.getBlockState(mutable);
                    if (state.is(ORE_DIFFUSIBLE)) {
                        convertible.add(mutable.immutable());
                    }
                }
            }
        }

        // 范围内没有任何可转换的方块 → 返回 FAIL
        if (convertible.isEmpty()) return InteractionResult.FAIL;

        // ====================================================================
        // 阶段 2：随机抽取并替换方块
        // ====================================================================

        RandomSource random = world.getRandom();

        // 计算本次实际转换数量：取 "等级配置的随机区间" 与 "候选数量" 两者中较小值
        // （避免候选不足时发生越界）
        int count = random.nextIntBetweenInclusive(level.getDiffuseMinCount(), level.getDiffuseMaxCount());
        count = Math.min(count, convertible.size());

        // 洗牌：随机打乱候选列表顺序，取前 count 个作为目标
        // 相比随机逐个取 index 的方案更简洁，并保证不重复选择同一方块
        Collections.shuffle(convertible);

        ServerLevel serverLevel = (ServerLevel) world;
        for (int i = 0; i < count; i++) {
            // 使用被点击方块的状态作为目标（即扩散"自身"），保持原方块的所有 BlockState 属性
            BlockState targetState = clickedState;
            // 在服务器世界中设置方块，UPDATE_ALL 标志通知周围方块刷新与邻居更新
            serverLevel.setBlock(
                    convertible.get(i),
                    targetState,
                    BLOCK_UPDATE_FLAGS);
        }

        return InteractionResult.SUCCESS;
    }

    /**
     * 收集物品悬浮提示的信息节点。
     * 通过 TooltipNodeCollector 添加扩散器性能参数。
     * <p>
     * 显示格式：
     * 消耗: X 能量/次
     * 范围: N x N x N 方块
     * 转换: 随机 M ~ K 个方块
     *
     * @param item      宿主物品
     * @param stack     物品栈
     * @param collector 提示节点收集器
     */
    @Override
    public void collectTooltipNodes(ComponentItem item, ItemStack stack, TooltipNodeCollector collector) {
        int range = level.getDiffuseRange();
        int cubeSize = 2 * range + 1;

        // 模块名称头
        collector.node(new SubNode.Basic(Component.translatable(
                "solar_grimoire.module.diffuser")));

        // 消耗信息行
        collector.node(new SubNode.Basic(Component.translatable(
                "solar_grimoire.tooltip.diffuser.cost", level.getDiffuseCost())));

        // 扫描范围行
        collector.node(new SubNode.Basic(Component.translatable(
                "solar_grimoire.tooltip.diffuser.range", cubeSize, cubeSize, cubeSize)));

        // 转换数量行
        collector.node(new SubNode.Basic(Component.translatable(
                "solar_grimoire.tooltip.diffuser.convert", level.getDiffuseMinCount(), level.getDiffuseMaxCount())));
    }

    /**
     * 判断一个方块状态是否为矿石。
     * 通过 Convention Tags 定义的 c:ores 标签来识别，兼容原版和所有模组的矿石。
     *
     * @param state 被检查的方块状态
     * @return true 如果该方块属于 c:ores 标签
     */
    private static boolean isOreBlock(BlockState state) {
        return state.is(ORES_TAG);
    }
}
