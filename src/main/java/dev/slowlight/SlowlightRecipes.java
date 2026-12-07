package dev.slowlight;

import dev.slowlight.recipe.AgeingRecipe;
import java.util.Collection;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class SlowlightRecipes {
    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, Slowlight.MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, Slowlight.MOD_ID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<AgeingRecipe>> AGEING_TYPE =
            RECIPE_TYPES.register("ageing", id -> RecipeType.simple(id));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<AgeingRecipe>> AGEING_SERIALIZER =
            RECIPE_SERIALIZERS.register("ageing", () -> AgeingRecipe.SERIALIZER);

    /**
     * The ageing recipes as the client last received them ({@link Slowlight} sends them with every datapack sync,
     * since clients no longer get all recipes). The server reads its own recipe manager instead.
     */
    private static volatile RecipeMap clientRecipes = RecipeMap.EMPTY;

    public static void setClientRecipes(RecipeMap map) {
        clientRecipes = map;
    }

    /** Every ageing recipe this side of the game knows about. */
    public static Collection<RecipeHolder<AgeingRecipe>> all(Level level) {
        return map(level).byType(AGEING_TYPE.get());
    }

    /** Every Waystone transit recipe this side of the game knows about (for JEI). */
    public static Collection<RecipeHolder<dev.slowlight.recipe.TransitRecipe>> transits(Level level) {
        return map(level).byType(SlowlightWays.TRANSIT_TYPE.get());
    }

    /** The ageing recipes that take this input in this level, in the recipe manager's order. */
    public static List<RecipeHolder<AgeingRecipe>> matching(Level level, SingleRecipeInput input) {
        return map(level).getRecipesFor(AGEING_TYPE.get(), input, level).toList();
    }

    private static RecipeMap map(Level level) {
        return level instanceof ServerLevel server ? server.recipeAccess().recipeMap() : clientRecipes;
    }

    private SlowlightRecipes() {
    }
}
