package dev.slowlight.block;

import dev.slowlight.SlowlightWays;
import dev.slowlight.recipe.AgeingRecipe;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.Containers;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import dev.slowlight.item.HalfPearlItem;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jetbrains.annotations.Nullable;

/**
 * Which pair this stone belongs to, and what has arrived at it and not been taken yet.
 *
 * <p>Hoppers and pipes work it like the other stations: in from the top and sides, out from the bottom. Chorus
 * Pearls fed in go to a small store that pays for sends. Anything else waits in the outbox and goes once it is a full
 * stack or nothing more has come in for five seconds, as long as the twin is placed, nothing else is on the way and a
 * stored pearl is there to pay. Arrived items come out of the bottom.
 */
public class WaystoneBlockEntity extends BlockEntity {
    public static final int PEARL_STORE = 16;
    /** Ticks with nothing new in the outbox before a part stack goes. */
    public static final int OUTBOX_WAIT = 100;
    private @Nullable UUID pair;
    private @Nullable Component name;
    private final List<ItemStack> arrived = new ArrayList<>();
    private int pearls;
    private ItemStack outbox = ItemStack.EMPTY;
    private long lastIn;
    private @Nullable ResourceHandler<ItemResource> sides, bottom, all;

    public WaystoneBlockEntity(BlockPos pos, BlockState state) {
        super(SlowlightWays.WAYSTONE_BE.get(), pos, state);
    }

    public @Nullable UUID pair() {
        return pair;
    }

    public void setPair(@Nullable UUID pair) {
        this.pair = pair;
        setChanged();
    }

    public @Nullable Component name() {
        return name;
    }

    public void setName(@Nullable Component name) {
        this.name = name;
        setChanged();
    }

    public GlobalPos here() {
        return GlobalPos.of(level.dimension(), worldPosition);
    }

    public List<ItemStack> takeArrived() {
        List<ItemStack> out = new ArrayList<>(arrived);
        arrived.clear();
        setChanged();
        return out;
    }

    public boolean hasArrived() {
        return !arrived.isEmpty();
    }

    public List<ItemStack> arrived() {
        return arrived;
    }

    public int pearls() {
        return pearls;
    }

    public ItemStack outbox() {
        return outbox;
    }

    /** Pays one send from the store. */
    public boolean usePearl() {
        if (pearls <= 0) {
            return false;
        }
        pearls--;
        setChanged();
        return true;
    }

    /** The stored pearls and the outbox, emptied, for dropping when the stone is broken. */
    public List<ItemStack> takeStored() {
        List<ItemStack> out = new ArrayList<>();
        if (pearls > 0) {
            out.add(new ItemStack(SlowlightWays.CHORUS_PEARL.get(), pearls));
        }
        if (!outbox.isEmpty()) {
            out.add(outbox);
        }
        pearls = 0;
        outbox = ItemStack.EMPTY;
        setChanged();
        return out;
    }

    public ResourceHandler<ItemResource> itemHandler(@Nullable Direction side) {
        if (side == null) {
            return all == null ? all = new Handler(true, true) : all;
        }
        if (side == Direction.DOWN) {
            return bottom == null ? bottom = new Handler(false, true) : bottom;
        }
        return sides == null ? sides = new Handler(true, false) : sides;
    }

    private void sendOutbox(ServerLevel server, BlockPos pos, BlockState state) {
        if (outbox.isEmpty() || pair == null || pearls <= 0) {
            return;
        }
        if (outbox.getCount() < outbox.getMaxStackSize() && server.getGameTime() - lastIn < OUTBOX_WAIT) {
            return;
        }
        WaystoneNetwork net = WaystoneNetwork.get(server.getServer());
        Optional<GlobalPos> partner = net.partner(pair, here());
        if (partner.isEmpty() || net.outgoing(pair, here()).isPresent()) {
            return;
        }
        pearls--;
        ItemStack sent = outbox;
        outbox = ItemStack.EMPTY;
        setChanged();
        WaystoneBlock.dispatch(server, pos, state, this, partner.get(), sent);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, WaystoneBlockEntity stone) {
        if (level.getGameTime() % 20L != 0L || stone.pair == null || !(level instanceof ServerLevel server)) {
            return;
        }
        stone.sendOutbox(server, pos, state);
        WaystoneNetwork net = WaystoneNetwork.get(server.getServer());
        List<ItemStack> got = net.collect(stone.pair, stone.here(), WaystoneNetwork.now(server.getServer()));
        if (got.isEmpty()) {
            return;
        }
        stone.arrived.addAll(got);
        stone.setChanged();
        WaystoneBlock.pulse(server, pos, state);
        server.playSound(null, pos, SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.BLOCKS, 0.8F, 0.8F);
    }

    /** "in 2 days", "today", for a tick count still to wait. */
    /** What Jade shows: the pairing, anything on the way out, what waits here, the pearl store and the outbox. */
    public List<Component> jadeLines(ServerLevel server) {
        List<Component> lines = new ArrayList<>();
        if (name != null) {
            lines.add(name);
        }
        lines.add(WaystoneBlock.status(server, this));
        if (pair != null) {
            WaystoneNetwork net = WaystoneNetwork.get(server.getServer());
            long now = WaystoneNetwork.now(server.getServer());
            net.outgoing(pair, here()).ifPresent(s -> lines.add(Component.translatable(
                    "block.slowlight.waystone.jade_sending", when(s.arriveAt() - now))));
        }
        int waiting = 0;
        for (ItemStack s : arrived) {
            waiting += s.getCount();
        }
        if (waiting > 0) {
            lines.add(Component.translatable("block.slowlight.waystone.jade_arrived", waiting));
        }
        lines.add(Component.translatable("block.slowlight.waystone.jade_pearls", pearls, PEARL_STORE));
        if (!outbox.isEmpty()) {
            lines.add(Component.translatable("block.slowlight.waystone.jade_outbox", outbox.getCount(), outbox.getHoverName()));
        }
        return lines;
    }

    static Component when(long ticks) {
        if (ticks <= AgeingRecipe.TICKS_PER_DAY) {
            return Component.translatable("block.slowlight.waystone.today");
        }
        return Component.translatable("block.slowlight.waystone.days",
                (ticks + AgeingRecipe.TICKS_PER_DAY - 1L) / AgeingRecipe.TICKS_PER_DAY);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.storeNullable("pair", UUIDUtil.CODEC, pair);
        output.storeNullable("CustomName", ComponentSerialization.CODEC, name);
        ValueOutput.TypedOutputList<ItemStack> items = output.list("arrived", ItemStack.CODEC);
        arrived.stream().filter(i -> !i.isEmpty()).forEach(items::add);
        output.putInt("pearls", pearls);
        if (!outbox.isEmpty()) {
            output.store("outbox", ItemStack.CODEC, outbox);
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        pair = input.read("pair", UUIDUtil.CODEC).orElse(null);
        name = input.read("CustomName", ComponentSerialization.CODEC).orElse(null);
        arrived.clear();
        input.listOrEmpty("arrived", ItemStack.CODEC).stream().forEach(arrived::add);
        pearls = input.getIntOr("pearls", 0);
        outbox = input.read("outbox", ItemStack.CODEC).orElse(ItemStack.EMPTY);
    }

    /** Broken: what had arrived spills, and the stone gives its half back, still knowing where the other stone stands. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level instanceof ServerLevel server) {
            for (ItemStack item : takeStored()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), item);
            }
            for (ItemStack item : takeArrived()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), item);
            }
            if (pair != null) {
                WaystoneNetwork net = WaystoneNetwork.get(server.getServer());
                GlobalPos here = here();
                net.leave(pair, here);
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(),
                        HalfPearlItem.of(pair, net.partner(pair, here)));
            }
        }
        super.preRemoveSideEffects(pos, state);
    }

    private record State(int pearls, ItemStack outbox, List<ItemStack> arrived, long lastIn) {
    }

    /** Rolls the store, outbox and arrived items back when a hopper or pipe only simulates or aborts. */
    private final SnapshotJournal<State> journal = new SnapshotJournal<>() {
        @Override
        protected State createSnapshot() {
            List<ItemStack> copy = new ArrayList<>(arrived.size());
            for (ItemStack s : arrived) {
                copy.add(s.copy());
            }
            return new State(pearls, outbox.copy(), copy, lastIn);
        }

        @Override
        protected void revertToSnapshot(State snapshot) {
            pearls = snapshot.pearls();
            outbox = snapshot.outbox();
            arrived.clear();
            arrived.addAll(snapshot.arrived());
            lastIn = snapshot.lastIn();
        }

        @Override
        protected void onRootCommit(State originalState) {
            arrived.removeIf(ItemStack::isEmpty);
            setChanged();
        }
    };

    /** Slot 0 the pearl store, slot 1 the outbox, then one slot per arrived stack. */
    private final class Handler implements ResourceHandler<ItemResource> {
        private final boolean in, out;

        Handler(boolean in, boolean out) {
            this.in = in;
            this.out = out;
        }

        private ItemStack stack(int index) {
            if (index == 0) {
                return pearls > 0 ? new ItemStack(SlowlightWays.CHORUS_PEARL.get(), pearls) : ItemStack.EMPTY;
            }
            if (index == 1) {
                return outbox;
            }
            return index - 2 < arrived.size() ? arrived.get(index - 2) : ItemStack.EMPTY;
        }

        @Override
        public int size() {
            return 2 + arrived.size();
        }

        @Override
        public ItemResource getResource(int index) {
            return ItemResource.of(stack(index));
        }

        @Override
        public long getAmountAsLong(int index) {
            return stack(index).getCount();
        }

        @Override
        public long getCapacityAsLong(int index, ItemResource resource) {
            if (index == 0) {
                return PEARL_STORE;
            }
            return resource.isEmpty() ? 64 : resource.getMaxStackSize();
        }

        @Override
        public boolean isValid(int index, ItemResource resource) {
            if (index == 0) {
                return resource.is(SlowlightWays.CHORUS_PEARL.get());
            }
            return index == 1 && pair != null;
        }

        @Override
        public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
            if (!in || resource.isEmpty() || amount <= 0 || index < 0 || index >= size() || !isValid(index, resource)) {
                return 0;
            }
            int room;
            if (index == 0) {
                room = PEARL_STORE - pearls;
            } else if (outbox.isEmpty()) {
                room = resource.getMaxStackSize();
            } else {
                room = resource.matches(outbox) ? outbox.getMaxStackSize() - outbox.getCount() : 0;
            }
            int n = Math.min(room, amount);
            if (n <= 0) {
                return 0;
            }
            journal.updateSnapshots(transaction);
            if (index == 0) {
                pearls += n;
            } else {
                outbox = outbox.isEmpty() ? resource.toStack(n) : outbox.copyWithCount(outbox.getCount() + n);
                lastIn = level == null ? 0L : level.getGameTime();
            }
            return n;
        }

        @Override
        public int extract(int index, ItemResource resource, int amount, TransactionContext transaction) {
            if (!out || index < 2 || index - 2 >= arrived.size() || amount <= 0 || resource.isEmpty()) {
                return 0;
            }
            ItemStack have = arrived.get(index - 2);
            if (have.isEmpty() || !resource.matches(have)) {
                return 0;
            }
            int n = Math.min(amount, have.getCount());
            journal.updateSnapshots(transaction);
            // Emptied stacks stay in place until the commit so slot numbers hold for the whole transaction.
            have.shrink(n);
            return n;
        }
    }
}
