package dev.slowlight.autotest;

import dev.slowlight.SlowlightBlocks;
import dev.slowlight.SlowlightCrafts;
import dev.slowlight.block.FlowerPressBlockEntity;
import dev.slowlight.block.PressedFlowersBlock;
import dev.slowlight.block.PressedFlowersBlockEntity;
import dev.slowlight.block.SlowCandleBlock;
import dev.slowlight.block.SlowCandleBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.HoneycombItem;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import static dev.slowlight.autotest.ServerChecks.check;
import static dev.slowlight.autotest.ServerChecks.info;

/**
 * Play-test checks for weathered Gloamwood, the Flower Press and the Slow Candle, in a patch at x 66..72, z 12.
 * Time is skipped by rewriting the block entities' saved start times, not by waiting days.
 */
@EventBusSubscriber(modid = "slowlight_autotest")
public final class CraftsChecks {
    private static final int Y = -60;
    private static final BlockPos OUT = new BlockPos(66, Y, 12);
    private static final BlockPos IN = new BlockPos(68, Y, 12);
    private static final BlockPos PRESS = new BlockPos(70, Y, 12);
    private static final BlockPos CANDLE = new BlockPos(72, Y, 12);
    private static final long DAY = 24000L;

    private static int t = -1;
    /** The client asks for the world view of everything new (ClientDriver step 82); the server says when it's built. */
    public static volatile boolean clientWantsView;
    public static volatile boolean viewReady;
    /** Then a second look, straight down at the flowers on the ground. */
    public static volatile boolean clientWantsGround;
    public static volatile boolean groundReady;
    /** Then the weathered logs and signs. */
    public static volatile boolean clientWantsStages;
    public static volatile boolean stagesReady;

    private CraftsChecks() {
    }

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("slowlight", id));
    }

    static void start(ServerLevel level) {
        t = 0;
        Block planks = SlowlightBlocks.GLOAMWOOD_PLANKS.get();
        check("weathering.steps", WeatheringCopper.getNext(planks).orElse(null) == block("faded_gloamwood_planks")
                        && WeatheringCopper.getNext(block("weathered_gloamwood_stairs")).orElse(null) == block("silvered_gloamwood_stairs")
                        && WeatheringCopper.getNext(block("silvered_gloamwood_slab")).isEmpty()
                        && WeatheringCopper.getPrevious(block("faded_gloamwood_planks")).orElse(null) == planks,
                "Gloamwood -> Faded -> Weathered -> Silvered, from the oxidizables data map; an axe scrapes back");
        check("weathering.waxes", HoneycombItem.getWaxed(block("silvered_gloamwood_planks").defaultBlockState())
                        .map(BlockState::getBlock).orElse(null) == block("waxed_silvered_gloamwood_planks")
                        && HoneycombItem.getWaxed(planks.defaultBlockState()).map(BlockState::getBlock).orElse(null) == block("waxed_gloamwood_planks")
                        && WeatheringCopper.getNext(block("waxed_faded_gloamwood_planks")).isEmpty(),
                "a honeycomb waxes each step, and waxed ones stay");
        check("weathering.planks_tag", block("silvered_gloamwood_planks").defaultBlockState().is(BlockTags.PLANKS),
                "weathered planks are still #planks");
        check("weathering.rest_of_set", WeatheringCopper.getNext(block("gloamwood_fence")).orElse(null) == block("faded_gloamwood_fence")
                        && WeatheringCopper.getNext(block("weathered_gloamwood_planks_bricks_slab")).orElse(null)
                                == block("silvered_gloamwood_planks_bricks_slab")
                        && WeatheringCopper.getPrevious(block("faded_gloamwood_door")).orElse(null) == block("gloamwood_door")
                        && HoneycombItem.getWaxed(block("silvered_gloamwood_trapdoor").defaultBlockState())
                                .map(BlockState::getBlock).orElse(null) == block("waxed_silvered_gloamwood_trapdoor")
                        && HoneycombItem.getWaxed(block("gloamwood_button").defaultBlockState())
                                .map(BlockState::getBlock).orElse(null) == block("waxed_gloamwood_button")
                        && WeatheringCopper.getNext(block("waxed_faded_gloamwood_pressure_plate")).isEmpty()
                        && block("faded_gloamwood_planks_bricks").defaultBlockState().is(BlockTags.PLANKS)
                        && block("weathered_gloamwood_fence_gate").defaultBlockState().is(BlockTags.FENCE_GATES),
                "plank patterns, fence, gate, door, trapdoor, button and plate step, scrape and wax like the planks");
        check("weathering.door_item", block("faded_gloamwood_door").asItem() instanceof DoubleHighBlockItem,
                "the weathered door items place both halves");
        // A honeycomb on a Faded door's lower half (sneaking) waxes both halves.
        BlockPos doorAt = new BlockPos(84, Y, 12);
        level.setBlock(doorAt.below(), Blocks.STONE.defaultBlockState(), 3);
        BlockState door = block("faded_gloamwood_door").defaultBlockState();
        level.setBlock(doorAt, door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER), 3);
        level.setBlock(doorAt.above(), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 3);
        FakePlayer waxer = FakePlayerFactory.getMinecraft(level);
        ItemStack comb = new ItemStack(Items.HONEYCOMB);
        waxer.setItemInHand(InteractionHand.MAIN_HAND, comb);
        waxer.setShiftKeyDown(true); // a plain click opens a door, as with copper ones
        waxer.gameMode.useItemOn(waxer, level, comb, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(doorAt), Direction.NORTH, doorAt, false));
        check("weathering.door_halves", level.getBlockState(doorAt).getBlock() == block("waxed_faded_gloamwood_door")
                        && level.getBlockState(doorAt.above()).getBlock() == block("waxed_faded_gloamwood_door"),
                "a honeycomb on a Faded door's lower half: lower " + BuiltInRegistries.BLOCK.getKey(level.getBlockState(doorAt).getBlock())
                        + ", upper " + BuiltInRegistries.BLOCK.getKey(level.getBlockState(doorAt.above()).getBlock()));

        // One plank in the open, one shut in stone: give each a few hundred random ticks.
        level.setBlock(OUT, planks.defaultBlockState(), 3);
        level.setBlock(IN, planks.defaultBlockState(), 3);
        for (Direction d : Direction.values()) {
            if (d != Direction.DOWN) {
                level.setBlock(IN.relative(d), Blocks.STONE.defaultBlockState(), 3);
            }
        }
        for (int i = 0; i < 2000; i++) {
            for (BlockPos p : new BlockPos[]{OUT, IN}) {
                BlockState s = level.getBlockState(p);
                if (s.isRandomlyTicking()) {
                    s.randomTick(level, p, level.getRandom());
                }
            }
        }
        check("weathering.outdoors", level.getBlockState(OUT).getBlock() != planks,
                "2000 random ticks in the open: now " + BuiltInRegistries.BLOCK.getKey(level.getBlockState(OUT).getBlock()));
        check("weathering.indoors_keeps", level.getBlockState(IN).getBlock() == planks,
                "2000 random ticks shut in stone: still " + BuiltInRegistries.BLOCK.getKey(level.getBlockState(IN).getBlock()));
        // A fence in the same open spot ages too: the rest of the set ticks as the planks do.
        Block fence = block("gloamwood_fence");
        level.setBlock(OUT, fence.defaultBlockState(), 3);
        for (int i = 0; i < 2000; i++) {
            BlockState s = level.getBlockState(OUT);
            if (s.isRandomlyTicking()) {
                s.randomTick(level, OUT, level.getRandom());
            }
        }
        check("weathering.fence_outdoors", level.getBlockState(OUT).getBlock() != fence,
                "2000 random ticks in the open: now " + BuiltInRegistries.BLOCK.getKey(level.getBlockState(OUT).getBlock()));

        // Logs, wood and signs weather too (SL72).
        check("weathering.logs", WeatheringCopper.getNext(block("gloamwood_log")).orElse(null) == block("faded_gloamwood_log")
                        && WeatheringCopper.getNext(block("weathered_stripped_gloamwood_wood")).orElse(null)
                                == block("silvered_stripped_gloamwood_wood")
                        && WeatheringCopper.getPrevious(block("faded_gloamwood_wood")).orElse(null) == block("gloamwood_wood")
                        && HoneycombItem.getWaxed(block("faded_gloamwood_log").defaultBlockState())
                                .map(BlockState::getBlock).orElse(null) == block("waxed_faded_gloamwood_log")
                        && WeatheringCopper.getNext(block("waxed_faded_gloamwood_log")).isEmpty()
                        && block("silvered_gloamwood_log").defaultBlockState().is(BlockTags.LOGS)
                        && block("waxed_silvered_stripped_gloamwood_log").defaultBlockState().is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK, net.minecraft.resources.Identifier.withDefaultNamespace("logs_that_burn")))
                        && WeatheringCopper.getNext(block("gloamwood_hanging_sign")).orElse(null) == block("faded_gloamwood_hanging_sign")
                        && WeatheringCopper.getNext(block("weathered_gloamwood_wall_sign")).orElse(null) == block("silvered_gloamwood_wall_sign"),
                "logs, wood, stripped ones and signs step, wax and stay #logs");
        // An axe strips a Faded log to a Faded stripped log, and then scrapes that back a step.
        BlockPos logAt = new BlockPos(86, Y, 12);
        FakePlayer axer = FakePlayerFactory.getMinecraft(level);
        axer.setShiftKeyDown(false);
        ItemStack axe = new ItemStack(Items.IRON_AXE);
        axer.setItemInHand(InteractionHand.MAIN_HAND, axe);
        BlockHitResult logHit = new BlockHitResult(Vec3.atCenterOf(logAt), Direction.UP, logAt, false);
        level.setBlock(logAt, block("faded_gloamwood_log").defaultBlockState()
                .setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.X), 3);
        axer.gameMode.useItemOn(axer, level, axe, InteractionHand.MAIN_HAND, logHit);
        BlockState stripped = level.getBlockState(logAt);
        axer.gameMode.useItemOn(axer, level, axe, InteractionHand.MAIN_HAND, logHit);
        BlockState scraped = level.getBlockState(logAt);
        level.setBlock(logAt, block("waxed_faded_gloamwood_log").defaultBlockState(), 3);
        axer.gameMode.useItemOn(axer, level, axe, InteractionHand.MAIN_HAND, logHit);
        BlockState waxedStripped = level.getBlockState(logAt);
        check("weathering.log_axe", stripped.getBlock() == block("faded_stripped_gloamwood_log")
                        && stripped.getValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS) == Direction.Axis.X
                        && scraped.getBlock() == block("stripped_gloamwood_log")
                        && waxedStripped.getBlock() == block("waxed_faded_stripped_gloamwood_log"),
                "axe on a Faded log: " + BuiltInRegistries.BLOCK.getKey(stripped.getBlock()) + ", then "
                        + BuiltInRegistries.BLOCK.getKey(scraped.getBlock()) + "; on a waxed one: "
                        + BuiltInRegistries.BLOCK.getKey(waxedStripped.getBlock()));
        // A sign in the open ages and keeps its writing (a plain one, since the plain planks shut in at IN hold back older stages); a waxed one does not age; an axe takes the wax, then a step.
        BlockPos waxedAt = new BlockPos(88, Y, 12);
        for (BlockPos p : new BlockPos[]{OUT, waxedAt}) {
            level.setBlock(p.below(), Blocks.STONE.defaultBlockState(), 3);
        }
        level.setBlock(OUT, block("gloamwood_sign").defaultBlockState(), 3);
        level.setBlock(waxedAt, block("weathered_gloamwood_sign").defaultBlockState(), 3);
        for (BlockPos p : new BlockPos[]{OUT, waxedAt}) {
            if (level.getBlockEntity(p) instanceof net.minecraft.world.level.block.entity.SignBlockEntity sign) {
                sign.setText(net.minecraft.world.level.block.entity.SignText.EMPTY.asMutable()
                        .setLine(0, net.minecraft.network.chat.Component.literal("Slowlight")).asImmutable(),
                        net.minecraft.world.level.block.entity.SignTextSlot.FRONT);
                sign.setWaxed(p == waxedAt);
            }
        }
        for (int i = 0; i < 2000; i++) {
            for (BlockPos p : new BlockPos[]{OUT, waxedAt}) {
                BlockState s = level.getBlockState(p);
                if (s.isRandomlyTicking()) {
                    s.randomTick(level, p, level.getRandom());
                }
            }
        }
        String text = level.getBlockEntity(OUT) instanceof net.minecraft.world.level.block.entity.SignBlockEntity sign
                ? sign.getText(net.minecraft.world.level.block.entity.SignTextSlot.FRONT).getMessages(false).get(0).getString() : "(no sign)";
        check("weathering.sign_ages", level.getBlockState(OUT).getBlock() != block("gloamwood_sign") && text.equals("Slowlight"),
                "2000 random ticks in the open: now " + BuiltInRegistries.BLOCK.getKey(level.getBlockState(OUT).getBlock())
                        + ", reading '" + text + "'");
        check("weathering.sign_wax_keeps", level.getBlockState(waxedAt).getBlock() == block("weathered_gloamwood_sign"),
                "a waxed sign after 2000 random ticks: " + BuiltInRegistries.BLOCK.getKey(level.getBlockState(waxedAt).getBlock()));
        BlockHitResult signHit = new BlockHitResult(Vec3.atCenterOf(waxedAt), Direction.SOUTH, waxedAt, false);
        axer.gameMode.useItemOn(axer, level, axe, InteractionHand.MAIN_HAND, signHit);
        boolean waxOff = level.getBlockEntity(waxedAt) instanceof net.minecraft.world.level.block.entity.SignBlockEntity s1
                && !s1.isWaxed() && level.getBlockState(waxedAt).getBlock() == block("weathered_gloamwood_sign");
        axer.gameMode.useItemOn(axer, level, axe, InteractionHand.MAIN_HAND, signHit);
        String after = level.getBlockEntity(waxedAt) instanceof net.minecraft.world.level.block.entity.SignBlockEntity s2
                ? s2.getText(net.minecraft.world.level.block.entity.SignTextSlot.FRONT).getMessages(false).get(0).getString() : "(no sign)";
        check("weathering.sign_axe", waxOff && level.getBlockState(waxedAt).getBlock() == block("faded_gloamwood_sign")
                        && after.equals("Slowlight"),
                "axe on a waxed Weathered sign: wax off " + waxOff + ", then "
                        + BuiltInRegistries.BLOCK.getKey(level.getBlockState(waxedAt).getBlock()) + " reading '" + after + "'");

        // The press: a poppy goes in, dirt does not; then three days are skipped.
        level.setBlock(PRESS, SlowlightCrafts.FLOWER_PRESS.get().defaultBlockState(), 3);
        FlowerPressBlockEntity press = (FlowerPressBlockEntity) level.getBlockEntity(PRESS);
        check("press.only_flowers", !press.insert(new ItemStack(Items.DIRT)) && press.insert(new ItemStack(Items.POPPY)),
                "#slowlight:pressable takes a poppy and not dirt");
        // The autotest pack adds fern to #slowlight:pressable; the shipped tag doesn't list it.
        check("press.tag_from_pack", new ItemStack(Items.FERN).is(SlowlightCrafts.PRESSABLE),
                "a pack's entry in #slowlight:pressable is accepted (fern)");
        CompoundTag tag = press.saveWithoutMetadata(level.registryAccess());
        tag.putLong("Since", level.getGameTime() - 3 * DAY - 1);
        press.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));

        // The candle: lit, with a day and a half already burned.
        level.setBlock(CANDLE.below(), Blocks.STONE.defaultBlockState(), 3);
        level.setBlock(CANDLE, SlowlightCrafts.SLOW_CANDLE.get().defaultBlockState(), 3);
        BlockState c = level.getBlockState(CANDLE);
        check("candle.lights_like_a_candle", CandleBlock.canLight(c), "flint and steel and fire charges can light it");
        // Through the whole click, as a player would: flint and steel lights it (not the status message).
        FakePlayer lighter = FakePlayerFactory.getMinecraft(level);
        ItemStack flint = new ItemStack(Items.FLINT_AND_STEEL);
        lighter.setItemInHand(InteractionHand.MAIN_HAND, flint);
        lighter.gameMode.useItemOn(lighter, level, flint, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(CANDLE), Direction.UP, CANDLE, false));
        check("candle.flint_lights", level.getBlockState(CANDLE).getValue(SlowCandleBlock.LIT),
                "flint and steel used on the unlit candle: " + level.getBlockState(CANDLE));
        c = level.getBlockState(CANDLE);
        level.setBlock(CANDLE, c.setValue(SlowCandleBlock.LIT, true), 3);
        SlowCandleBlockEntity candle = (SlowCandleBlockEntity) level.getBlockEntity(CANDLE);
        CompoundTag ct = candle.saveWithoutMetadata(level.registryAccess());
        ct.putLong("Burned", DAY + DAY / 2);
        ct.putString("State", "lit");
        ct.putLong("LitAt", level.getGameTime());
        candle.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), ct));
        // The burn saves whole and comes back the same; a save from before State still loads lit, and a lit State
        // without its start time loads out rather than half lit.
        CompoundTag again = candle.saveWithoutMetadata(level.registryAccess());
        SlowCandleBlockEntity copy = new SlowCandleBlockEntity(CANDLE, level.getBlockState(CANDLE));
        copy.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), again));
        CompoundTag legacy = again.copy();
        legacy.remove("State");
        SlowCandleBlockEntity old = new SlowCandleBlockEntity(CANDLE, level.getBlockState(CANDLE));
        old.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), legacy));
        CompoundTag half = again.copy();
        half.remove("LitAt");
        SlowCandleBlockEntity broken = new SlowCandleBlockEntity(CANDLE, level.getBlockState(CANDLE));
        broken.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), half));
        check("candle.burn_saves", candle.burn() == SlowCandleBlockEntity.Burn.LIT
                        && copy.saveWithoutMetadata(level.registryAccess()).equals(again)
                        && old.burn() == SlowCandleBlockEntity.Burn.LIT
                        && broken.burn() == SlowCandleBlockEntity.Burn.OUT && !broken.saveWithoutMetadata(level.registryAccess()).contains("LitAt"),
                "saved " + again + "; old save " + old.burn() + "; lit without LitAt " + broken.burn());


        // Pressed flowers laid down by the item, as a player would: four on the ground share a block, a fifth won't
        // fit; one used on the side of a block goes on the wall. Breaking gives each back, still its own flower.
        BlockPos base = new BlockPos(74, Y - 1, 12);
        BlockPos onFloor = base.above();
        BlockPos stone = new BlockPos(76, Y, 12);
        level.setBlock(onFloor, Blocks.AIR.defaultBlockState(), 3);
        level.setBlock(stone, Blocks.STONE.defaultBlockState(), 3);
        level.setBlock(stone.west(), Blocks.AIR.defaultBlockState(), 3);
        FakePlayer fake = FakePlayerFactory.getMinecraft(level);
        Item[] laid = {Items.POPPY, Items.CORNFLOWER, Items.ALLIUM, Items.DANDELION, Items.AZURE_BLUET};
        int took = 0;
        for (Item f : laid) {
            if (use(level, fake, f, base, Direction.UP)) {
                took++;
            }
        }
        BlockState fs = level.getBlockState(onFloor);
        check("pressed.floor_quarters", took == 4 && fs.getBlock() instanceof PressedFlowersBlock
                        && fs.getValue(PressedFlowersBlock.FLOWERS) == 4 && fs.getValue(PressedFlowersBlock.FACE) == AttachFace.FLOOR
                        && level.getBlockEntity(onFloor) instanceof PressedFlowersBlockEntity be && be.flowers().size() == 4,
                "five used on the ground: " + took + " laid, state " + fs);
        java.util.List<ItemStack> drops = Block.getDrops(fs, level, onFloor, level.getBlockEntity(onFloor));
        check("pressed.drops_each", drops.size() == 4 && drops.get(1).get(SlowlightCrafts.PRESSED_FROM.get()) != null
                        && drops.get(1).get(SlowlightCrafts.PRESSED_FROM.get()).value() == Items.CORNFLOWER,
                "breaking it gives back " + drops);
        boolean wallOk = use(level, fake, Items.OXEYE_DAISY, stone, Direction.WEST);
        BlockState ws = level.getBlockState(stone.west());
        check("pressed.on_wall", wallOk && ws.getBlock() instanceof PressedFlowersBlock
                        && ws.getValue(PressedFlowersBlock.FACE) == AttachFace.WALL && ws.getValue(PressedFlowersBlock.FACING) == Direction.WEST,
                "used on the west side of stone: " + ws);

        // A glowing flower still glows pressed: glow lichen's light (7) passes to the block, a poppy alone gives none.
        BlockPos glowBase = new BlockPos(78, Y - 1, 12);
        level.setBlock(glowBase.above(), Blocks.AIR.defaultBlockState(), 3);
        use(level, fake, Items.POPPY, glowBase, Direction.UP);
        int dark = level.getBlockState(glowBase.above()).getLightEmission();
        use(level, fake, Items.GLOW_LICHEN, glowBase, Direction.UP);
        BlockState gs = level.getBlockState(glowBase.above());
        check("pressed.inherits_glow", dark == 0 && gs.getBlock() instanceof PressedFlowersBlock && gs.getLightEmission() == 7,
                "poppy alone gives " + dark + ", with pressed glow lichen " + gs.getLightEmission() + " (" + gs + ")");
    }

    /** A fake player uses one Pressed Flower of this flower on this face of this block; true if it was laid. */
    private static boolean use(ServerLevel level, FakePlayer player, Item flower, BlockPos pos, Direction face) {
        ItemStack stack = SlowlightCrafts.pressed(flower.builtInRegistryHolder());
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        Vec3 hit = Vec3.atCenterOf(pos).relative(face, 0.5);
        stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(hit, face, pos, false)));
        return stack.isEmpty();
    }

    @SubscribeEvent
    static void tick(ServerTickEvent.Post event) {
        if (clientWantsView) {
            clientWantsView = false;
            buildView(event.getServer().overworld());
        }
        if (clientWantsGround) {
            clientWantsGround = false;
            for (var p : event.getServer().getPlayerList().getPlayers()) {
                p.connection.teleport(60.5, Y + 0.6, 33.0, 180F, 62F);
            }
            groundReady = true;
        }
        if (clientWantsStages) {
            clientWantsStages = false;
            buildStages(event.getServer().overworld());
        }
        if (t < 0 || ++t != 45) {
            return;
        }
        t = -1;
        ServerLevel level = event.getServer().overworld();
        try {
            FlowerPressBlockEntity press = (FlowerPressBlockEntity) level.getBlockEntity(PRESS);
            ItemStack out = press.held();
            check("press.presses", press.done() && out.is(SlowlightCrafts.PRESSED_FLOWER.get())
                            && out.get(SlowlightCrafts.PRESSED_FROM.get()) != null
                            && out.get(SlowlightCrafts.PRESSED_FROM.get()).value() == Items.POPPY,
                    "after three days: " + out + " from " + out.get(SlowlightCrafts.PRESSED_FROM.get()));
            check("press.names_it", out.getHoverName().getString().equals("Pressed Poppy"), "named '" + out.getHoverName().getString() + "'");
            check("press.comparator", level.getBlockState(PRESS).getAnalogOutputSignal(level, PRESS, Direction.NORTH) == 15, "a done press reads 15");
            BlockState c = level.getBlockState(CANDLE);
            check("candle.burns_down", c.is(SlowlightCrafts.SLOW_CANDLE.get()) && c.getValue(SlowCandleBlock.STAGE) == 3
                            && c.getLightEmission(level, CANDLE) == 12,
                    "a day and a half lit: stage " + (c.hasProperty(SlowCandleBlock.STAGE) ? c.getValue(SlowCandleBlock.STAGE) : -1)
                            + " of 4, light " + c.getLightEmission(level, CANDLE));
            info("crafts", "done");
        } catch (Throwable e) {
            ServerChecks.LOG.error("SLTEST FAIL crafts.exception :: crafts check threw", e);
        }
    }

    /** Everything new in one view, by daylight: a Gloamwood wall with pressed flowers on it, flowers on the ground in
     * ones to fours, the four weathering steps with a lit Slow Candle on each (full down to one day left), and an empty
     * and a full press. The player stands south of it, looking north. */
    private static void buildView(ServerLevel level) {
        MinecraftServer server = level.getServer();
        Autotime.set(level, 6000L);
        int z = 30;
        for (int x = 57; x <= 74; x++) {
            for (int dz = -1; dz <= 6; dz++) {
                for (int y = Y; y <= Y + 3; y++) {
                    level.setBlock(new BlockPos(x, y, z + dz), Blocks.AIR.defaultBlockState(), 3);
                }
            }
            for (int y = Y; y <= Y + 2; y++) {
                level.setBlock(new BlockPos(x, y, z - 1), SlowlightBlocks.GLOAMWOOD_PLANKS.get().defaultBlockState(), 3);
            }
        }
        FakePlayer fake = FakePlayerFactory.getMinecraft(level);
        Item[][] wall = {{Items.POPPY, Items.CORNFLOWER, Items.OXEYE_DAISY, Items.ALLIUM}, {Items.BLUE_ORCHID, Items.LILY_OF_THE_VALLEY},
                {Items.TORCHFLOWER, Items.PINK_TULIP, Items.AZURE_BLUET}};
        for (int i = 0; i < wall.length; i++) {
            for (Item f : wall[i]) {
                use(level, fake, f, new BlockPos(60 + i, Y + 1, z - 1), Direction.SOUTH);
            }
        }
        Item[] ground = {Items.DANDELION, Items.RED_TULIP, Items.CORNFLOWER, Items.ORANGE_TULIP, Items.WHITE_TULIP,
                Items.ALLIUM, Items.POPPY, Items.OXEYE_DAISY, Items.BLUE_ORCHID, Items.LILY_OF_THE_VALLEY};
        int g = 0;
        for (int n = 1; n <= 4; n++) {
            for (int k = 0; k < n; k++) {
                use(level, fake, ground[g++ % ground.length], new BlockPos(58 + n, Y - 1, z + 1), Direction.UP);
            }
        }
        String[] steps = {"gloamwood_planks", "faded_gloamwood_planks", "weathered_gloamwood_planks", "silvered_gloamwood_planks"};
        for (int i = 0; i < 4; i++) {
            BlockPos p = new BlockPos(64 + i, Y, z);
            level.setBlock(p, block(steps[i]).defaultBlockState(), 3);
            level.setBlock(p.above(), SlowlightCrafts.SLOW_CANDLE.get().defaultBlockState()
                    .setValue(SlowCandleBlock.STAGE, 4 - i).setValue(SlowCandleBlock.LIT, true), 3);
        }
        BlockState press = SlowlightCrafts.FLOWER_PRESS.get().defaultBlockState()
                .setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, Direction.SOUTH);
        level.setBlock(new BlockPos(64, Y, z + 2), press, 3);
        BlockPos full = new BlockPos(66, Y, z + 2);
        level.setBlock(full, press, 3);
        if (level.getBlockEntity(full) instanceof FlowerPressBlockEntity be) {
            be.insert(new ItemStack(Items.POPPY));
        }
        for (var p : server.getPlayerList().getPlayers()) {
            p.connection.teleport(63.5, Y + 1, z + 5.0, 180F, 36F);
        }
        viewReady = true;
    }

    /** The weathered logs and signs, by daylight: one column per step (log, stripped log, stripped wood, wood), a wall
     * sign and a wall hanging sign on each, a standing sign and a hanging sign in front. */
    private static void buildStages(ServerLevel level) {
        String[] pre = {"", "faded_", "weathered_", "silvered_"};
        String[] word = {"Gloamwood", "Faded", "Weathered", "Silvered"};
        int z = 44;
        for (int x = 54; x <= 72; x++) {
            for (int dz = -2; dz <= 8; dz++) {
                level.setBlock(new BlockPos(x, Y - 1, z + dz), Blocks.GRASS_BLOCK.defaultBlockState(), 3);
                for (int y = Y; y <= Y + 5; y++) {
                    level.setBlock(new BlockPos(x, y, z + dz), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
        for (int i = 0; i < 4; i++) {
            int x = 57 + i * 3;
            String[] column = {"gloamwood_wood", "gloamwood_log", "stripped_gloamwood_log", "stripped_gloamwood_wood"};
            for (int j = 0; j < column.length; j++) {
                level.setBlock(new BlockPos(x, Y + j, z), block(pre[i] + column[j]).defaultBlockState(), 3);
            }
            level.setBlock(new BlockPos(x + 1, Y, z), block(pre[i] + "stripped_gloamwood_log").defaultBlockState()
                    .setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.Z), 3);
            BlockPos wall = new BlockPos(x, Y + 1, z + 1);
            level.setBlock(wall, block(pre[i] + "gloamwood_wall_sign").defaultBlockState()
                    .setValue(net.minecraft.world.level.block.WallSignBlock.FACING, Direction.SOUTH), 3);
            BlockPos hangWall = new BlockPos(x + 1, Y + 3, z);
            level.setBlock(hangWall, block(pre[i] + "gloamwood_wall_hanging_sign").defaultBlockState()
                    .setValue(net.minecraft.world.level.block.WallHangingSignBlock.FACING, Direction.SOUTH), 3);
            BlockPos stand = new BlockPos(x, Y, z + 3);
            level.setBlock(stand, block(pre[i] + "gloamwood_sign").defaultBlockState(), 3);
            BlockPos beam = new BlockPos(x + 1, Y + 3, z + 3);
            level.setBlock(beam, block(pre[i] + "stripped_gloamwood_log").defaultBlockState()
                    .setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.X), 3);
            BlockPos hang = new BlockPos(x + 1, Y + 2, z + 3);
            level.setBlock(hang, block(pre[i] + "gloamwood_hanging_sign").defaultBlockState(), 3);
            for (BlockPos p : new BlockPos[]{wall, hangWall, stand, hang}) {
                if (level.getBlockEntity(p) instanceof net.minecraft.world.level.block.entity.SignBlockEntity sign) {
                    sign.setText(net.minecraft.world.level.block.entity.SignText.EMPTY.asMutable()
                            .setLine(1, net.minecraft.network.chat.Component.literal(word[i])).asImmutable(),
                            net.minecraft.world.level.block.entity.SignTextSlot.FRONT);
                }
            }
        }
        for (var p : level.getServer().getPlayerList().getPlayers()) {
            p.connection.teleport(62.5, Y + 1.5, z + 9.5, 180F, 12F);
        }
        stagesReady = true;
    }
}
