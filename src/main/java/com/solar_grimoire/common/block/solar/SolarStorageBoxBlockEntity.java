package com.solar_grimoire.common.block.solar;

import com.solar_grimoire.common.block.SolarBlockRegistration;
import com.solar_grimoire.common.block.base.AbstractSolarBlockEntity;
import com.solar_grimoire.common.block.base.ISolarLevel;
import com.solar_grimoire.common.block.enums.SolarStorageBoxLevel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import lombok.Getter;
import org.jspecify.annotations.NonNull;

import java.util.List;

/**
 * 太阳能量存储箱方块实体。
 * <p>
 * 继承自 {@link AbstractSolarBlockEntity}，在能量恢复机制的基础上增加了
 * 物品存储功能。存储槽位数量由等级决定，等级越高槽位越多。
 * <p>
 * 使用 NeoForge 新 Transfer API（{@link ItemStacksResourceHandler}），
 * 通过 {@link RegisterCapabilitiesEvent} 注册能力，替代旧的
 * {@code getCapability()} 覆盖方式和 {@code IItemHandler} 接口。
 * <p>
 * <b>与聚能器/电池的区别：</b>
 * <ul>
 * <li>无融冰逻辑（覆盖为空实现）</li>
 * <li>具备物品存储能力（通过 {@link ResourceHandler} 暴露）</li>
 * <li>槽位数量随等级递增（I: 9, II: 18, III: 27）</li>
 * </ul>
 */
public class SolarStorageBoxBlockEntity extends AbstractSolarBlockEntity {

    /** 融冰最大半径（存储箱不融冰） */
    private static final int MAX_MELT_RADIUS = 0;
    /** NBT 数据键名 */
    private static final String NBT_DATA_KEY = "SolarStorageBoxData";

    /** 物品槽位处理器（新 Transfer API） */
    @Getter
    private ItemStacksResourceHandler itemHandler;

    public SolarStorageBoxBlockEntity(BlockPos pos, BlockState state,
                                      SolarStorageBoxLevel level) {
        super(SolarBlockRegistration.BLOCK_ENTITY_SOLAR_STORAGE_BOX.get(), pos, state, level);
        this.itemHandler = createItemHandler(level.getSlotCount());
    }

    public SolarStorageBoxBlockEntity(BlockPos pos, BlockState state) {
        super(SolarBlockRegistration.BLOCK_ENTITY_SOLAR_STORAGE_BOX.get(), pos, state);
        this.itemHandler = null;
    }

    @Override
    protected ISolarLevel extractLevelFromBlock(BlockState state) {
        if (state.getBlock() instanceof SolarStorageBoxBlock block) {
            return block.getStorageLevel();
        }
        return null;
    }

    @Override
    protected ISolarLevel getFallbackLevel() {
        return SolarStorageBoxLevel.I;
    }

    @Override
    protected int getMaxMeltRadius() {
        return MAX_MELT_RADIUS;
    }

    @Override
    protected String getNbtDataKey() {
        return NBT_DATA_KEY;
    }

    @Override
    protected void spawnChargeParticles() {
        if (!(level instanceof ServerLevel serverLevel)) return;
        double x = worldPosition.getX() + 0.5;
        double y = worldPosition.getY() + 1.1;
        double z = worldPosition.getZ() + 0.5;
        serverLevel.sendParticles(ParticleTypes.WAX_ON, x, y, z,
                3,
                0.3, 0.1, 0.3,
                0.02);
    }

    /**
     * 存储箱不融冰，覆盖为空实现。
     */
    @Override
    protected void meltNearbyIce() {}

    private ItemStacksResourceHandler createItemHandler(int slots) {
        return new ItemStacksResourceHandler(slots) {

            @Override
            protected void onContentsChanged(int index, @NonNull ItemStack previousContents) {
                setChanged();
                if (level != null && !level.isClientSide()) {
                    level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                }
            }
        };
    }

    /**
     * 将物品内容保存到掉落物 ItemStack 的 CONTAINER 组件中。
     */
    public void saveToItem(ItemStack stack) {
        List<ItemStack> items = getItemHandler().copyToList();
        if (items.stream().anyMatch(s -> !s.isEmpty())) {
            stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
        }
    }

    /**
     * 放置方块时，从物品的 DataComponents.CONTAINER 中恢复物品数据。
     * 通过 NeoForge Transfer API 的 insert 方法逐槽写入。
     * 参照原版 {@code BaseContainerBlockEntity.applyImplicitComponents} 的实现。
     */
    @Override
    protected void applyImplicitComponents(@NonNull DataComponentGetter components) {
        super.applyImplicitComponents(components);
        ItemContainerContents container = components.get(DataComponents.CONTAINER);
        if (container != null && itemHandler != null) {
            List<ItemStack> stacks = container.allItemsCopyStream().toList();
            try (Transaction tx = Transaction.openRoot()) {
                for (int i = 0; i < Math.min(stacks.size(), itemHandler.size()); i++) {
                    ItemStack stack = stacks.get(i);
                    if (!stack.isEmpty()) {
                        itemHandler.insert(i, ItemResource.of(stack), stack.getCount(), tx);
                    }
                }
                tx.commit();
            }
        }
    }

    /**
     * 通过组件系统收集物品数据（用于 clone/pick 方块等场景）。
     * 参照原版 {@code BaseContainerBlockEntity.collectImplicitComponents} 的实现。
     */
    @Override
    protected void collectImplicitComponents(DataComponentMap.@NonNull Builder components) {
        super.collectImplicitComponents(components);
        if (itemHandler != null) {
            List<ItemStack> items = itemHandler.copyToList();
            if (items.stream().anyMatch(s -> !s.isEmpty())) {
                components.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
            }
        }
    }

    /**
     * 使用 {@link ItemStacksResourceHandler} 内置的 {@code serialize/deserialize}
     * 进行物品数据的 NBT 持久化。底层使用 {@code ValueOutput}/ {@code ValueInput} 的
     * Codec 机制，键名为 {@code "stacks"}。
     */
    @Override
    protected void saveAdditional(@NonNull ValueOutput output) {
        super.saveAdditional(output);
        var handler = getItemHandler();
        if (handler != null) {
            handler.serialize(output);
        }
    }

    @Override
    protected void loadAdditional(@NonNull ValueInput input) {
        super.loadAdditional(input);
        int slotCount = SolarStorageBoxLevel.I.getSlotCount();
        if (getBlockState().getBlock() instanceof SolarStorageBoxBlock block) {
            slotCount = block.getStorageLevel().getSlotCount();
        }
        if (getItemHandler() == null || getItemHandler().size() != slotCount) {
            this.itemHandler = createItemHandler(slotCount);
        }
        getItemHandler().deserialize(input);
    }
}
