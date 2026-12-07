package dev.slowlight.block;

import dev.slowlight.SlowlightWays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** The one thing on show. */
public class DisplayPedestalBlockEntity extends BlockEntity {
    private ItemStack item = ItemStack.EMPTY;
    private LazyOptional<IItemHandler> top = LazyOptional.of(() -> handler(true, false));
    private LazyOptional<IItemHandler> under = LazyOptional.of(() -> handler(false, true));
    private LazyOptional<IItemHandler> all = LazyOptional.of(() -> handler(true, true));

    public DisplayPedestalBlockEntity(BlockPos pos, BlockState state) {
        super(SlowlightWays.DISPLAY_PEDESTAL_BE.get(), pos, state);
    }

    /** One slot: a hopper or pipe sets an item on the pedestal from above or the side and takes it from below. */
    private IItemHandler handler(boolean in, boolean out) {
        return new IItemHandler() {
            @Override
            public int getSlots() {
                return 1;
            }

            @Override
            public @NotNull ItemStack getStackInSlot(int slot) {
                return item;
            }

            @Override
            public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
                if (!in || stack.isEmpty() || !item.isEmpty()) {
                    return stack;
                }
                if (!simulate) {
                    setItem(stack.copyWithCount(1));
                }
                return stack.copyWithCount(stack.getCount() - 1);
            }

            @Override
            public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
                if (!out || amount <= 0 || item.isEmpty()) {
                    return ItemStack.EMPTY;
                }
                ItemStack got = item.copy();
                if (!simulate) {
                    setItem(ItemStack.EMPTY);
                }
                return got;
            }

            @Override
            public int getSlotLimit(int slot) {
                return 1;
            }

            @Override
            public boolean isItemValid(int slot, @NotNull ItemStack stack) {
                return true;
            }
        };
    }

    @Override
    public <T> @NotNull LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.ITEM_HANDLER && !remove) {
            if (side == null) {
                return all.cast();
            }
            return side == Direction.DOWN ? under.cast() : top.cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        top.invalidate();
        under.invalidate();
        all.invalidate();
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        top = LazyOptional.of(() -> handler(true, false));
        under = LazyOptional.of(() -> handler(false, true));
        all = LazyOptional.of(() -> handler(true, true));
    }

    public ItemStack item() {
        return item;
    }

    public void setItem(ItemStack item) {
        this.item = item;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (!item.isEmpty()) {
            tag.put("item", item.save(new CompoundTag()));
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        item = ItemStack.of(tag.getCompound("item"));
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
