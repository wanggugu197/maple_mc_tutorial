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
import org.jspecify.annotations.NonNull;

/**
 * 水平可旋转方块基类。
 * ----------------------------------------------------------------------------
 * 提供水平 4 向（东南西北）的方块状态定义与放置逻辑，适用于像炉子、
 * 聚能器这类"有正面朝向"的功能性方块。
 * <p>
 * 使用方式：
 * 
 * <pre>
 *     public class MyMachineBlock extends BaseRotatedBlock { ... }
 * </pre>
 * 
 * 子类需要自己实现 {@link #newBlockEntity(BlockPos, BlockState)} 并根据需要
 * 覆盖 {@link #getStateForPlacement(BlockPlaceContext)}。
 * ----------------------------------------------------------------------------
 */
public abstract class BaseRotatedBlock extends BaseEntityBlock {

    /** 水平朝向属性（北/南/东/西），由 MC 原版提供 */
    public static final EnumProperty<@NotNull Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

    protected BaseRotatedBlock(Properties properties) {
        super(properties);
        // 注册默认朝向为"北"——放置时会被覆盖为玩家面向的反方向
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    /**
     * 声明方块拥有的状态属性。此处仅注册 {@link #FACING}，
     * 子类可继续调用 super 并叠加自己的属性。
     */
    @Override
    protected void createBlockStateDefinition(@NotNull StateDefinition.Builder<Block, @NotNull BlockState> builder) {
        builder.add(FACING);
    }

    /**
     * 放置方块时根据玩家朝向决定正面朝向。
     * 规则：方块的"正面"指向玩家（即玩家的水平方向的反方向）。
     */
    @Override
    public @NotNull BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    /**
     * 抽象方法延迟到具体的子类实现（不同方块需要创建不同类型的 BlockEntity）。
     */
    @Override
    public BlockEntity newBlockEntity(@NonNull BlockPos blockPos, @NonNull BlockState blockState) {
        return null;
    }
}
