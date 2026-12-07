package dev.slowlight.locker;

import com.google.gson.JsonObject;
import dev.slowlight.SlowlightLockers;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;

/**
 * A shaped recipe with a numbered Key in it: the result takes the key's number and the key stays in the grid.
 * Used for the Lock and for copying a Key. The JSON is a plain shaped recipe with {@code "type": "slowlight:keyed"}.
 */
public class KeyedRecipe extends ShapedRecipe {
    public KeyedRecipe(ShapedRecipe shaped) {
        super(shaped.getId(), shaped.getGroup(), shaped.category(), shaped.getWidth(), shaped.getHeight(),
                shaped.getIngredients(), shaped.getResultItem(null), shaped.showNotification());
    }

    private static Integer number(CraftingContainer input) {
        for (int i = 0; i < input.getContainerSize(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.is(SlowlightLockers.KEY.get()) && KeyItem.number(stack) != null) {
                return KeyItem.number(stack);
            }
        }
        return null;
    }

    @Override
    public boolean matches(CraftingContainer input, Level level) {
        return super.matches(input, level) && number(input) != null;
    }

    @Override
    public ItemStack assemble(CraftingContainer input, RegistryAccess registries) {
        ItemStack result = super.assemble(input, registries);
        Integer number = number(input);
        if (number != null) {
            SlowlightLockers.setLockId(result, number);
        }
        return result;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingContainer input) {
        NonNullList<ItemStack> left = super.getRemainingItems(input);
        for (int i = 0; i < input.getContainerSize(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.is(SlowlightLockers.KEY.get()) && KeyItem.number(stack) != null) {
                left.set(i, stack.copyWithCount(1));
                break;
            }
        }
        return left;
    }

    @Override
    public boolean isSpecial() {
        return false;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SlowlightLockers.KEYED.get();
    }

    public static final class Serializer implements RecipeSerializer<KeyedRecipe> {
        @Override
        public KeyedRecipe fromJson(ResourceLocation id, JsonObject json) {
            return new KeyedRecipe(RecipeSerializer.SHAPED_RECIPE.fromJson(id, json));
        }

        @Override
        public KeyedRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            return new KeyedRecipe(RecipeSerializer.SHAPED_RECIPE.fromNetwork(id, buf));
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, KeyedRecipe recipe) {
            RecipeSerializer.SHAPED_RECIPE.toNetwork(buf, recipe);
        }
    }
}
