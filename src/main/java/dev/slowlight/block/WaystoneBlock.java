package dev.slowlight.block;

import dev.slowlight.SlowlightWays;
import dev.slowlight.item.HalfPearlItem;
import dev.slowlight.recipe.AgeingRecipe;
import dev.slowlight.recipe.TransitRecipe;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * An end stone obelisk with a pearl set in its top. Give it a Twin Pearl and it keeps one half; set the other half in
 * a second stone and the two are a pair. Then anything held up to one is sent to the other, a stack at a time, for a
 * Chorus Pearl: it arrives a day later in the same dimension, three days later in another. An empty hand takes what
 * has arrived, or asks how things stand.
 */
public class WaystoneBlock extends BaseEntityBlock {
    public static final BooleanProperty LINKED = BooleanProperty.create("linked");
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    public static final int SAME_DIMENSION_DAYS = 1;
    public static final int ACROSS_DAYS = 3;
    private static final int PULSE_TICKS = 40;

    /** The obelisk's footprint; the same numbers as tools/make_waystone.py. */
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 14, 15);

    public WaystoneBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LINKED, false).setValue(ACTIVE, false));
    }


    @Override
    public void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LINKED, ACTIVE);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WaystoneBlockEntity(pos, state);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, SlowlightWays.WAYSTONE_BE.get(), WaystoneBlockEntity::serverTick);
    }

    /** Lights the stone's teal pulse for a couple of seconds. */
    static void pulse(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state.setValue(ACTIVE, true), 3);
        level.scheduleTick(pos, state.getBlock(), PULSE_TICKS);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D,
                20, 0.2D, 0.3D, 0.2D, 0.04D);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(ACTIVE)) {
            level.setBlock(pos, state.setValue(ACTIVE, false), 3);
        }
    }


    /** 1.20.1's single click handler, split as 1.21 splits it (see {@link ItemInteractionResult}). */
    /**
     * Sneak-using a named name tag on a stone names it. Sneaking with an item in hand skips the block's own use, so
     * this runs from the click event. The name shows in Jade and when the stone is checked by hand.
     */
    public static void nameTag(net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        Level level = event.getLevel();
        if (!player.isSecondaryUseActive() || !stack.is(Items.NAME_TAG) || !stack.hasCustomHoverName()
                || !(level.getBlockEntity(event.getPos()) instanceof WaystoneBlockEntity stone)) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        if (level instanceof ServerLevel server) {
            stone.setName(stack.getHoverName().copy());
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            player.displayClientMessage(Component.translatable("block.slowlight.waystone.named", stone.name()), true);
            server.playSound(null, event.getPos(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.0F, 1.2F);
        }
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemInteractionResult withItem = useItemOn(player.getItemInHand(hand), state, level, pos, player, hand, hit);
        if (withItem != ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION) {
            return withItem.result();
        }
        return hand == InteractionHand.MAIN_HAND ? useWithoutItem(state, level, pos, player, hit) : InteractionResult.PASS;
    }

    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof WaystoneBlockEntity stone)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide || !(level instanceof ServerLevel server)) {
            return ItemInteractionResult.SUCCESS;
        }
        WaystoneNetwork net = WaystoneNetwork.get(server.getServer());
        GlobalPos here = stone.here();
        boolean pearl = stack.is(SlowlightWays.TWIN_PEARL.get()) || stack.is(SlowlightWays.HALF_PEARL.get());
        if (stone.pair() == null) {
            if (!pearl) {
                say(player, "block.slowlight.waystone.unlinked");
                return ItemInteractionResult.CONSUME;
            }
            UUID pair;
            if (stack.is(SlowlightWays.TWIN_PEARL.get())) {
                pair = UUID.randomUUID();
            } else {
                HalfPearlItem.Link link = HalfPearlItem.link(stack);
                if (link == null) {
                    say(player, "item.slowlight.half_pearl.lost");
                    return ItemInteractionResult.CONSUME;
                }
                pair = link.pair();
            }
            if (!net.join(pair, here)) {
                say(player, "block.slowlight.waystone.pair_full");
                return ItemInteractionResult.CONSUME;
            }
            stone.setPair(pair);
            boolean twin = stack.is(SlowlightWays.TWIN_PEARL.get());
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            if (twin) {
                ItemStack half = HalfPearlItem.of(pair, Optional.of(here));
                if (!player.getInventory().add(half)) {
                    player.drop(half, false);
                }
                say(player, "block.slowlight.waystone.kept_half");
            } else {
                say(player, "block.slowlight.waystone.paired");
            }
            server.setBlock(pos, state.setValue(LINKED, true), 3);
            pulse(server, pos, server.getBlockState(pos));
            server.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.2F, 0.8F);
            return ItemInteractionResult.CONSUME;
        }
        if (pearl) {
            say(player, "block.slowlight.waystone.already_linked");
            return ItemInteractionResult.CONSUME;
        }
        Optional<GlobalPos> partner = net.partner(stone.pair(), here);
        if (partner.isEmpty()) {
            say(player, "block.slowlight.waystone.waiting_twin");
            return ItemInteractionResult.CONSUME;
        }
        long now = WaystoneNetwork.now(server.getServer());
        Optional<WaystoneNetwork.Shipment> out = net.outgoing(stone.pair(), here);
        if (out.isPresent()) {
            player.displayClientMessage(Component.translatable("block.slowlight.waystone.busy",
                    WaystoneBlockEntity.when(out.get().arriveAt() - now)), true);
            return ItemInteractionResult.CONSUME;
        }
        if (!player.getAbilities().instabuild && !payPearl(player, stack) && !stone.usePearl()) {
            say(player, "block.slowlight.waystone.needs_pearl");
            return ItemInteractionResult.CONSUME;
        }
        ItemStack sent = stack.copyAndClear();
        if (sent.isEmpty()) {
            return ItemInteractionResult.CONSUME;
        }
        long ticks = dispatch(server, pos, state, stone, partner.get(), sent);
        player.displayClientMessage(Component.translatable("block.slowlight.waystone.sent",
                WaystoneBlockEntity.when(ticks)), true);
        return ItemInteractionResult.CONSUME;
    }

    /**
     * Sends a stack to the twin stone. A transit recipe may turn it into something else on the way and set the days;
     * otherwise it takes a day, or three across dimensions. Returns how many ticks it takes. The caller has already
     * checked the twin is there and nothing else is on the way, and paid the pearl.
     */
    static long dispatch(ServerLevel server, BlockPos pos, BlockState state, WaystoneBlockEntity stone, GlobalPos to,
                         ItemStack sent) {
        GlobalPos here = stone.here();
        long now = WaystoneNetwork.now(server.getServer());
        Optional<TransitRecipe> route = TransitRecipe.find(server.getRecipeManager(), sent, server, here.dimension(),
                to.dimension());
        List<ItemStack> items = new ArrayList<>();
        int days = here.dimension().equals(to.dimension()) ? SAME_DIMENSION_DAYS : ACROSS_DAYS;
        if (route.isPresent()) {
            ItemStack result = route.get().result();
            int total = result.getCount() * sent.getCount();
            while (total > 0) {
                int n = Math.min(total, result.getMaxStackSize());
                items.add(result.copyWithCount(n));
                total -= n;
            }
            if (route.get().days() > 0) {
                days = route.get().days();
            }
        } else {
            items.add(sent);
        }
        long ticks = (long) days * AgeingRecipe.TICKS_PER_DAY;
        WaystoneNetwork.get(server.getServer()).send(new WaystoneNetwork.Shipment(stone.pair(), here, items, now + ticks));
        pulse(server, pos, state);
        server.playSound(null, pos, SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.BLOCKS, 1.0F, 1.1F);
        return ticks;
    }

    /** Burns one Chorus Pearl from the inventory, taking it from the stack being sent only if there is no other. */
    private static boolean payPearl(Player player, ItemStack sending) {
        Item pearl = SlowlightWays.CHORUS_PEARL.get();
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s != sending && s.is(pearl)) {
                s.shrink(1);
                return true;
            }
        }
        if (sending.is(pearl) && sending.getCount() >= 2) {
            sending.shrink(1);
            return true;
        }
        return false;
    }

    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof WaystoneBlockEntity stone)) {
            return InteractionResult.PASS;
        }
        if (!(level instanceof ServerLevel server)) {
            return InteractionResult.SUCCESS;
        }
        if (stone.hasArrived()) {
            for (ItemStack item : stone.takeArrived()) {
                if (!player.getInventory().add(item)) {
                    player.drop(item, false);
                }
            }
            server.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.4F, 1.0F);
            return InteractionResult.CONSUME;
        }
        Component msg = status(server, stone);
        if (stone.name() != null) {
            msg = Component.translatable("block.slowlight.waystone.named_status", stone.name(), msg);
        }
        player.displayClientMessage(msg, true);
        return InteractionResult.CONSUME;
    }

    static Component status(ServerLevel server, WaystoneBlockEntity stone) {
        if (stone.pair() == null) {
            return Component.translatable("block.slowlight.waystone.unlinked");
        }
        WaystoneNetwork net = WaystoneNetwork.get(server.getServer());
        GlobalPos here = stone.here();
        Optional<GlobalPos> partner = net.partner(stone.pair(), here);
        if (partner.isEmpty()) {
            return Component.translatable("block.slowlight.waystone.waiting_twin");
        }
        long now = WaystoneNetwork.now(server.getServer());
        GlobalPos p = partner.get();
        Component msg = Component.translatable("block.slowlight.waystone.linked_to", p.pos().getX(), p.pos().getY(),
                p.pos().getZ(), p.dimension().location().getPath());
        Optional<WaystoneNetwork.Shipment> in = net.incoming(stone.pair(), here);
        if (in.isPresent()) {
            msg = Component.translatable("block.slowlight.waystone.incoming", msg,
                    WaystoneBlockEntity.when(in.get().arriveAt() - now));
        }
        return msg;
    }

    private static void say(Player player, String key) {
        player.displayClientMessage(Component.translatable(key), true);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel server
                && level.getBlockEntity(pos) instanceof WaystoneBlockEntity stone) {
            for (ItemStack item : stone.takeArrived()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), item);
            }
            for (ItemStack item : stone.takeStored()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), item);
            }
            UUID pair = stone.pair();
            if (pair != null) {
                // The stone gives its half back, still knowing where the other stone stands.
                WaystoneNetwork net = WaystoneNetwork.get(server.getServer());
                GlobalPos here = stone.here();
                net.leave(pair, here);
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(),
                        HalfPearlItem.of(pair, net.partner(pair, here)));
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.slowlight.waystone.tip").withStyle(ChatFormatting.GRAY));
    }
}
