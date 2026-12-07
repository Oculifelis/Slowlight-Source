package dev.slowlight.autotest;

import dev.slowlight.recipe.AgeingRecipe;
import dev.slowlight.recipe.TransitRecipe;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;

import static dev.slowlight.autotest.ServerChecks.check;

/**
 * A datapack can change shipped data. The test mod sorts before Slowlight (Forge 1.20.1 reads the first mod that has a file), so its data acts as a pack on top:
 * kiln podzol takes 9 days instead of 4, light blue glass sent to the Nether arrives as 2 soul sand, and a Gloamwood
 * slab weathers into smooth stone slab. Every other test still sees the shipped values.
 */
final class OverrideChecks {
    private OverrideChecks() {}

    static void run(MinecraftServer server) {
        Recipe<?> r = server.getRecipeManager().byKey(new ResourceLocation("slowlight", "ageing/podzol")).orElse(null);
        check("data.override.ageing_days", r instanceof AgeingRecipe a && a.days() == 9,
                "podzol " + (r instanceof AgeingRecipe a ? a.days() + " days (shipped 4)" : "missing"));
        r = server.getRecipeManager().byKey(new ResourceLocation("slowlight", "transit/soul_mosaic_glass")).orElse(null);
        check("data.override.transit_result", r instanceof TransitRecipe t && t.result().is(Items.SOUL_SAND) && t.result().getCount() == 2,
                "light blue glass to the Nether gives " + (r instanceof TransitRecipe t ? t.result() : "nothing"));
        Block slab = block("gloamwood_slab"), next = dev.slowlight.SlowlightWeathering.next(slab.defaultBlockState()).map(s -> s.getBlock()).orElse(null);
        check("data.override.weathering", next == Blocks.SMOOTH_STONE_SLAB, "gloamwood_slab weathers to " + next);
    }

    private static Block block(String path) {
        return BuiltInRegistries.BLOCK.get(new ResourceLocation("slowlight", path));
    }
}
