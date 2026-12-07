package dev.slowlight.autotest;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/** Item-handler calls in the old insert/extract shape, run through a transaction that commits unless simulated. */
final class Caps {
    private Caps() {
    }

    /** Returns what did not go in. */
    static ItemStack insert(ResourceHandler<ItemResource> h, int slot, ItemStack stack, boolean simulate) {
        if (stack.isEmpty()) {
            return stack;
        }
        try (Transaction tx = Transaction.openRoot()) {
            int n = h.insert(slot, ItemResource.of(stack), stack.getCount(), tx);
            if (!simulate) {
                tx.commit();
            }
            return stack.copyWithCount(stack.getCount() - n);
        }
    }

    /** Returns what came out. */
    static ItemStack extract(ResourceHandler<ItemResource> h, int slot, int amount, boolean simulate) {
        if (slot >= h.size()) {
            return ItemStack.EMPTY;
        }
        ItemResource res = h.getResource(slot);
        if (res.isEmpty()) {
            return ItemStack.EMPTY;
        }
        try (Transaction tx = Transaction.openRoot()) {
            int n = h.extract(slot, res, amount, tx);
            if (!simulate) {
                tx.commit();
            }
            return n <= 0 ? ItemStack.EMPTY : res.toStack(n);
        }
    }
}
