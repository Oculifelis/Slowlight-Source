package dev.slowlight;

import dev.slowlight.recipe.AgeingRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class SlowlightRecipes {
    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, Slowlight.MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, Slowlight.MOD_ID);

    public static final RegistryObject<RecipeType<AgeingRecipe>> AGEING_TYPE =
            RECIPE_TYPES.register("ageing", () -> RecipeType.simple(new net.minecraft.resources.ResourceLocation(Slowlight.MOD_ID, "ageing")));

    public static final RegistryObject<AgeingRecipe.Serializer> AGEING_SERIALIZER =
            RECIPE_SERIALIZERS.register("ageing", () -> AgeingRecipe.Serializer.INSTANCE);

    private SlowlightRecipes() {
    }
}
