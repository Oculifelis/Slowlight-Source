package dev.slowlight.recipe;

import dev.slowlight.SlowlightNights;
import dev.slowlight.item.LetterToLaterItem;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * A signed book and a honeycomb, anywhere in the grid: a Letter to Later holding that book.
 *
 * <p>1.20.1: the book's title, author and pages are its NBT; the letter keeps a copy of that tag under
 * {@link LetterToLaterItem#BOOK}.
 */
public class LetterRecipe extends CustomRecipe {
    public LetterRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    @Override
    public boolean matches(CraftingContainer input, Level level) {
        return !book(input).isEmpty();
    }

    /** The one written book, if the grid holds exactly that and one honeycomb; otherwise empty. */
    private static ItemStack book(CraftingContainer input) {
        ItemStack book = ItemStack.EMPTY;
        int wax = 0;
        for (int i = 0; i < input.getContainerSize(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.is(Items.WRITTEN_BOOK) && book.isEmpty()) {
                book = stack;
            } else if (stack.is(Items.HONEYCOMB)) {
                wax++;
            } else {
                return ItemStack.EMPTY;
            }
        }
        return wax == 1 ? book : ItemStack.EMPTY;
    }

    @Override
    public ItemStack assemble(CraftingContainer input, RegistryAccess registries) {
        ItemStack book = book(input);
        if (book.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack letter = new ItemStack(SlowlightNights.LETTER_TO_LATER.get());
        if (book.getTag() != null) {
            letter.getOrCreateTag().put(LetterToLaterItem.BOOK, book.getTag().copy());
        }
        return letter;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SlowlightNights.LETTER_RECIPE.get();
    }
}
