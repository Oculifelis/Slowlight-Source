package dev.slowlight;

import com.google.common.base.Suppliers;
import com.google.common.collect.BiMap;
import com.google.common.collect.ImmutableBiMap;
import dev.slowlight.block.GloamWeathering;
import dev.slowlight.block.StrippableLogBlock;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.HangingSignItem;
import net.minecraft.world.item.SignItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WeatheringCopper.WeatherState;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Weathered Gloamwood: planks, stairs and slabs left out under the sky go Faded, then Weathered, then Silvered, as
 * copper goes Exposed, Weathered, Oxidized, and so do every plank pattern and the fence, gate, door, trapdoor, button
 * and pressure plate, the logs, wood and signs. Each step also comes Waxed, which stops it where it is. Signs have no
 * waxed blocks: vanilla's honeycomb already waxes a sign, and that also stops it ageing.
 *
 * <p>1.20.1: NeoForge keeps the steps and the waxing in data maps (oxidizables, waxables). Forge 47 has neither, and
 * vanilla's copper tables are fixed, so the same pairs are read from data/slowlight/weathering/ by {@link WeatheringData}
 * (built-in copies stand in until data loads). The blocks read
 * the steps for their ageing (GloamWeathering); a honeycomb (right-click event) and an axe (Forge's tool-modification
 * event, so it scrapes with the axe's own sound and particles) read both.
 */
public final class SlowlightWeathering {
    /** The steps after plain Gloamwood, with the colour each shows on a map. */
    public static final List<String> PHASES = List.of("faded", "weathered", "silvered");
    private static final List<WeatherState> AGES = List.of(WeatherState.EXPOSED, WeatherState.WEATHERED, WeatherState.OXIDIZED);
    private static final List<MapColor> COLOURS = List.of(MapColor.COLOR_LIGHT_BLUE, MapColor.CLAY, MapColor.WOOL);
    /** Every weathering block's name after "gloamwood_": planks, stairs, slab, the patterns and the rest of the set. */
    private static final List<String> SHAPES = shapes();

    private static List<String> shapes() {
        List<String> out = new ArrayList<>(List.of("planks", "stairs", "slab"));
        for (String v : SlowlightDecor.PLANK_VARIANTS) {
            for (String s : List.of("", "_stairs", "_slab")) {
                out.add("planks_" + v + s);
            }
        }
        out.addAll(List.of("fence", "fence_gate", "door", "trapdoor", "button", "pressure_plate"));
        return List.copyOf(out);
    }

    public static final List<RegistryObject<? extends BlockItem>> BLOCK_ITEMS = new ArrayList<>();
    private static final List<RegistryObject<Block>> FLAMMABLE = new ArrayList<>();
    private static final List<RegistryObject<Block>> LOGS = new ArrayList<>();
    /** Each step's wood type, for its sign textures. */
    public static final List<WoodType> WOODS = new ArrayList<>();
    /** The stepped standing and wall signs, then the hanging ones, for the sign block entities. */
    public static final List<RegistryObject<Block>> SIGNS = new ArrayList<>();
    public static final List<RegistryObject<Block>> HANGING_SIGNS = new ArrayList<>();

    static {
        for (int i = 0; i < PHASES.size(); i++) {
            WeatherState age = AGES.get(i);
            BlockBehaviour.Properties props = BlockBehaviour.Properties.copy(Blocks.OAK_PLANKS).mapColor(COLOURS.get(i));
            String p = PHASES.get(i) + "_gloamwood";
            RegistryObject<Block> planks = add(SlowlightBlocks.BLOCKS.register(p + "_planks", () -> new GloamWeathering.Planks(age, props)));
            add(SlowlightBlocks.BLOCKS.register(p + "_stairs", () -> new GloamWeathering.Stairs(age, planks.get().defaultBlockState(), props)));
            add(SlowlightBlocks.BLOCKS.register(p + "_slab", () -> new GloamWeathering.Slab(age, props)));
        }
        // Waxed: the same four looks, held. Plain Gloamwood waxed too, for builders who want it never to change.
        for (int i = 0; i <= PHASES.size(); i++) {
            String p = "waxed_" + (i == 0 ? "" : PHASES.get(i - 1) + "_") + "gloamwood";
            BlockBehaviour.Properties props = BlockBehaviour.Properties.copy(Blocks.OAK_PLANKS)
                    .mapColor(i == 0 ? MapColor.TERRACOTTA_LIGHT_BLUE : COLOURS.get(i - 1));
            RegistryObject<Block> planks = add(SlowlightBlocks.BLOCKS.register(p + "_planks", () -> new Block(props)));
            add(SlowlightBlocks.BLOCKS.register(p + "_stairs", () -> new StairBlock(() -> planks.get().defaultBlockState(), props)));
            add(SlowlightBlocks.BLOCKS.register(p + "_slab", () -> new SlabBlock(props)));
        }
        for (int i = 0; i <= PHASES.size(); i++) {
            for (boolean waxed : new boolean[] {false, true}) {
                if (i == 0 && !waxed) {
                    continue; // plain Gloamwood's own are in SlowlightBlocks and SlowlightDecor
                }
                WeatherState age = i == 0 ? WeatherState.UNAFFECTED : AGES.get(i - 1);
                MapColor colour = i == 0 ? MapColor.TERRACOTTA_LIGHT_BLUE : COLOURS.get(i - 1);
                String p = (waxed ? "waxed_" : "") + (i == 0 ? "" : PHASES.get(i - 1) + "_") + "gloamwood";
                family(p, age, colour, waxed);
            }
        }
    }

    // Logs and wood. An axe strips a log to the same step's stripped log, waxed or not.
    static {
        for (int i = 0; i <= PHASES.size(); i++) {
            for (boolean waxed : new boolean[] {false, true}) {
                if (i == 0 && !waxed) {
                    continue; // plain Gloamwood's are in SlowlightBlocks
                }
                WeatherState age = i == 0 ? WeatherState.UNAFFECTED : AGES.get(i - 1);
                MapColor colour = i == 0 ? MapColor.TERRACOTTA_LIGHT_BLUE : COLOURS.get(i - 1);
                String w = waxed ? "waxed_" : "";
                String p = i == 0 ? "" : PHASES.get(i - 1) + "_";
                RegistryObject<Block> strippedLog = log(w + p + "stripped_gloamwood_log", age, waxed, null,
                        BlockBehaviour.Properties.copy(Blocks.STRIPPED_OAK_LOG).mapColor(colour));
                RegistryObject<Block> strippedWood = log(w + p + "stripped_gloamwood_wood", age, waxed, null,
                        BlockBehaviour.Properties.copy(Blocks.STRIPPED_OAK_WOOD).mapColor(colour));
                log(w + p + "gloamwood_log", age, waxed, strippedLog, BlockBehaviour.Properties.copy(Blocks.OAK_LOG).mapColor(colour));
                log(w + p + "gloamwood_wood", age, waxed, strippedWood, BlockBehaviour.Properties.copy(Blocks.OAK_WOOD).mapColor(colour));
            }
        }
    }

    // Signs, one set per step, each step its own wood type so it gets its own sign textures.
    static {
        for (int i = 0; i < PHASES.size(); i++) {
            WeatherState age = AGES.get(i);
            MapColor colour = COLOURS.get(i);
            String p = PHASES.get(i) + "_gloamwood";
            WoodType wood = WoodType.register(new WoodType(Slowlight.MOD_ID + ":" + p, Gloamwood.SET));
            WOODS.add(wood);
            RegistryObject<Block> sign = SlowlightBlocks.BLOCKS.register(p + "_sign", () -> new GloamWeathering.Sign(age, wood,
                    BlockBehaviour.Properties.copy(Blocks.OAK_SIGN).mapColor(colour)));
            RegistryObject<Block> wallSign = SlowlightBlocks.BLOCKS.register(p + "_wall_sign", () -> new GloamWeathering.WallSign(age,
                    wood, BlockBehaviour.Properties.copy(Blocks.OAK_WALL_SIGN).mapColor(colour).dropsLike(sign.get())));
            RegistryObject<Block> hanging = SlowlightBlocks.BLOCKS.register(p + "_hanging_sign", () -> new GloamWeathering.HangingSign(age,
                    wood, BlockBehaviour.Properties.copy(Blocks.OAK_HANGING_SIGN).mapColor(colour)));
            RegistryObject<Block> wallHanging = SlowlightBlocks.BLOCKS.register(p + "_wall_hanging_sign",
                    () -> new GloamWeathering.WallHangingSign(age, wood, BlockBehaviour.Properties.copy(Blocks.OAK_WALL_HANGING_SIGN)
                            .mapColor(colour).dropsLike(hanging.get())));
            SIGNS.add(sign);
            SIGNS.add(wallSign);
            HANGING_SIGNS.add(hanging);
            HANGING_SIGNS.add(wallHanging);
            BLOCK_ITEMS.add(SlowlightItems.ITEMS.<BlockItem>register(p + "_sign",
                    () -> new SignItem(new Item.Properties().stacksTo(16), sign.get(), wallSign.get())));
            BLOCK_ITEMS.add(SlowlightItems.ITEMS.<BlockItem>register(p + "_hanging_sign",
                    () -> new HangingSignItem(hanging.get(), wallHanging.get(), new Item.Properties().stacksTo(16))));
        }
    }

    /** A log, wood or stripped one; waxed ones are plain logs that still strip. */
    private static RegistryObject<Block> log(String id, WeatherState age, boolean waxed, Supplier<? extends Block> stripped,
                                             BlockBehaviour.Properties props) {
        RegistryObject<Block> block = SlowlightBlocks.BLOCKS.register(id, () -> waxed
                ? (stripped == null ? new RotatedPillarBlock(props) : new StrippableLogBlock(stripped, props))
                : new GloamWeathering.Log(age, stripped, props));
        item(block);
        LOGS.add(block);
        return block;
    }

    /** One step of the rest of the set: the plank patterns, then the fence, gate, door, trapdoor, button and plate. */
    private static void family(String p, WeatherState age, MapColor colour, boolean waxed) {
        BlockBehaviour.Properties props = BlockBehaviour.Properties.copy(Blocks.OAK_PLANKS).mapColor(colour);
        for (String v : SlowlightDecor.PLANK_VARIANTS) {
            String n = p + "_planks_" + v;
            RegistryObject<Block> planks = add(SlowlightBlocks.BLOCKS.register(n,
                    () -> waxed ? new Block(props) : new GloamWeathering.Planks(age, props)));
            add(SlowlightBlocks.BLOCKS.register(n + "_stairs", () -> waxed
                    ? new StairBlock(() -> planks.get().defaultBlockState(), props)
                    : new GloamWeathering.Stairs(age, planks.get().defaultBlockState(), props)));
            add(SlowlightBlocks.BLOCKS.register(n + "_slab", () -> waxed ? new SlabBlock(props) : new GloamWeathering.Slab(age, props)));
        }
        BlockBehaviour.Properties fence = BlockBehaviour.Properties.copy(Blocks.OAK_FENCE).mapColor(colour);
        add(SlowlightBlocks.BLOCKS.register(p + "_fence", () -> waxed ? new FenceBlock(fence) : new GloamWeathering.Fence(age, fence)));
        BlockBehaviour.Properties gate = BlockBehaviour.Properties.copy(Blocks.OAK_FENCE_GATE).mapColor(colour);
        add(SlowlightBlocks.BLOCKS.register(p + "_fence_gate",
                () -> waxed ? new FenceGateBlock(gate, Gloamwood.WOOD) : new GloamWeathering.Gate(age, gate, Gloamwood.WOOD)));
        // Doors, trapdoors, buttons and plates do not burn, as oak's do not.
        BlockBehaviour.Properties door = BlockBehaviour.Properties.copy(Blocks.OAK_DOOR).mapColor(colour);
        RegistryObject<Block> d = SlowlightBlocks.BLOCKS.register(p + "_door",
                () -> waxed ? new GloamWeathering.GloamDoor(door, Gloamwood.SET) : new GloamWeathering.Door(age, door, Gloamwood.SET));
        BLOCK_ITEMS.add(SlowlightItems.ITEMS.register(p + "_door", () -> new DoubleHighBlockItem(d.get(), new Item.Properties())));
        BlockBehaviour.Properties trapdoor = BlockBehaviour.Properties.copy(Blocks.OAK_TRAPDOOR).mapColor(colour);
        item(SlowlightBlocks.BLOCKS.register(p + "_trapdoor",
                () -> waxed ? new TrapDoorBlock(trapdoor, Gloamwood.SET) : new GloamWeathering.TrapDoor(age, trapdoor, Gloamwood.SET)));
        // Held 1 tick, as the plain Gloamwood button is.
        BlockBehaviour.Properties button = BlockBehaviour.Properties.copy(Blocks.OAK_BUTTON);
        item(SlowlightBlocks.BLOCKS.register(p + "_button",
                () -> waxed ? new ButtonBlock(button, Gloamwood.SET, 1, true) : new GloamWeathering.Button(age, button, Gloamwood.SET, 1)));
        BlockBehaviour.Properties plate = BlockBehaviour.Properties.copy(Blocks.OAK_PRESSURE_PLATE).mapColor(colour);
        item(SlowlightBlocks.BLOCKS.register(p + "_pressure_plate", () -> waxed
                ? new PressurePlateBlock(PressurePlateBlock.Sensitivity.EVERYTHING, plate, Gloamwood.SET)
                : new GloamWeathering.Plate(age, plate, Gloamwood.SET)));
    }

    private static final List<String> LOG_NAMES = List.of("gloamwood_log", "gloamwood_wood", "stripped_gloamwood_log",
            "stripped_gloamwood_wood");
    private static final List<String> SIGN_SHAPES = List.of("sign", "wall_sign", "hanging_sign", "wall_hanging_sign");

    /** Built-in steps, the same pairs as data/slowlight/weathering/oxidizables.json; used until data loads. */
    private static final Supplier<BiMap<Block, Block>> DEFAULT_NEXT = Suppliers.memoize(() -> {
        ImmutableBiMap.Builder<Block, Block> b = ImmutableBiMap.builder();
        List<String> steps = List.of("", "faded_", "weathered_", "silvered_");
        for (int i = 0; i + 1 < steps.size(); i++) {
            for (String shape : SHAPES) {
                b.put(block(steps.get(i) + "gloamwood_" + shape), block(steps.get(i + 1) + "gloamwood_" + shape));
            }
            for (String name : LOG_NAMES) {
                b.put(block(steps.get(i) + name), block(steps.get(i + 1) + name));
            }
            for (String shape : SIGN_SHAPES) {
                b.put(block(steps.get(i) + "gloamwood_" + shape), block(steps.get(i + 1) + "gloamwood_" + shape));
            }
        }
        return b.build();
    });
    /** Built-in waxing, the same pairs as data/slowlight/weathering/waxables.json; used until data loads. */
    private static final Supplier<BiMap<Block, Block>> DEFAULT_WAXED = Suppliers.memoize(() -> {
        ImmutableBiMap.Builder<Block, Block> b = ImmutableBiMap.builder();
        for (String step : List.of("", "faded_", "weathered_", "silvered_")) {
            for (String shape : SHAPES) {
                b.put(block(step + "gloamwood_" + shape), block("waxed_" + step + "gloamwood_" + shape));
            }
            for (String name : LOG_NAMES) {
                b.put(block(step + name), block("waxed_" + step + name));
            }
        }
        return b.build();
    });

    private static volatile BiMap<Block, Block> loadedNext, loadedWaxed;

    /** The pairs from data (WeatheringData), replacing the built-in ones until the next data load. */
    static void setPairs(BiMap<Block, Block> next, BiMap<Block, Block> waxed) {
        loadedNext = ImmutableBiMap.copyOf(next);
        loadedWaxed = ImmutableBiMap.copyOf(waxed);
    }

    public static BiMap<Block, Block> nextPairs() {
        BiMap<Block, Block> m = loadedNext;
        return m != null ? m : DEFAULT_NEXT.get();
    }

    public static BiMap<Block, Block> waxedPairs() {
        BiMap<Block, Block> m = loadedWaxed;
        return m != null ? m : DEFAULT_WAXED.get();
    }

    private static Block block(String name) {
        Block b = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(Slowlight.MOD_ID, name));
        if (b == null || b == Blocks.AIR) {
            throw new IllegalStateException("no block slowlight:" + name);
        }
        return b;
    }

    private static Optional<BlockState> swap(BiMap<Block, Block> map, BlockState state) {
        Block to = map.get(state.getBlock());
        return to == null ? Optional.empty() : Optional.of(to.withPropertiesOf(state));
    }

    public static Optional<BlockState> next(BlockState state) {
        return swap(nextPairs(), state);
    }

    public static Optional<BlockState> previous(BlockState state) {
        return swap(nextPairs().inverse(), state);
    }

    public static Optional<BlockState> waxed(BlockState state) {
        return swap(waxedPairs(), state);
    }

    public static Optional<BlockState> unwaxed(BlockState state) {
        return swap(waxedPairs().inverse(), state);
    }

    private static RegistryObject<Block> add(RegistryObject<Block> block) {
        item(block);
        FLAMMABLE.add(block);
        return block;
    }

    private static RegistryObject<Block> item(RegistryObject<Block> block) {
        BLOCK_ITEMS.add(SlowlightItems.ITEMS.register(block.getId().getPath(), () -> new BlockItem(block.get(), new Item.Properties())));
        return block;
    }

    /** Burns like the planks they were. Called from Gloamwood.setup with its setFlammable. */
    static void setFlammable(java.util.function.BiConsumer<Block, int[]> flammable) {
        FLAMMABLE.forEach(b -> flammable.accept(b.get(), new int[] {5, 20}));
        LOGS.forEach(b -> flammable.accept(b.get(), new int[] {5, 5}));
    }

    static void fillTab(CreativeModeTab.Output output) {
        BLOCK_ITEMS.forEach(i -> output.accept(i.get()));
    }

    /** A honeycomb on any unwaxed step waxes it, as HoneycombItem#useOn does copper. */
    private static void honeycomb(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        if (!stack.is(Items.HONEYCOMB)) {
            return;
        }
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        Optional<BlockState> waxed = waxed(level.getBlockState(pos));
        if (waxed.isEmpty()) {
            return;
        }
        Player player = event.getEntity();
        if (player instanceof ServerPlayer sp) {
            CriteriaTriggers.ITEM_USED_ON_BLOCK.trigger(sp, pos, stack);
        }
        stack.shrink(1);
        level.setBlock(pos, waxed.get(), 11);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, waxed.get()));
        level.levelEvent(player, 3003, pos, 0);
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
    }

    /** An axe scrapes a step back, or takes the wax off; vanilla's AxeItem asks through this event. */
    private static void axe(BlockEvent.BlockToolModificationEvent event) {
        if (event.getToolAction() == ToolActions.AXE_SCRAPE) {
            previous(event.getState()).ifPresent(event::setFinalState);
        } else if (event.getToolAction() == ToolActions.AXE_WAX_OFF) {
            unwaxed(event.getState()).ifPresent(event::setFinalState);
        }
    }

    /** Loads the class, so everything above is registered before the registries close; hooks up the events. */
    static void init() {
        MinecraftForge.EVENT_BUS.addListener(SlowlightWeathering::honeycomb);
        MinecraftForge.EVENT_BUS.addListener(SlowlightWeathering::axe);
    }

    private SlowlightWeathering() {
    }
}
