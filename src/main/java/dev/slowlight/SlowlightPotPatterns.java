package dev.slowlight;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.DeferredRegister;

/**
 * The Patience pottery pattern. On 1.20.1 a pattern is only a registry key: its texture is
 * entity/decorated_pot/&lt;key path&gt;, so the key is slowlight:patience_pottery_pattern. Which sherd stamps it is
 * vanilla's hardcoded item map, which {@link dev.slowlight.mixin.DecoratedPotPatternsMixin} extends; the client adds
 * the pattern's material to the pot sheet in {@link dev.slowlight.client.SlowlightClient}.
 */
public final class SlowlightPotPatterns {
    public static final DeferredRegister<String> PATTERNS =
            DeferredRegister.create(Registries.DECORATED_POT_PATTERNS, Slowlight.MOD_ID);

    public static final ResourceKey<String> PATIENCE = ResourceKey.create(
            Registries.DECORATED_POT_PATTERNS, new ResourceLocation(Slowlight.MOD_ID, "patience_pottery_pattern"));

    static {
        PATTERNS.register("patience_pottery_pattern", () -> "slowlight:patience_pottery_pattern");
    }

    private SlowlightPotPatterns() {
    }
}
