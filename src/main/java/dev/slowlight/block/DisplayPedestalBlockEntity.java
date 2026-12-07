package dev.slowlight.block;

import dev.slowlight.SlowlightWays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jetbrains.annotations.Nullable;

/** The one thing on show. */
public class DisplayPedestalBlockEntity extends BlockEntity {
    private ItemStack item = ItemStack.EMPTY;

    public DisplayPedestalBlockEntity(BlockPos pos, BlockState state) {
        super(SlowlightWays.DISPLAY_PEDESTAL_BE.get(), pos, state);
    }

    /** Puts the item back if a hopper or pipe only simulated or gave up. */
    private final SnapshotJournal<ItemStack> journal = new SnapshotJournal<>() {
        @Override
        protected ItemStack createSnapshot() {
            return item.copy();
        }

        @Override
        protected void revertToSnapshot(ItemStack snapshot) {
            item = snapshot;
        }

        @Override
        protected void onRootCommit(ItemStack originalState) {
            setItem(item);
        }
    };

    /** One slot: a hopper or pipe sets an item on the pedestal from above or the side and takes it from below. */
    public ResourceHandler<ItemResource> itemHandler(@Nullable Direction side) {
        boolean in = side != Direction.DOWN;
        boolean out = side == null || side == Direction.DOWN;
        return new ResourceHandler<>() {
            @Override
            public int size() {
                return 1;
            }

            @Override
            public ItemResource getResource(int index) {
                return ItemResource.of(item);
            }

            @Override
            public long getAmountAsLong(int index) {
                return item.getCount();
            }

            @Override
            public long getCapacityAsLong(int index, ItemResource resource) {
                return 1;
            }

            @Override
            public boolean isValid(int index, ItemResource resource) {
                return true;
            }

            @Override
            public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
                if (!in || index != 0 || resource.isEmpty() || amount <= 0 || !item.isEmpty()) {
                    return 0;
                }
                journal.updateSnapshots(transaction);
                item = resource.toStack(1);
                return 1;
            }

            @Override
            public int extract(int index, ItemResource resource, int amount, TransactionContext transaction) {
                if (!out || index != 0 || amount <= 0 || item.isEmpty() || !resource.matches(item)) {
                    return 0;
                }
                journal.updateSnapshots(transaction);
                int n = Math.min(amount, item.getCount());
                item = item.copyWithCount(item.getCount() - n);
                return n;
            }
        };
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
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (!item.isEmpty()) {
            output.store("item", ItemStack.CODEC, item);
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        item = input.read("item", ItemStack.CODEC).orElse(ItemStack.EMPTY);
    }

    /** Broken, it lets go of what was on show. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null && !item.isEmpty()) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), item);
        }
        super.preRemoveSideEffects(pos, state);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
