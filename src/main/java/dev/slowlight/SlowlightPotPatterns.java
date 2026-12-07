package dev.slowlight;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.entity.DecoratedPotPattern;

/**
 * The Patience pottery pattern. Since 26.3 pot patterns are data (data/slowlight/decorated_pot_pattern/patience.json
 * names the texture under entity/decorated_pot/), and the sherd item says which pattern it stamps.
 */
public final class SlowlightPotPatterns {
    public static final ResourceKey<DecoratedPotPattern> PATIENCE = ResourceKey.create(
            Registries.DECORATED_POT_PATTERN, Identifier.fromNamespaceAndPath(Slowlight.MOD_ID, "patience"));

    private SlowlightPotPatterns() {
    }
}
