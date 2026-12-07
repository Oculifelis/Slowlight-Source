package dev.slowlight.block;

import dev.slowlight.SlowlightWeathering;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.LevelAccessor;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CeilingHangingSignBlock;
import net.minecraft.world.level.block.ChangeOverTimeBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.WallHangingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.WeatheringCopperFullBlock;
import net.minecraft.world.level.block.WeatheringCopperSlabBlock;
import net.minecraft.world.level.block.WeatheringCopperStairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.WoodType;

/**
 * Gloamwood that silvers in the weather, in copper's four steps: Gloamwood, Faded, Weathered, Silvered. It uses
 * copper's own ageing (the neighbour-aware chance of ChangeOverTimeBlock), and a honeycomb waxes it and an axe scrapes
 * a step (or the wax) back off. Unlike copper it only weathers out in the open: a plank with sky over one of its
 * faces. Houses built of it keep their colour indoors. The plank patterns, fence, gate, door, trapdoor, button,
 * pressure plate, logs, wood and signs weather the same way. An axe strips a log before it scrapes it, so a weathered
 * log strips to the same step's stripped log. Signs are waxed by vanilla's own honeycomb, which also stops their
 * ageing; their writing goes with them from step to step, and an axe takes the wax or a step back off.
 *
 * <p>1.20.1: vanilla's copper tables (WeatheringCopper.NEXT_BY_BLOCK, HoneycombItem.WAXABLES) are fixed and there are
 * no data maps, so the steps come from {@link SlowlightWeathering}'s own tables: these blocks answer getNext and
 * isRandomlyTicking from them, and SlowlightWeathering's event handlers do the honeycomb and the axe.
 */
public final class GloamWeathering {
    private GloamWeathering() {
    }

    /** True when the sky reaches one of the block's faces, the bottom aside. */
    public static boolean outdoors(Level level, BlockPos pos) {
        for (Direction d : Direction.values()) {
            if (d != Direction.DOWN && level.canSeeSky(pos.relative(d))
                    && !level.getBlockState(pos.relative(d)).isSolidRender(level, pos.relative(d))) {
                return true;
            }
        }
        return false;
    }

    public static class Planks extends WeatheringCopperFullBlock {
        public Planks(WeatheringCopper.WeatherState age, Properties properties) {
            super(age, properties);
        }

        @Override
        public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (outdoors(level, pos)) {
                super.randomTick(state, level, pos, random);
            }
        }

        @Override
        public boolean isRandomlyTicking(BlockState state) {
            return SlowlightWeathering.next(state).isPresent();
        }

        @Override
        public Optional<BlockState> getNext(BlockState state) {
            return SlowlightWeathering.next(state);
        }
    }

    public static class Stairs extends WeatheringCopperStairBlock {
        public Stairs(WeatheringCopper.WeatherState age, BlockState base, Properties properties) {
            super(age, base, properties);
        }

        @Override
        public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (outdoors(level, pos)) {
                super.randomTick(state, level, pos, random);
            }
        }

        @Override
        public boolean isRandomlyTicking(BlockState state) {
            return SlowlightWeathering.next(state).isPresent();
        }

        @Override
        public Optional<BlockState> getNext(BlockState state) {
            return SlowlightWeathering.next(state);
        }
    }

    public static class Slab extends WeatheringCopperSlabBlock {
        public Slab(WeatheringCopper.WeatherState age, Properties properties) {
            super(age, properties);
        }

        @Override
        public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (outdoors(level, pos)) {
                super.randomTick(state, level, pos, random);
            }
        }

        @Override
        public boolean isRandomlyTicking(BlockState state) {
            return SlowlightWeathering.next(state).isPresent();
        }

        @Override
        public Optional<BlockState> getNext(BlockState state) {
            return SlowlightWeathering.next(state);
        }
    }

    /**
     * A Gloamwood door, waxed or not. Vanilla 1.20.1 drops a door's other half when it turns into a different block, so
     * this one takes on its other half's new block instead, as 1.21 does: a step, a wax or a scrape changes both halves.
     */
    public static class GloamDoor extends DoorBlock {
        public GloamDoor(Properties properties, BlockSetType set) {
            super(properties, set);
        }

        @Override
        public BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level,
                                      BlockPos pos, BlockPos neighbourPos) {
            DoubleBlockHalf half = state.getValue(HALF);
            if (direction.getAxis() == Axis.Y && half == DoubleBlockHalf.LOWER == (direction == Direction.UP)
                    && neighbour.getBlock() instanceof GloamDoor && neighbour.getBlock() != this
                    && neighbour.getValue(HALF) != half) {
                return neighbour.setValue(HALF, half);
            }
            return super.updateShape(state, direction, neighbour, level, pos, neighbourPos);
        }
    }

    // Only the lower half ages; the upper follows it through GloamDoor#updateShape.
    public static class Door extends GloamDoor implements WeatheringCopper {
        private final WeatheringCopper.WeatherState age;

        public Door(WeatheringCopper.WeatherState age, Properties properties, BlockSetType set) {
            super(properties, set);
            this.age = age;
        }

        @Override
        public WeatheringCopper.WeatherState getAge() {
            return age;
        }

        @Override
        public Optional<BlockState> getNext(BlockState state) {
            return SlowlightWeathering.next(state);
        }

        @Override
        public boolean isRandomlyTicking(BlockState state) {
            return state.getValue(HALF) == DoubleBlockHalf.LOWER && SlowlightWeathering.next(state).isPresent();
        }

        @Override
        public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (outdoors(level, pos)) {
                onRandomTick(state, level, pos, random);
            }
        }
    }

    public static class TrapDoor extends TrapDoorBlock implements WeatheringCopper {
        private final WeatheringCopper.WeatherState age;

        public TrapDoor(WeatheringCopper.WeatherState age, Properties properties, BlockSetType set) {
            super(properties, set);
            this.age = age;
        }

        @Override
        public WeatheringCopper.WeatherState getAge() {
            return age;
        }

        @Override
        public Optional<BlockState> getNext(BlockState state) {
            return SlowlightWeathering.next(state);
        }

        @Override
        public boolean isRandomlyTicking(BlockState state) {
            return SlowlightWeathering.next(state).isPresent();
        }

        @Override
        public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (outdoors(level, pos)) {
                onRandomTick(state, level, pos, random);
            }
        }
    }

    public static class Fence extends FenceBlock implements WeatheringCopper {
        private final WeatheringCopper.WeatherState age;

        public Fence(WeatheringCopper.WeatherState age, Properties properties) {
            super(properties);
            this.age = age;
        }

        @Override
        public WeatheringCopper.WeatherState getAge() {
            return age;
        }

        @Override
        public Optional<BlockState> getNext(BlockState state) {
            return SlowlightWeathering.next(state);
        }

        @Override
        public boolean isRandomlyTicking(BlockState state) {
            return SlowlightWeathering.next(state).isPresent();
        }

        @Override
        public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (outdoors(level, pos)) {
                onRandomTick(state, level, pos, random);
            }
        }
    }

    public static class Gate extends FenceGateBlock implements WeatheringCopper {
        private final WeatheringCopper.WeatherState age;

        public Gate(WeatheringCopper.WeatherState age, Properties properties, WoodType wood) {
            super(properties, wood);
            this.age = age;
        }

        @Override
        public WeatheringCopper.WeatherState getAge() {
            return age;
        }

        @Override
        public Optional<BlockState> getNext(BlockState state) {
            return SlowlightWeathering.next(state);
        }

        @Override
        public boolean isRandomlyTicking(BlockState state) {
            return SlowlightWeathering.next(state).isPresent();
        }

        @Override
        public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (outdoors(level, pos)) {
                onRandomTick(state, level, pos, random);
            }
        }
    }

    public static class Button extends ButtonBlock implements WeatheringCopper {
        private final WeatheringCopper.WeatherState age;

        public Button(WeatheringCopper.WeatherState age, Properties properties, BlockSetType set, int ticksHeld) {
            super(properties, set, ticksHeld, true);
            this.age = age;
        }

        @Override
        public WeatheringCopper.WeatherState getAge() {
            return age;
        }

        @Override
        public Optional<BlockState> getNext(BlockState state) {
            return SlowlightWeathering.next(state);
        }

        @Override
        public boolean isRandomlyTicking(BlockState state) {
            return SlowlightWeathering.next(state).isPresent();
        }

        @Override
        public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (outdoors(level, pos)) {
                onRandomTick(state, level, pos, random);
            }
        }
    }

    public static class Plate extends PressurePlateBlock implements WeatheringCopper {
        private final WeatheringCopper.WeatherState age;

        public Plate(WeatheringCopper.WeatherState age, Properties properties, BlockSetType set) {
            super(PressurePlateBlock.Sensitivity.EVERYTHING, properties, set);
            this.age = age;
        }

        @Override
        public WeatheringCopper.WeatherState getAge() {
            return age;
        }

        @Override
        public Optional<BlockState> getNext(BlockState state) {
            return SlowlightWeathering.next(state);
        }

        @Override
        public boolean isRandomlyTicking(BlockState state) {
            return SlowlightWeathering.next(state).isPresent();
        }

        @Override
        public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (outdoors(level, pos)) {
                onRandomTick(state, level, pos, random);
            }
        }
    }

    /** A log, wood or stripped one. {@code stripped} is the same step's stripped twin, or null for stripped ones. */
    public static class Log extends RotatedPillarBlock implements WeatheringCopper {
        private final WeatheringCopper.WeatherState age;
        private final Supplier<? extends Block> stripped;

        public Log(WeatheringCopper.WeatherState age, Supplier<? extends Block> stripped, Properties properties) {
            super(properties);
            this.age = age;
            this.stripped = stripped;
        }

        @Override
        public WeatheringCopper.WeatherState getAge() {
            return age;
        }

        // Forge asks the tool-modification event first; it only answers scraping and wax, so stripping lands here.
        @Override
        public BlockState getToolModifiedState(BlockState state, UseOnContext context, ToolAction ability, boolean simulate) {
            if (ability == ToolActions.AXE_STRIP && stripped != null) {
                return stripped.get().defaultBlockState().setValue(AXIS, state.getValue(AXIS));
            }
            return super.getToolModifiedState(state, context, ability, simulate);
        }

        @Override
        public Optional<BlockState> getNext(BlockState state) {
            return SlowlightWeathering.next(state);
        }

        @Override
        public boolean isRandomlyTicking(BlockState state) {
            return SlowlightWeathering.next(state).isPresent();
        }

        @Override
        public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (outdoors(level, pos)) {
                onRandomTick(state, level, pos, random);
            }
        }
    }

    /** Swaps a sign for another step, its writing and wax carried over. */
    static void swapSign(Level level, BlockPos pos, BlockState next) {
        BlockEntity old = level.getBlockEntity(pos);
        CompoundTag data = old == null ? null : old.saveWithoutMetadata();
        level.setBlock(pos, next, Block.UPDATE_ALL_IMMEDIATE);
        BlockEntity now = level.getBlockEntity(pos);
        if (data != null && now != null) {
            now.load(data);
            now.setChanged();
            level.sendBlockUpdated(pos, next, next, Block.UPDATE_ALL);
        }
    }

    /**
     * A sign's random tick: out in the open and not waxed, it may go one step on. The chance is copper's own
     * (ChangeOverTimeBlock#onRandomTick and #applyChangeOverTime), copied here because 1.20.1 swaps the block straight
     * in and would drop the writing.
     */
    static void ageSign(WeatheringCopper block, BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!outdoors(level, pos) || level.getBlockEntity(pos) instanceof SignBlockEntity sign && sign.isWaxed()) {
            return;
        }
        if (random.nextFloat() >= 0.05688889F) {
            return;
        }
        int age = block.getAge().ordinal();
        int same = 0;
        int older = 0;
        for (BlockPos near : BlockPos.withinManhattan(pos, 4, 4, 4)) {
            if (near.distManhattan(pos) > 4) {
                break;
            }
            if (near.equals(pos) || !(level.getBlockState(near).getBlock() instanceof ChangeOverTimeBlock<?> other)) {
                continue;
            }
            Enum<?> theirs = other.getAge();
            if (block.getAge().getClass() == theirs.getClass()) {
                if (theirs.ordinal() < age) {
                    return;
                }
                if (theirs.ordinal() > age) {
                    older++;
                } else {
                    same++;
                }
            }
        }
        float f = (float) (older + 1) / (float) (older + same + 1);
        if (random.nextFloat() < f * f * block.getChanceModifier()) {
            block.getNext(state).ifPresent(next -> swapSign(level, pos, next));
        }
    }

    /** An axe on a sign takes the wax off, or else a step. Null when it does neither, so the sign acts as usual. */
    static InteractionResult scrapeSign(BlockState state, ItemStack stack, Level level, BlockPos pos, Player player,
                                        InteractionHand hand) {
        if (!stack.canPerformAction(ToolActions.AXE_SCRAPE) || !(level.getBlockEntity(pos) instanceof SignBlockEntity sign)) {
            return null;
        }
        if (sign.isWaxed()) {
            if (!level.isClientSide) {
                sign.setWaxed(false);
                level.sendBlockUpdated(pos, state, state, Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.AXE_WAX_OFF, SoundSource.BLOCKS, 1.0F, 1.0F);
                level.levelEvent(null, 3004, pos, 0);
            }
        } else {
            Optional<BlockState> previous = SlowlightWeathering.previous(state);
            if (previous.isEmpty()) {
                return null;
            }
            if (!level.isClientSide) {
                swapSign(level, pos, previous.get());
                level.playSound(null, pos, SoundEvents.AXE_SCRAPE, SoundSource.BLOCKS, 1.0F, 1.0F);
                level.levelEvent(null, 3005, pos, 0);
            }
        }
        if (!level.isClientSide) {
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, state));
            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    public static class Sign extends StandingSignBlock implements WeatheringCopper {
        private final WeatheringCopper.WeatherState age;

        public Sign(WeatheringCopper.WeatherState age, WoodType wood, Properties properties) {
            super(properties, wood);
            this.age = age;
        }

        @Override
        public WeatheringCopper.WeatherState getAge() {
            return age;
        }

        @Override
        public Optional<BlockState> getNext(BlockState state) {
            return SlowlightWeathering.next(state);
        }

        @Override
        public boolean isRandomlyTicking(BlockState state) {
            return SlowlightWeathering.next(state).isPresent();
        }

        @Override
        public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            ageSign(this, state, level, pos, random);
        }

        @Override
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                     BlockHitResult hit) {
            InteractionResult r = scrapeSign(state, player.getItemInHand(hand), level, pos, player, hand);
            return r != null ? r : super.use(state, level, pos, player, hand, hit);
        }
    }

    public static class WallSign extends WallSignBlock implements WeatheringCopper {
        private final WeatheringCopper.WeatherState age;

        public WallSign(WeatheringCopper.WeatherState age, WoodType wood, Properties properties) {
            super(properties, wood);
            this.age = age;
        }

        @Override
        public WeatheringCopper.WeatherState getAge() {
            return age;
        }

        @Override
        public Optional<BlockState> getNext(BlockState state) {
            return SlowlightWeathering.next(state);
        }

        @Override
        public boolean isRandomlyTicking(BlockState state) {
            return SlowlightWeathering.next(state).isPresent();
        }

        @Override
        public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            ageSign(this, state, level, pos, random);
        }

        @Override
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                     BlockHitResult hit) {
            InteractionResult r = scrapeSign(state, player.getItemInHand(hand), level, pos, player, hand);
            return r != null ? r : super.use(state, level, pos, player, hand, hit);
        }
    }

    public static class HangingSign extends CeilingHangingSignBlock implements WeatheringCopper {
        private final WeatheringCopper.WeatherState age;

        public HangingSign(WeatheringCopper.WeatherState age, WoodType wood, Properties properties) {
            super(properties, wood);
            this.age = age;
        }

        @Override
        public WeatheringCopper.WeatherState getAge() {
            return age;
        }

        @Override
        public Optional<BlockState> getNext(BlockState state) {
            return SlowlightWeathering.next(state);
        }

        @Override
        public boolean isRandomlyTicking(BlockState state) {
            return SlowlightWeathering.next(state).isPresent();
        }

        @Override
        public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            ageSign(this, state, level, pos, random);
        }

        @Override
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                     BlockHitResult hit) {
            InteractionResult r = scrapeSign(state, player.getItemInHand(hand), level, pos, player, hand);
            return r != null ? r : super.use(state, level, pos, player, hand, hit);
        }
    }

    public static class WallHangingSign extends WallHangingSignBlock implements WeatheringCopper {
        private final WeatheringCopper.WeatherState age;

        public WallHangingSign(WeatheringCopper.WeatherState age, WoodType wood, Properties properties) {
            super(properties, wood);
            this.age = age;
        }

        @Override
        public WeatheringCopper.WeatherState getAge() {
            return age;
        }

        @Override
        public Optional<BlockState> getNext(BlockState state) {
            return SlowlightWeathering.next(state);
        }

        @Override
        public boolean isRandomlyTicking(BlockState state) {
            return SlowlightWeathering.next(state).isPresent();
        }

        @Override
        public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            ageSign(this, state, level, pos, random);
        }

        @Override
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                     BlockHitResult hit) {
            InteractionResult r = scrapeSign(state, player.getItemInHand(hand), level, pos, player, hand);
            return r != null ? r : super.use(state, level, pos, player, hand, hit);
        }
    }
}
