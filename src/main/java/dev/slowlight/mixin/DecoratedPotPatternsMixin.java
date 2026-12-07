package dev.slowlight.mixin;

import dev.slowlight.SlowlightItems;
import dev.slowlight.SlowlightPotPatterns;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.DecoratedPotPatterns;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Vanilla maps sherd items to pot patterns in a fixed table; this adds the Patience sherd to it. The method is named
 * twice, by its dev name and its SRG name (m_271696_), with remapping off, so it applies in dev and in the built jar
 * without a refmap.
 */
@Mixin(DecoratedPotPatterns.class)
public abstract class DecoratedPotPatternsMixin {
    @Inject(method = {"getResourceKey", "m_271696_"}, at = @At("HEAD"), cancellable = true, remap = false, require = 1)
    private static void slowlight$patienceSherd(Item item, CallbackInfoReturnable<ResourceKey<String>> cir) {
        if (SlowlightItems.PATIENCE_POTTERY_SHERD.isPresent() && item == SlowlightItems.PATIENCE_POTTERY_SHERD.get()) {
            cir.setReturnValue(SlowlightPotPatterns.PATIENCE);
        }
    }
}
