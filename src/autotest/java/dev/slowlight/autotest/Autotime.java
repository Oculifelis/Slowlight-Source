package dev.slowlight.autotest;

import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;

/** 26.x moved the day clock into the server's clock manager and keys recipes by ResourceKey; these keep the checks short. */
final class Autotime {
    private Autotime() {
    }

    /** What Level#setDayTime used to do: set the clock this dimension follows, then let the sky catch up. */
    static void set(Level level, long ticks) {
        if (level instanceof ServerLevel server) {
            server.dimensionType().defaultClock().ifPresent(clock -> server.getServer().clockManager().setTotalTicks(clock, ticks));
            server.updateSkyBrightness();
        }
    }

    static Optional<RecipeHolder<?>> recipe(MinecraftServer server, Identifier id) {
        return server.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, id));
    }

    static Optional<RecipeHolder<?>> recipe(Level level, Identifier id) {
        return recipe(level.getServer(), id);
    }
}
