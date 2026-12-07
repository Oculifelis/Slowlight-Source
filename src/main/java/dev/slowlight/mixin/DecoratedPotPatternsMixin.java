package dev.slowlight.mixin;

import dev.slowlight.Slowlight;
import dev.slowlight.SlowlightPotPatterns;
import java.util.function.BiConsumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.DecoratedPotPattern;
import net.minecraft.world.level.block.entity.DecoratedPotPatterns;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Vanilla maps sherd items to pot patterns in a fixed table (since 26.2 a list of item-id/pattern pairs that the pot
 * renderer reads); this adds the Patience sherd to it.
 */
@Mixin(DecoratedPotPatterns.class)
public abstract class DecoratedPotPatternsMixin {
    @Inject(method = "itemToPatternMappings", at = @At("TAIL"))
    private static void slowlight$patienceSherd(BiConsumer<ResourceKey<Item>, ResourceKey<DecoratedPotPattern>> itemToPattern, CallbackInfo ci) {
        itemToPattern.accept(ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(Slowlight.MOD_ID, "patience_pottery_sherd")),
                SlowlightPotPatterns.PATIENCE);
    }
}
