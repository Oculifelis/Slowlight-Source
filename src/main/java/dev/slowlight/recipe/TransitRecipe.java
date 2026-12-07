package dev.slowlight.recipe;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import dev.slowlight.SlowlightWays;
import java.util.Optional;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.crafting.CraftingHelper;

/**
 * What a thing becomes on its way between two Waystones.
 *
 * <p>{@code from} and {@code to} are dimension ids, or {@code "any"}. When several recipes fit an item, the one naming
 * more of the route wins: an exact from and to beats one exact end, which beats {@code any -> any}. Each item sent
 * becomes {@code result}'s count of the result, so a stack of 64 glass becomes 64 Starglass.
 *
 * <p>1.20.1: matched against a one-slot Container, and the JSON is read by hand. The result may name its item as
 * {@code "id"} (1.21.1 style) or {@code "item"}.
 *
 * @param days how long the trip takes; 0 keeps the stone's own pace (about a day, three across dimensions)
 */
public record TransitRecipe(ResourceLocation id, Ingredient ingredient, ItemStack result, String from, String to,
                            int days) implements Recipe<Container> {
    public static final String ANY = "any";

    /** How closely this recipe fits a trip; -1 when it does not. */
    public int fit(ResourceKey<Level> fromDim, ResourceKey<Level> toDim) {
        int a = end(from, fromDim);
        int b = end(to, toDim);
        return a < 0 || b < 0 ? -1 : a + b;
    }

    private static int end(String wanted, ResourceKey<Level> dim) {
        if (ANY.equals(wanted)) {
            return 0;
        }
        return dim.location().toString().equals(wanted) ? 1 : -1;
    }

    /** The best-fitting route for this item, if any. */
    public static Optional<TransitRecipe> find(RecipeManager recipes, ItemStack stack, Level level,
                                               ResourceKey<Level> fromDim, ResourceKey<Level> toDim) {
        TransitRecipe best = null;
        int bestFit = -1;
        for (TransitRecipe recipe : recipes.getRecipesFor(SlowlightWays.TRANSIT_TYPE.get(), new SimpleContainer(stack), level)) {
            int fit = recipe.fit(fromDim, toDim);
            if (fit > bestFit) {
                best = recipe;
                bestFit = fit;
            }
        }
        return Optional.ofNullable(best);
    }

    @Override
    public boolean matches(Container input, Level level) {
        return ingredient.test(input.getItem(0));
    }

    @Override
    public ItemStack assemble(Container input, RegistryAccess registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registries) {
        return result;
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> list = NonNullList.create();
        list.add(ingredient);
        return list;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SlowlightWays.TRANSIT_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return SlowlightWays.TRANSIT_TYPE.get();
    }

    public static class Serializer implements RecipeSerializer<TransitRecipe> {
        public static final Serializer INSTANCE = new Serializer();

        @Override
        public TransitRecipe fromJson(ResourceLocation id, JsonObject json) {
            Ingredient ingredient = Ingredient.fromJson(GsonHelper.getNonNull(json, "ingredient"), false);
            JsonObject res = GsonHelper.getAsJsonObject(json, "result").deepCopy();
            if (!res.has("item") && res.has("id")) {
                res.add("item", res.get("id"));
                res.remove("id");
            }
            ItemStack result = CraftingHelper.getItemStack(res, true, true);
            String from = GsonHelper.getAsString(json, "from", ANY);
            String to = GsonHelper.getAsString(json, "to", ANY);
            int days = GsonHelper.getAsInt(json, "days", 0);
            if (days < 0 || days > 365) {
                throw new JsonParseException("days must be 0..365, was " + days);
            }
            return new TransitRecipe(id, ingredient, result, from, to, days);
        }

        @Override
        public TransitRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            Ingredient ingredient = Ingredient.fromNetwork(buf);
            ItemStack result = buf.readItem();
            String from = buf.readUtf();
            String to = buf.readUtf();
            return new TransitRecipe(id, ingredient, result, from, to, buf.readVarInt());
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, TransitRecipe recipe) {
            recipe.ingredient().toNetwork(buf);
            buf.writeItem(recipe.result());
            buf.writeUtf(recipe.from());
            buf.writeUtf(recipe.to());
            buf.writeVarInt(recipe.days());
        }
    }
}
