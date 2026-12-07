package dev.slowlight.recipe;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.serialization.JsonOps;
import dev.slowlight.SlowlightRecipes;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.crafting.CraftingHelper;

/**
 * One thing becoming another, measured in days rather than in fuel.
 *
 * <p>Everything a kiln knows lives in these fields, so a datapack is the whole authoring
 * story: drop a JSON into {@code data/<pack>/recipes/} and the kiln can make it. KubeJS reads the
 * same recipes, and the schema shipped at {@code data/slowlight/kubejs/recipe_schema/ageing.json}
 * gives its scripts a named builder.
 *
 * <p>On 1.20.1 the recipe keeps its own id (1.21 hands it around in a RecipeHolder instead), the input is a
 * one-slot Container, and the JSON is read by hand rather than by a codec. The result may be written either way,
 * {@code {"item": ...}} as 1.20.1 does or {@code {"id": ...}} as 1.21 does, with NBT under {@code "nbt"}.
 *
 * @param ingredient what goes in; one is taken per finished batch
 * @param result     what comes out
 * @param days       in-world days of waiting, counted on the world clock and not on the player
 * @param longDays   days a Long Kiln takes over a whole stack of the ingredient; 0 means {@link #LONG_FACTOR} times
 *                   {@code days}. Optional in JSON as {@code long_days}, so recipes written before it stay valid.
 * @param condition  what the world has to be like for the days to count (open sky, rain, night...); optional in
 *                   JSON as {@code condition}, and by default the days always count
 * @param cellarDays days it takes instead in a dark cellar (see {@link AgeingCondition#inCellar}); 0, the default,
 *                   means a cellar makes no difference. Optional in JSON as {@code cellar_days}. Every kind of kiln
 *                   scales its own wait by {@code cellarDays / days}.
 */
public record AgeingRecipe(ResourceLocation id, Ingredient ingredient, ItemStack result, int days, int longDays,
                           AgeingCondition condition, int cellarDays) implements Recipe<Container> {

    /** A kiln's own wait for this recipe, shortened when the recipe likes a cellar and the kiln stands in one. */
    public long scaledForCellar(long ticks, Level level, net.minecraft.core.BlockPos pos) {
        if (cellarDays <= 0 || cellarDays >= days || !AgeingCondition.inCellar(level, pos)) {
            return ticks;
        }
        return Math.max(1L, ticks * cellarDays / days);
    }

    /** Ticks in a Minecraft day. A day is the only unit this recipe speaks in. */
    public static final int TICKS_PER_DAY = 24000;

    /** A Long Kiln takes this many times as long as one item, but over the whole stack at once. */
    public static final int LONG_FACTOR = 3;

    public long ticks() {
        return (long) days * TICKS_PER_DAY;
    }

    /** Days the Long Kiln waits over a batch. */
    public int batchDays() {
        return longDays > 0 ? longDays : days * LONG_FACTOR;
    }

    public long batchTicks() {
        return (long) batchDays() * TICKS_PER_DAY;
    }

    @Override
    public boolean matches(Container input, Level level) {
        return ingredient.test(input.getItem(0)) && condition.inDimension(level);
    }

    @Override
    public ItemStack assemble(Container input, RegistryAccess registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    /** Keeps these out of the vanilla recipe book, which has no tab for them and warns on every login. */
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
        return SlowlightRecipes.AGEING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return SlowlightRecipes.AGEING_TYPE.get();
    }

    public static class Serializer implements RecipeSerializer<AgeingRecipe> {
        public static final Serializer INSTANCE = new Serializer();

        @Override
        public AgeingRecipe fromJson(ResourceLocation id, JsonObject json) {
            Ingredient ingredient = Ingredient.fromJson(GsonHelper.getNonNull(json, "ingredient"), false);
            JsonObject res = GsonHelper.getAsJsonObject(json, "result").deepCopy();
            if (!res.has("item") && res.has("id")) {
                res.add("item", res.get("id"));
                res.remove("id");
            }
            ItemStack result = CraftingHelper.getItemStack(res, true, true);
            int days = GsonHelper.getAsInt(json, "days", 1);
            int longDays = GsonHelper.getAsInt(json, "long_days", 0);
            if (days < 1 || days > 365) {
                throw new JsonParseException("days must be 1 to 365, was " + days);
            }
            if (longDays < 0 || longDays > 3650) {
                throw new JsonParseException("long_days must be 0 to 3650, was " + longDays);
            }
            AgeingCondition condition = AgeingCondition.ANY;
            if (json.has("condition")) {
                condition = AgeingCondition.CODEC.parse(JsonOps.INSTANCE, json.get("condition"))
                        .getOrThrow(false, msg -> { });
            }
            int cellarDays = GsonHelper.getAsInt(json, "cellar_days", 0);
            if (cellarDays < 0 || cellarDays > 365) {
                throw new JsonParseException("cellar_days must be 0 to 365, was " + cellarDays);
            }
            return new AgeingRecipe(id, ingredient, result, days, longDays, condition, cellarDays);
        }

        @Override
        public AgeingRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            Ingredient ingredient = Ingredient.fromNetwork(buf);
            ItemStack result = buf.readItem();
            int days = buf.readVarInt();
            int longDays = buf.readVarInt();
            AgeingCondition condition = AgeingCondition.fromNetwork(buf);
            return new AgeingRecipe(id, ingredient, result, days, longDays, condition, buf.readVarInt());
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, AgeingRecipe recipe) {
            recipe.ingredient().toNetwork(buf);
            buf.writeItem(recipe.result());
            buf.writeVarInt(recipe.days());
            buf.writeVarInt(recipe.longDays());
            recipe.condition().toNetwork(buf);
            buf.writeVarInt(recipe.cellarDays());
        }
    }
}
