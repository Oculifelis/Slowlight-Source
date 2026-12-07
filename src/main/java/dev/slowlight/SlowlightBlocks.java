package dev.slowlight;

import dev.slowlight.block.DuskbloomCropBlock;
import dev.slowlight.block.GloamWeathering;
import dev.slowlight.block.EmberKilnBlock;
import dev.slowlight.block.KeepsakeUrnBlock;
import dev.slowlight.block.SandglassBlock;
import dev.slowlight.block.SundialBlock;
import dev.slowlight.block.GloamwoodSaplingBlock;
import dev.slowlight.block.LanternfruitBlock;
import dev.slowlight.block.LongKilnBlock;
import dev.slowlight.block.PatientKilnBlock;
import dev.slowlight.block.SlowlightLanternBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TintedParticleLeavesBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Blocks now carry their id in their properties, so every one goes through registerBlock with a properties supplier. */
public final class SlowlightBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Slowlight.MOD_ID);

    public static final DeferredBlock<Block> PATIENT_KILN = BLOCKS.registerBlock("patient_kiln", PatientKilnBlock::new,
            () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_WHITE)
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.DEEPSLATE_TILES)
                    .requiresCorrectToolForDrops());

    public static final DeferredBlock<Block> LONG_KILN = BLOCKS.registerBlock("long_kiln", LongKilnBlock::new,
            () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_WHITE)
                    .strength(2.5F, 6.0F)
                    .sound(SoundType.DEEPSLATE_TILES)
                    .requiresCorrectToolForDrops());

    public static final DeferredBlock<Block> SLOWLIGHT_LANTERN = BLOCKS.registerBlock("slowlight_lantern", SlowlightLanternBlock::new,
            () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_BLUE)
                    .strength(0.4F)
                    .sound(SoundType.AMETHYST)
                    .lightLevel(state -> state.getValue(SlowlightLanternBlock.LIT) ? 15 : 7)
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)
                    .randomTicks());

    // The Duskbloom, a night crop the sniffer digs up seeds for. It grows only after dark; ripe, it glows faintly.
    public static final DeferredBlock<Block> DUSKBLOOM_CROP = BLOCKS.registerBlock("duskbloom_crop", DuskbloomCropBlock::new,
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT)
                    // Wheat's map colour now reads wheat's own age property, which this crop does not have.
                    .mapColor(MapColor.PLANT)
                    .lightLevel(state -> state.getValue(DuskbloomCropBlock.AGE) == DuskbloomCropBlock.MAX_AGE
                            ? DuskbloomCropBlock.GLOW : 0));

    // ---- branch rest: Sandglass, Keepsake Urn, Ember Kiln (begin) ----

    // An hourglass of copper and glass that measures days; its shard sand glows faintly.
    public static final DeferredBlock<Block> SANDGLASS = BLOCKS.registerBlock("sandglass", SandglassBlock::new,
            () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(1.5F, 6.0F)
                    .sound(SoundType.COPPER)
                    .lightLevel(state -> state.getValue(SandglassBlock.RUNNING) ? 4 : 1)
                    .noOcclusion()
                    .requiresCorrectToolForDrops());

    // A terracotta urn, nine slots, sealed with wax for days at a time.
    public static final DeferredBlock<Block> KEEPSAKE_URN = BLOCKS.registerBlock("keepsake_urn", KeepsakeUrnBlock::new,
            () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_ORANGE)
                    .strength(1.25F, 4.2F)
                    .sound(SoundType.DECORATED_POT)
                    .noOcclusion()
                    .requiresCorrectToolForDrops());

    // The Patient Kiln in blackstone: works only in the Nether, at half the wait.
    public static final DeferredBlock<Block> EMBER_KILN = BLOCKS.registerBlock("ember_kiln", EmberKilnBlock::new,
            () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(2.5F, 6.0F)
                    .sound(SoundType.POLISHED_DEEPSLATE)
                    .lightLevel(state -> state.getValue(EmberKilnBlock.WORKING) ? 6 : 0)
                    .requiresCorrectToolForDrops());

    // A smooth stone dial with a copper gnomon; a comparator reads the sun's hour off it.
    public static final DeferredBlock<Block> SUNDIAL = BLOCKS.registerBlock("sundial", SundialBlock::new,
            () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(1.5F, 6.0F)
                    .sound(SoundType.STONE)
                    .noOcclusion()
                    .requiresCorrectToolForDrops());

    // ---- branch rest (end) ----
    // Gloamwood, the sniffer's tree, and its whole wood set. Each block copies its oak twin; only the colours differ.
    private static final MapColor BARK = MapColor.COLOR_LIGHT_GRAY;
    private static final MapColor WOOD = MapColor.TERRACOTTA_LIGHT_BLUE;

    public static final DeferredBlock<Block> STRIPPED_GLOAMWOOD_LOG = BLOCKS.registerBlock("stripped_gloamwood_log",
            p -> new GloamWeathering.Log(WeatheringCopper.WeatherState.UNAFFECTED, null, p), () -> BlockBehaviour.Properties.ofFullCopy(Blocks.STRIPPED_OAK_LOG).mapColor(WOOD));
    public static final DeferredBlock<Block> STRIPPED_GLOAMWOOD_WOOD = BLOCKS.registerBlock("stripped_gloamwood_wood",
            p -> new GloamWeathering.Log(WeatheringCopper.WeatherState.UNAFFECTED, null, p), () -> BlockBehaviour.Properties.ofFullCopy(Blocks.STRIPPED_OAK_WOOD).mapColor(WOOD));
    public static final DeferredBlock<Block> GLOAMWOOD_LOG = BLOCKS.registerBlock("gloamwood_log",
            p -> new GloamWeathering.Log(WeatheringCopper.WeatherState.UNAFFECTED, STRIPPED_GLOAMWOOD_LOG, p),
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LOG).mapColor(state -> BARK));
    public static final DeferredBlock<Block> GLOAMWOOD_WOOD = BLOCKS.registerBlock("gloamwood_wood",
            p -> new GloamWeathering.Log(WeatheringCopper.WeatherState.UNAFFECTED, STRIPPED_GLOAMWOOD_WOOD, p),
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_WOOD).mapColor(BARK));
    // From the logs down these are the first of the weathering steps (SlowlightWeathering has the rest): out in the
    // open they silver like copper.
    public static final DeferredBlock<Block> GLOAMWOOD_PLANKS = BLOCKS.registerBlock("gloamwood_planks",
            p -> new GloamWeathering.Planks(WeatheringCopper.WeatherState.UNAFFECTED, p),
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS).mapColor(WOOD));
    public static final DeferredBlock<Block> GLOAMWOOD_STAIRS = BLOCKS.registerBlock("gloamwood_stairs",
            p -> new GloamWeathering.Stairs(WeatheringCopper.WeatherState.UNAFFECTED, GLOAMWOOD_PLANKS.get().defaultBlockState(), p),
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_STAIRS).mapColor(WOOD));
    public static final DeferredBlock<Block> GLOAMWOOD_SLAB = BLOCKS.registerBlock("gloamwood_slab",
            p -> new GloamWeathering.Slab(WeatheringCopper.WeatherState.UNAFFECTED, p),
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SLAB).mapColor(WOOD));
    public static final DeferredBlock<Block> GLOAMWOOD_FENCE = BLOCKS.registerBlock("gloamwood_fence",
            p -> new GloamWeathering.Fence(WeatheringCopper.WeatherState.UNAFFECTED, p), () -> BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_FENCE).mapColor(WOOD));
    public static final DeferredBlock<Block> GLOAMWOOD_FENCE_GATE = BLOCKS.registerBlock("gloamwood_fence_gate",
            p -> new GloamWeathering.Gate(WeatheringCopper.WeatherState.UNAFFECTED, Gloamwood.WOOD, p),
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_FENCE_GATE).mapColor(WOOD));
    public static final DeferredBlock<Block> GLOAMWOOD_DOOR = BLOCKS.registerBlock("gloamwood_door",
            p -> new GloamWeathering.Door(WeatheringCopper.WeatherState.UNAFFECTED, Gloamwood.SET, p), () -> BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_DOOR).mapColor(WOOD));
    public static final DeferredBlock<Block> GLOAMWOOD_TRAPDOOR = BLOCKS.registerBlock("gloamwood_trapdoor",
            p -> new GloamWeathering.TrapDoor(WeatheringCopper.WeatherState.UNAFFECTED, Gloamwood.SET, p), () -> BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_TRAPDOOR).mapColor(WOOD));
    // 1 tick held: a 1-tick redstone pulse, and it takes the next click straight away (oak holds 30).
    public static final DeferredBlock<Block> GLOAMWOOD_BUTTON = BLOCKS.registerBlock("gloamwood_button",
            p -> new GloamWeathering.Button(WeatheringCopper.WeatherState.UNAFFECTED, Gloamwood.SET, 1, p), () -> BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_BUTTON));
    public static final DeferredBlock<Block> GLOAMWOOD_PRESSURE_PLATE = BLOCKS.registerBlock("gloamwood_pressure_plate",
            p -> new GloamWeathering.Plate(WeatheringCopper.WeatherState.UNAFFECTED, Gloamwood.SET, p),
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PRESSURE_PLATE).mapColor(WOOD));
    public static final DeferredBlock<Block> GLOAMWOOD_SIGN = BLOCKS.registerBlock("gloamwood_sign",
            p -> new GloamWeathering.Sign(WeatheringCopper.WeatherState.UNAFFECTED, Gloamwood.WOOD, p), () -> BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SIGN).mapColor(WOOD));
    // The oak wall signs drop, and are named as, the oak standing sign; these point at the Gloamwood one instead.
    public static final DeferredBlock<Block> GLOAMWOOD_WALL_SIGN = BLOCKS.registerBlock("gloamwood_wall_sign",
            p -> new GloamWeathering.WallSign(WeatheringCopper.WeatherState.UNAFFECTED, Gloamwood.WOOD, p),
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_WALL_SIGN).mapColor(WOOD)
                    .overrideLootTable(GLOAMWOOD_SIGN.get().getLootTable())
                    .overrideDescription(GLOAMWOOD_SIGN.get().getDescriptionId()));
    public static final DeferredBlock<Block> GLOAMWOOD_HANGING_SIGN = BLOCKS.registerBlock("gloamwood_hanging_sign",
            p -> new GloamWeathering.HangingSign(WeatheringCopper.WeatherState.UNAFFECTED, Gloamwood.WOOD, p),
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_HANGING_SIGN).mapColor(WOOD));
    public static final DeferredBlock<Block> GLOAMWOOD_WALL_HANGING_SIGN = BLOCKS.registerBlock("gloamwood_wall_hanging_sign",
            p -> new GloamWeathering.WallHangingSign(WeatheringCopper.WeatherState.UNAFFECTED, Gloamwood.WOOD, p),
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_WALL_HANGING_SIGN).mapColor(WOOD)
                    .overrideLootTable(GLOAMWOOD_HANGING_SIGN.get().getLootTable())
                    .overrideDescription(GLOAMWOOD_HANGING_SIGN.get().getDescriptionId()));
    public static final DeferredBlock<Block> GLOAMWOOD_LEAVES = BLOCKS.registerBlock("gloamwood_leaves",
            p -> new TintedParticleLeavesBlock(0.01F, p),
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES).mapColor(MapColor.COLOR_BLUE));
    public static final DeferredBlock<Block> GLOAMWOOD_SAPLING = BLOCKS.registerBlock("gloamwood_sapling",
            GloamwoodSaplingBlock::new,
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING).mapColor(MapColor.COLOR_BLUE));
    public static final DeferredBlock<Block> POTTED_GLOAMWOOD_SAPLING = BLOCKS.registerBlock("potted_gloamwood_sapling",
            p -> new FlowerPotBlock(() -> (FlowerPotBlock) Blocks.FLOWER_POT, GLOAMWOOD_SAPLING, p),
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.POTTED_OAK_SAPLING));

    // Gloamwood's fruit, hanging under its leaves, and the lamp its peel makes.
    public static final DeferredBlock<Block> LANTERNFRUIT = BLOCKS.registerBlock("hanging_lanternfruit",
            LanternfruitBlock::new,
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.COCOA)
                    .mapColor(MapColor.COLOR_YELLOW)
                    .lightLevel(state -> state.getValue(LanternfruitBlock.AGE) == LanternfruitBlock.MAX_AGE
                            ? LanternfruitBlock.GLOW : 0));
    public static final DeferredBlock<Block> LANTERNFRUIT_LAMP = BLOCKS.registerBlock("lanternfruit_lamp",
            Block::new,
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.SHROOMLIGHT)
                    .mapColor(MapColor.COLOR_YELLOW)
                    .lightLevel(state -> 12));

    private SlowlightBlocks() {
    }
}
