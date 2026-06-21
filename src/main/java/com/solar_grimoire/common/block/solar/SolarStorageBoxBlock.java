package com.solar_grimoire.common.block.solar;

import com.solar_grimoire.common.block.SolarBlockRegistration;
import com.solar_grimoire.common.block.base.BaseDirectionBlock;
import com.solar_grimoire.common.block.base.IAutoChargeable;
import com.solar_grimoire.common.block.enums.SolarStorageBoxLevel;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType;
import com.lowdragmc.lowdraglib2.gui.slot.ItemResourceHandlerSlot;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.lowdragmc.lowdraglib2.gui.ui.UI;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.data.ScrollDisplay;
import com.lowdragmc.lowdraglib2.gui.ui.data.ScrollerMode;
import com.lowdragmc.lowdraglib2.gui.ui.elements.ItemSlot;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Label;
import com.lowdragmc.lowdraglib2.gui.ui.elements.ScrollerView;
import com.lowdragmc.lowdraglib2.gui.ui.elements.inventory.InventorySlots;
import com.lowdragmc.lowdraglib2.gui.ui.style.StylesheetManager;
import com.mojang.serialization.MapCodec;
import dev.vfyjxf.taffy.style.FlexDirection;
import org.jspecify.annotations.NonNull;

/**
 * 太阳能量存储箱方块。
 * <p>
 * 一个既能自动恢复能量、又能存储物品的功能性方块，共有 3 个等级。
 * 等级越高，能量上限越高、充能越快、物品槽位越多。
 * <p>
 * 3 个等级作为<strong>独立方块</strong>注册到注册表中（见
 * {@link SolarBlockRegistration}），每格方块在世界中各自独立存在，
 * 等级由构造时传入的 {@code level} 决定。
 * <p>
 * <b>核心特性：</b>
 * <ul>
 * <li>自动充能：满足露天 + 白天 + 非雨雪天气条件时每 tick 恢复能量</li>
 * <li>物品存储：内置可配置数量的物品槽位（I: 9, II: 18, III: 27）</li>
 * <li>能力暴露：通过 {@code ResourceHandler} 能力与管道/漏斗等外部系统交互</li>
 * <li>方块破坏时保留物品：内部物品随方块掉落保留</li>
 * </ul>
 */
public class SolarStorageBoxBlock extends BaseDirectionBlock implements BlockUIMenuType.BlockUI {

    /** 物品槽位列数（等级 I/II/III 统一按此列数分行） */
    private static final int SLOT_COLS = 16;

    /** 背包栏列数（仿原版 9 列） */
    private static final int INVENTORY_COLS = 9;

    private final SolarStorageBoxLevel level;

    public SolarStorageBoxBlock(SolarStorageBoxLevel level, Properties properties) {
        super(properties);
        this.level = level;
    }

    private static final MapCodec<SolarStorageBoxBlock> CODEC = simpleCodec(
            props -> new SolarStorageBoxBlock(SolarStorageBoxLevel.I, props));

    @Override
    protected @NonNull MapCodec<? extends BaseDirectionBlock> codec() {
        return CODEC;
    }

    public SolarStorageBoxLevel getStorageLevel() {
        return level;
    }

    @Override
    public BlockEntity newBlockEntity(@NonNull BlockPos pos, @NonNull BlockState state) {
        return new SolarStorageBoxBlockEntity(pos, state, level);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
                                                                  Level level, @NonNull BlockState state,
                                                                  @NonNull BlockEntityType<T> type) {
        if (level.isClientSide()) return null;
        return (_, _, _, entity) -> {
            if (entity instanceof IAutoChargeable chargeable) {
                chargeable.tickCharge();
            }
        };
    }

    /**
     * 方块被玩家破坏时，将内部物品写入掉落物。
     */
    @Override
    public @NonNull BlockState playerWillDestroy(Level level, @NonNull BlockPos pos,
                                                 @NonNull BlockState state, @NonNull Player player) {
        if (!level.isClientSide() && !player.getAbilities().instabuild) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof SolarStorageBoxBlockEntity storageBox) {
                ItemStack drop = new ItemStack(this);
                storageBox.saveToItem(drop);
                popResource(level, pos, drop);
                return Blocks.AIR.defaultBlockState();
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    /**
     * 玩家右键点击方块时打开 UI。
     * <p>
     * 仅服务端执行：调用 {@link BlockUIMenuType#openUI} 将方块 UI 打开给玩家。
     * 客户端的 {@code InteractionResult#SUCCESS} 返回值确保右键动作被正确消费。
     */
    @Override
    protected @NonNull InteractionResult useWithoutItem(@NonNull BlockState state, Level level,
                                                        @NonNull BlockPos pos, @NonNull Player player,
                                                        @NonNull BlockHitResult hitResult) {
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            BlockUIMenuType.openUI(serverPlayer, pos);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public ModularUI createUI(BlockUIMenuType.BlockUIHolder holder) {
        Player player = holder.player;
        BlockState state = holder.blockState;
        BlockEntity entity = player.level().getBlockEntity(holder.pos);

        // 根容器 — 通过局部样式表统一管理所有样式
        var root = new UIElement().setId("root");
        root.layout(l -> l.flexDirection(FlexDirection.COLUMN).width(SLOT_COLS * 18 + 25));
        root.addLocalStylesheet("""
                    #root {
                        padding-all: 7;
                        gap-all: 5;
                        align-items: center;
                    }
                    .panel {
                        background: built-in(ui-mc:RECT_BORDER);
                        padding-all: 3;
                        gap-all: 1;
                    }
                    .title-text {
                        horizontal-align: center;
                        font-size: 9;
                        color: #404040;
                    }
                """);

        // 标题 + 存储物品区域（12 列，滚动显示，最多可见 6 行）
        if (entity instanceof SolarStorageBoxBlockEntity storageBox) {
            var storagePanel = new UIElement();
            storagePanel.addClass("panel");

            // ScrollerView：当槽位行数超过 6 行时自动出现滚动条
            if (level.getSlotCount() > 0) {
                int rows = (level.getSlotCount() + SLOT_COLS - 1) / SLOT_COLS;
                int visibleRows = Math.min(rows, 6);

                storagePanel.layout(l -> l.width(SLOT_COLS * 18 + 10 + (rows > visibleRows ? 10 : 0)));

                var title = new Label();
                title.setText(state.getBlock().getName());
                title.addClass("title-text");
                storagePanel.addChild(title);

                var sv = new ScrollerView();
                sv.scrollerStyle(style -> style
                        .mode(ScrollerMode.VERTICAL)
                        .verticalScrollDisplay(ScrollDisplay.AUTO)
                        .horizontalScrollDisplay(ScrollDisplay.NEVER));
                sv.layout(l -> l.height(visibleRows * 18 + 4));
                buildSlotGrid(sv, storageBox.getItemHandler());
                storagePanel.addChild(sv);
            }
            root.addChild(storagePanel);
        }

        // 玩家背包区域（9 列，居中显示于 12 列容器下方）
        var invPanel = new UIElement();
        invPanel.addClass("panel");
        invPanel.layout(l -> l.width(INVENTORY_COLS * 18 + 6));
        invPanel.addChild(new InventorySlots());
        root.addChild(invPanel);

        var ui = UI.of(root, StylesheetManager.INSTANCE.getStylesheetSafe(StylesheetManager.MC));
        return ModularUI.of(ui, holder.player);
    }

    /** 构建物品槽位的物品网格（添加到 ScrollerView 中，支持滚动） */
    private void buildSlotGrid(ScrollerView sv, ItemStacksResourceHandler handler) {
        if (level.getSlotCount() <= 0) return;
        int cols = SLOT_COLS;
        int rows = (level.getSlotCount() + cols - 1) / cols;
        for (int r = 0; r < rows; r++) {
            var rowEl = new UIElement();
            rowEl.layout(l -> l.flexDirection(FlexDirection.ROW));
            for (int c = 0; c < cols; c++) {
                int idx = r * cols + c;
                if (idx >= level.getSlotCount()) break;
                rowEl.addChild(new ItemSlot()
                        .bind(new ItemResourceHandlerSlot(handler, idx))
                        .layout(l -> l.width(18).height(18)));
            }
            sv.addScrollViewChild(rowEl);
        }
    }
}
