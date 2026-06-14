package com.solar_grimoire.common.block.base;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import org.jspecify.annotations.NonNull;

/**
 * 方块实体公共基类。
 * ----------------------------------------------------------------------------
 * 统一提供以下能力，所有继承于 {@link BaseRotatedBlock} / {@link BaseVerticalBlock}
 * 的方块实体都应从此类派生：
 * <p>
 * <ul>
 * <li>{@link #getFacing()}：统一获取方块朝向的便捷方法，自动区分
 * 水平旋转 / 垂直旋转两种基类</li>
 * <li>{@link #getUpdateTag(HolderLookup.Provider)}：用于服务端 → 客户端
 * 的初始区块加载数据同步</li>
 * <li>{@link #getUpdatePacket()}：用于运行时状态变化的网络包同步
 * （配合 {@link BlockEntity#setChanged()} 使用）</li>
 * </ul>
 * <p>
 * 设计注意：
 * <ul>
 * <li>{@code getFacing()} 每次直接读取 {@code getBlockState()}，
 * 不做缓存，以支持运行时被扳手旋转后立即更新</li>
 * <li>同步协议使用"写回自定义数据 + 生成数据包"的标准方式，
 * 子类只需实现 saveAdditional / loadAdditional 即可自动获得
 * 同步能力</li>
 * </ul>
 * ----------------------------------------------------------------------------
 */
public abstract class BaseBlockEntity extends BlockEntity {

    protected BaseBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /**
     * 获取方块当前的朝向。
     * 根据方块继承的基类（水平可旋转 / 垂直可旋转）自动选择对应的
     * 状态属性。每次调用都会从 {@link #getBlockState()} 重新读取，
     * 以保证被扳手旋转后数值一致。
     *
     * @return 方块的朝向（水平基类返回 北/南/东/西；垂直基类返回 上/下）
     */
    public Direction getFacing() {
        BlockState state = getBlockState();
        return state.getBlock() instanceof BaseRotatedBlock ? state.getValue(BaseRotatedBlock.FACING) : state.getValue(BaseVerticalBlock.FACING);
    }

    /**
     * 区块加载阶段（Chunk 发送给客户端）的同步数据。
     * 直接复用 {@link #saveCustomOnly(HolderLookup.Provider)} 的输出，
     * 使客户端获得一份与服务端一致的"自定义数据快照"。
     */
    @Override
    public @NonNull CompoundTag getUpdateTag(HolderLookup.@NonNull Provider registries) {
        return saveCustomOnly(registries);
    }

    /**
     * 运行时（方块状态变化后）向客户端发送的更新数据包。
     * 使用 MC 标准的 {@link ClientboundBlockEntityDataPacket}，
     * 由客户端的 {@code BlockEntity#loadWithComponents} 完成解析。
     * <p>
     * 触发时机：子类在修改需要客户端感知的字段后应调用 {@link #setChanged()}，
     * 服务端会通过此方法拉取数据包并广播。
     */
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
