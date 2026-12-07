package dev.slowlight.autotest;

import dev.slowlight.SlowlightDecor;
import dev.slowlight.block.LapseBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.cubemob.SulfurCube;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.List;

import static dev.slowlight.autotest.ServerChecks.check;
import static dev.slowlight.autotest.ServerChecks.info;

/**
 * Play-test checks for the decor batch: the shard and plank variant sets, their stonecutter and Rechiseled data, the
 * bookshelf, the compat foods' conditions, and the Lapse Block's timing. ServerChecks starts it from setScene; it runs
 * its own ticks in a patch of ground at x 62..64, z 12, clear of the rest checks.
 */
@EventBusSubscriber(modid = "slowlight_autotest")
public final class DecorChecks {
    private static final int Y = -60;
    private static final BlockPos A = new BlockPos(62, Y, 12);
    private static final BlockPos B = A.east();
    private static final BlockPos C = B.east();
    private static final BlockPos POWER = A.north();

    private static int t = -1;
    // Sulfur cubes holding dirt (vanilla's regular), a Slowlight Shard block (drifting) and a Still Shard block (still),
    // hung in the air at x 56..60, z 16.
    private static final List<SulfurCube> CUBES = new java.util.ArrayList<>();
    private static final double[] CUBE_Y = new double[3];
    private static double stillX;

    private DecorChecks() {
    }

    static void start(MinecraftServer server, ServerLevel level) {
        t = 0;
        dataChecks(server);
        for (BlockPos p : List.of(A, B, C)) {
            level.setBlock(p, SlowlightDecor.LAPSE_BLOCK.get().defaultBlockState(), 3);
        }
        level.setBlock(POWER, Blocks.AIR.defaultBlockState(), 3);
        CUBES.clear();
        Item[] held = {Items.DIRT, SlowlightDecor.SLOWLIGHT_SHARD_BLOCK.get().asItem(), SlowlightDecor.STILL_SHARD_BLOCK.get().asItem()};
        for (int i = 0; i < 3; i++) {
            SulfurCube cube = EntityTypes.SULFUR_CUBE.create(level, EntitySpawnReason.COMMAND);
            cube.setSize(2, true);
            cube.snapTo(56.5 + 2 * i, Y + 30, 16.5, 0F, 0F);
            cube.setItemSlot(EquipmentSlot.BODY, new ItemStack(held[i]));
            level.addFreshEntity(cube);
            CUBES.add(cube);
        }
    }

    private static void cubeStep(ServerLevel level) {
        if (t == 3) {
            SulfurCube still = CUBES.get(2);
            check("sulfur.types_match", CUBES.get(1).matchingArchetypes(CUBES.get(1).getItemBySlot(EquipmentSlot.BODY)).size() == 1
                    && still.matchingArchetypes(still.getItemBySlot(EquipmentSlot.BODY)).size() == 1,
                    "a Slowlight Shard block and a Still Shard block each give a cube exactly one type; gravity "
                    + CUBES.get(1).getGravity() + " / " + still.getGravity());
            for (int i = 0; i < 3; i++) {
                CUBE_Y[i] = CUBES.get(i).getY();
            }
        } else if (t == 23) {
            double regular = CUBE_Y[0] - CUBES.get(0).getY(), drifting = CUBE_Y[1] - CUBES.get(1).getY(), still = CUBE_Y[2] - CUBES.get(2).getY();
            check("sulfur.drifting_falls_slowly", drifting > 0.3 && drifting < regular / 2,
                    "in 20 ticks a regular cube fell " + String.format("%.2f", regular) + ", a drifting one " + String.format("%.2f", drifting));
            check("sulfur.still_hangs", Math.abs(still) < 0.05, "a still cube moved " + String.format("%.3f", still) + " down in 20 ticks");
            SulfurCube cube = CUBES.get(2);
            stillX = cube.getX();
            cube.push(0.8, 0.0, 0.0);
            cube.hurtMarked = true;
        } else if (t == 63) {
            SulfurCube cube = CUBES.get(2);
            double moved = cube.getX() - stillX, speed = cube.getDeltaMovement().length();
            check("sulfur.still_stops_in_air", moved > 0.5 && speed < 0.02 && Math.abs(cube.getY() - CUBE_Y[2]) < 0.1,
                    "pushed sideways it went " + String.format("%.2f", moved) + " blocks and slowed to " + String.format("%.4f", speed)
                    + " at the same height (" + String.format("%.2f", cube.getY() - CUBE_Y[2]) + ")");
            CUBES.forEach(SulfurCube::discard);
        }
    }

    @SubscribeEvent
    static void tick(ServerTickEvent.Post event) {
        if (t < 0) {
            return;
        }
        try {
            step(event.getServer().overworld());
        } catch (Throwable e) {
            ServerChecks.LOG.error("SLTEST FAIL decor.exception :: decor step threw", e);
            t = -1;
        }
    }

    private static boolean lapsed(ServerLevel level, BlockPos p) {
        return level.getBlockState(p).getValue(LapseBlock.LAPSED);
    }

    private static void step(ServerLevel level) {
        t++;
        cubeStep(level);
        if (t == 5) {
            level.setBlock(POWER, Blocks.REDSTONE_BLOCK.defaultBlockState(), 3);
            check("lapse.lapses_on_power", lapsed(level, A) && !lapsed(level, B),
                    "powered A lapsed=" + lapsed(level, A) + ", B (not powered yet) lapsed=" + lapsed(level, B));
            check("lapse.no_collision", level.getBlockState(A).getCollisionShape(level, A, CollisionContext.empty()).isEmpty(),
                    "a lapsed block has no collision");
        } else if (t == 5 + 2 * LapseBlock.SPREAD_TICKS + 1) {
            check("lapse.spreads", lapsed(level, B) && lapsed(level, C),
                    "B lapsed=" + lapsed(level, B) + ", C lapsed=" + lapsed(level, C) + " " + (2 * LapseBlock.SPREAD_TICKS) + " ticks on");
        } else if (t == 5 + LapseBlock.LAPSE_TICKS + 1) {
            check("lapse.returns", !lapsed(level, A) && lapsed(level, C),
                    "after " + LapseBlock.LAPSE_TICKS + " ticks A back=" + !lapsed(level, A) + ", C (lapsed later) still out=" + lapsed(level, C));
        } else if (t == 5 + LapseBlock.LAPSE_TICKS + 20) {
            check("lapse.held_power_lapses_once", !lapsed(level, A) && !lapsed(level, B) && !lapsed(level, C),
                    "with the redstone block still there, all three stay back: " + lapsed(level, A) + lapsed(level, B) + lapsed(level, C));
            info("decor", "done");
            t = -1;
        }
    }

    private static void dataChecks(MinecraftServer server) {
        int expected = 2 * (1 + 3 * SlowlightDecor.GEM_VARIANTS.size()) + 3 * SlowlightDecor.PLANK_VARIANTS.size() + 2 + 1 + 1
                + SlowlightDecor.CHIPPED_SHELVES.size();
        check("decor.block_items", SlowlightDecor.BLOCK_ITEMS.size() == expected,
                SlowlightDecor.BLOCK_ITEMS.size() + " decor block items (expected " + expected + ")");
        for (String id : List.of("slowlight:slowlight_shard_block", "slowlight:still_shard_from_block", "slowlight:lapse_block",
                "slowlight:gloamwood_bookshelf", "slowlight:stonecutting/gloamwood_planks_wavy_from_gloamwood_planks",
                "slowlight:stonecutting/still_shard_block_grid_slab_from_still_shard_block_grid",
                "slowlight:stonecutting/slowlight_shard_cluster_from_slowlight_shard_block")) {
            check("decor.recipe." + id.substring(10), Autotime.recipe(server, Identifier.parse(id)).isPresent(), id);
        }
        // The compat foods' mods are not in the test, so their kiln recipes must be absent.
        check("decor.compat_foods_hidden", Autotime.recipe(server, Identifier.parse("slowlight:ageing/compat/aether/white_apple_cider")).isEmpty()
                && Autotime.recipe(server, Identifier.parse("slowlight:ageing/compat/twilightforest/torchberry_preserve")).isEmpty(),
                "Aether and Twilight Forest foods have no recipe without their mods");
        if (net.neoforged.fml.ModList.get().isLoaded("aerialhell")) {
            List<String> missing = new java.util.ArrayList<>();
            for (String id : List.of("aerial_berry_preserve", "ruby_aerial_berry_preserve", "volucite_aerial_berry_preserve", "vibrant_aerial_berry_preserve", "shadow_fruit_preserve", "candied_glowing_stick_fruit", "stellar_rock_sugar", "cured_phantom_meat", "cured_turtle_meat", "stellar_rusk", "shadow_fruit_preserve_from_dark_shadow_fruit", "leather_from_venomous_snake_skin", "leather_from_rotten_leather")) {
                if (Autotime.recipe(server, Identifier.parse("slowlight:ageing/compat/aerialhell/" + id)).isEmpty()) {
                    missing.add(id);
                }
            }
            check("decor.aerialhell_recipes", missing.isEmpty(), "Aerial Hell's kiln recipes load with it; missing " + missing);
            check("decor.aerialhell_pressable", new net.minecraft.world.item.ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("aerialhell:bellflower")))
                    .is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, Identifier.parse("slowlight:pressable"))), "aerialhell:bellflower goes in the Flower Press");
        }
        for (String set : List.of("slowlight_shard_block", "still_shard_block", "gloamwood_planks")) {
            check("decor.rechiseled." + set, server.getResourceManager().getResource(
                    Identifier.fromNamespaceAndPath("slowlight", "chiseling_recipes/" + set + ".json")).isPresent(),
                    "data/slowlight/chiseling_recipes/" + set + ".json ships");
        }
        Block shelf = SlowlightDecor.GLOAMWOOD_BOOKSHELF.get();
        check("decor.bookshelf_powers_enchanting", shelf.defaultBlockState().is(BlockTags.ENCHANTMENT_POWER_PROVIDER), "in #enchantment_power_provider");
        Block full = BuiltInRegistries.BLOCK.getValue(Identifier.parse("slowlight:full_gloamwood_bookshelf"));
        check("decor.chipped_shelves", full.defaultBlockState().is(BlockTags.ENCHANTMENT_POWER_PROVIDER)
                && full.defaultBlockState().is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK,
                        Identifier.parse("chipped:bookshelf")))
                && Autotime.recipe(server, Identifier.parse("slowlight:stonecutting/full_gloamwood_bookshelf_from_gloamwood_bookshelf")).isPresent(),
                "Gloamwood Chipped shelves: in #chipped:bookshelf and #enchantment_power_provider, stonecutter route");
        Block wavy = BuiltInRegistries.BLOCK.getValue(Identifier.parse("slowlight:gloamwood_planks_wavy"));
        check("decor.plank_variant_is_planks", wavy.defaultBlockState().is(BlockTags.PLANKS) && wavy.defaultBlockState().is(BlockTags.MINEABLE_WITH_AXE),
                "gloamwood_planks_wavy in #planks and #mineable/axe");
        Block grid = BuiltInRegistries.BLOCK.getValue(Identifier.parse("slowlight:still_shard_block_grid_stairs"));
        check("decor.gem_variant_tags", grid.defaultBlockState().is(BlockTags.STAIRS) && grid.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE),
                "still_shard_block_grid_stairs in #stairs and #mineable/pickaxe");
    }
}
