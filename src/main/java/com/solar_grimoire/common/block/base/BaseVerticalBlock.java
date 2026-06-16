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

import org.jspecify.annotations.NonNull;

/**
 * 垂直方向方块基类。
 */
public abstract class BaseVerticalBlock extends BaseEntityBlock {

    /** 垂直朝向属性（上/下），由 MC 原版提供 */
    public static final EnumProperty<@NonNull Direction> FACING = BlockStateProperties.VERTICAL_DIRECTION;

    protected BaseVerticalBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, @NonNull BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public @NonNull BlockState getStateForPlacement(@NonNull BlockPlaceContext context) {
        Direction playerVerticalDir = context.getNearestLookingVerticalDirection();
        return defaultBlockState().setValue(FACING, playerVerticalDir.getOpposite());
    }

    @Override
    public BlockEntity newBlockEntity(@NonNull BlockPos blockPos, @NonNull BlockState blockState) {
        return null;
    }
}
