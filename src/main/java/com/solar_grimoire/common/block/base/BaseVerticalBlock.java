package com.solar_grimoire.common.block.base;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;

import org.jetbrains.annotations.NotNull;

/**
 * 垂直方向方块基类。
 * ----------------------------------------------------------------------------
 * 提供上/下两向的方块状态定义。适用于像太阳能板、烟囱这类"顶部/底部
 * 有差异"的功能性方块。
 * <p>
 * 注意：默认放置时固定朝上（{@link Direction#UP}），不随玩家视角旋转，
 * 适合本身只有"朝上/朝下"概念的方块。
 * ----------------------------------------------------------------------------
 */
public abstract class BaseVerticalBlock extends BaseEntityBlock {

    /** 垂直朝向属性（上/下），由 MC 原版提供 */
    public static final EnumProperty<@NotNull Direction> FACING = BlockStateProperties.VERTICAL_DIRECTION;

    protected BaseVerticalBlock(Properties properties) {
        super(properties);
        // 默认朝上——放置时不会根据玩家朝向改变
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP));
    }

    /**
     * 声明方块拥有的状态属性。此处仅注册 {@link #FACING}，
     * 子类可继续调用 super 并叠加自己的属性。
     */
    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, @NotNull BlockState> builder) {
        builder.add(FACING);
    }

    /**
     * 放置方块时固定使用默认状态（朝上）。
     * 如需根据玩家视角决定朝上/朝下，子类可覆盖此方法。
     */
    @Override
    public @NotNull BlockState getStateForPlacement(@NotNull BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, Direction.UP);
    }

    /**
     * 抽象方法延迟到具体的子类实现。
     */
    @Override
    public BlockEntity newBlockEntity(@NotNull BlockPos blockPos, @NotNull BlockState blockState) {
        return null;
    }
}
