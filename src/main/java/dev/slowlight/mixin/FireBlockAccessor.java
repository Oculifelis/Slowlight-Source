package dev.slowlight.mixin;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FireBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** FireBlock.setFlammable went private; the fire table is still how vanilla wood burns, so Gloamwood joins it here. */
@Mixin(FireBlock.class)
public interface FireBlockAccessor {
    @Invoker("setFlammable")
    void slowlight$setFlammable(Block block, int igniteOdds, int burnOdds);
}
