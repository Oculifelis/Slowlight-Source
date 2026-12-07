package dev.slowlight;

import com.google.common.collect.ImmutableSet;
import java.lang.reflect.Field;
import java.util.Set;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

@Mod(Slowlight.MOD_ID)
public class Slowlight {
    public static final String MOD_ID = "slowlight";

    public Slowlight() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        SlowlightDecor.init();
        SlowlightWeathering.init();
        SlowlightCrafts.init();
        SlowlightWays.init();
        SlowlightNights.init();
        SlowlightLockers.init();
        SlowlightFireflies.init();
        SlowlightBlocks.BLOCKS.register(modBus);
        SlowlightItems.ITEMS.register(modBus);
        SlowlightPotPatterns.PATTERNS.register(modBus);
        SlowlightSounds.SOUNDS.register(modBus);
        SlowlightBlockEntities.BLOCK_ENTITIES.register(modBus);
        SlowlightEntities.ENTITIES.register(modBus);
        SlowlightRecipes.RECIPE_TYPES.register(modBus);
        SlowlightRecipes.RECIPE_SERIALIZERS.register(modBus);
        SlowlightLoot.MODIFIERS.register(modBus);
        SlowlightItems.TABS.register(modBus);
        SlowlightLockers.MENUS.register(modBus);
        SlowlightWays.PARTICLES.register(modBus);
        SlowlightNights.STATS.register(modBus);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(dev.slowlight.item.UnfallingFeatherItem::tick);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(dev.slowlight.block.WaystoneBlock::nameTag);
        // branch rest
        SlowlightVillagers.POI_TYPES.register(modBus);
        SlowlightVillagers.PROFESSIONS.register(modBus);
        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
            Gloamwood.setup();
            signBlocks();
            compostables();
            SlowlightNights.registerStats();
        }));
        if (FMLEnvironment.dist == Dist.CLIENT) {
            dev.slowlight.client.SlowlightClient.init(modBus);
        }
    }

    /**
     * Gloamwood's signs are vanilla signs; the vanilla sign block entities only have to be told they may sit in them.
     * 1.20.1 has no event for that (NeoForge's BlockEntityTypeAddBlocksEvent), so the valid-block sets are widened
     * directly.
     */
    private static void signBlocks() {
        addValidBlocks(BlockEntityType.SIGN, SlowlightBlocks.GLOAMWOOD_SIGN.get(), SlowlightBlocks.GLOAMWOOD_WALL_SIGN.get());
        addValidBlocks(BlockEntityType.HANGING_SIGN, SlowlightBlocks.GLOAMWOOD_HANGING_SIGN.get(),
                SlowlightBlocks.GLOAMWOOD_WALL_HANGING_SIGN.get());
        addValidBlocks(BlockEntityType.SIGN, SlowlightWeathering.SIGNS.stream().map(b -> b.get()).toArray(Block[]::new));
        addValidBlocks(BlockEntityType.HANGING_SIGN,
                SlowlightWeathering.HANGING_SIGNS.stream().map(b -> b.get()).toArray(Block[]::new));
    }

    @SuppressWarnings("unchecked")
    private static void addValidBlocks(BlockEntityType<?> type, Block... blocks) {
        try {
            Field field = ObfuscationReflectionHelper.findField(BlockEntityType.class, "f_58915_");
            Set<Block> valid = (Set<Block>) field.get(type);
            field.set(type, ImmutableSet.<Block>builder().addAll(valid).add(blocks).build());
        } catch (ReflectiveOperationException | RuntimeException e) {
            throw new IllegalStateException("Slowlight could not add Gloamwood signs to " + type, e);
        }
    }

    /** NeoForge keeps these in a data map (neoforge/data_maps/item/compostables.json); 1.20.1 in the composter's table. */
    private static void compostables() {
        ComposterBlock.COMPOSTABLES.put(SlowlightItems.DUSKBLOOM_SEEDS.get(), 0.3F);
        ComposterBlock.COMPOSTABLES.put(SlowlightItems.DUSKBLOOM_PETALS.get(), 0.65F);
        ComposterBlock.COMPOSTABLES.put(SlowlightItems.DRIED_DUSKBLOOM_PETALS.get(), 0.5F);
        ComposterBlock.COMPOSTABLES.put(SlowlightItems.GLOAMWOOD_LEAVES.get(), 0.3F);
        ComposterBlock.COMPOSTABLES.put(SlowlightItems.GLOAMWOOD_SAPLING.get(), 0.3F);
        ComposterBlock.COMPOSTABLES.put(SlowlightItems.LANTERNFRUIT.get(), 0.65F);
        ComposterBlock.COMPOSTABLES.put(SlowlightItems.LANTERNFRUIT_SEEDS.get(), 0.3F);
        ComposterBlock.COMPOSTABLES.put(SlowlightItems.LANTERNFRUIT_PEEL.get(), 0.5F);
    }
}
