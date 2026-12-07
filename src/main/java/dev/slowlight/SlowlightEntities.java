package dev.slowlight;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** 1.20.1 only: the Gloamwood boats are entities of their own here (see {@link GloamwoodBoat}). */
public final class SlowlightEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, Slowlight.MOD_ID);

    public static final RegistryObject<EntityType<GloamwoodBoat.Plain>> GLOAMWOOD_BOAT = ENTITIES.register("gloamwood_boat",
            () -> EntityType.Builder.<GloamwoodBoat.Plain>of(GloamwoodBoat.Plain::new, MobCategory.MISC)
                    .sized(1.375F, 0.5625F).clientTrackingRange(10).build("gloamwood_boat"));
    public static final RegistryObject<EntityType<GloamwoodBoat.WithChest>> GLOAMWOOD_CHEST_BOAT = ENTITIES.register("gloamwood_chest_boat",
            () -> EntityType.Builder.<GloamwoodBoat.WithChest>of(GloamwoodBoat.WithChest::new, MobCategory.MISC)
                    .sized(1.375F, 0.5625F).clientTrackingRange(10).build("gloamwood_chest_boat"));

    private SlowlightEntities() {
    }
}
