package dev.slowlight;

import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.entity.vehicle.boat.ChestBoat;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The Gloamwood boats. Vanilla dropped the Boat.Type enum: each wood now has its own boat and chest-boat entity
 * types, so Gloamwood registers its own two, sized like the oak ones.
 */
public final class SlowlightEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, Slowlight.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<Boat>> GLOAMWOOD_BOAT = ENTITIES.register(
            "gloamwood_boat", () -> EntityType.Builder.<Boat>of(
                            (type, level) -> new Boat(type, level, item(SlowlightItems.GLOAMWOOD_BOAT)), MobCategory.MISC)
                    .noLootTable().sized(1.375F, 0.5625F).eyeHeight(0.5625F).clientTrackingRange(10)
                    .build(key("gloamwood_boat")));

    public static final DeferredHolder<EntityType<?>, EntityType<ChestBoat>> GLOAMWOOD_CHEST_BOAT = ENTITIES.register(
            "gloamwood_chest_boat", () -> EntityType.Builder.<ChestBoat>of(
                            (type, level) -> new ChestBoat(type, level, item(SlowlightItems.GLOAMWOOD_CHEST_BOAT)), MobCategory.MISC)
                    .noLootTable().sized(1.375F, 0.5625F).eyeHeight(0.5625F).clientTrackingRange(10)
                    .build(key("gloamwood_chest_boat")));

    private static Supplier<Item> item(Supplier<? extends Item> s) {
        return () -> s.get();
    }

    private static ResourceKey<EntityType<?>> key(String name) {
        return ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Slowlight.MOD_ID, name));
    }

    private SlowlightEntities() {
    }
}
