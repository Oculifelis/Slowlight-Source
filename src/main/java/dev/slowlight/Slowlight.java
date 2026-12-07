package dev.slowlight;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper;

@Mod(Slowlight.MOD_ID)
public class Slowlight {
    public static final String MOD_ID = "slowlight";

    public Slowlight(IEventBus modBus) {
        SlowlightDecor.init();
        SlowlightWeathering.init();
        SlowlightCrafts.init();
        SlowlightWays.init();
        SlowlightNights.init();
        SlowlightLockers.init();
        SlowlightFireflies.init();
        SlowlightBlocks.BLOCKS.register(modBus);
        SlowlightItems.ITEMS.register(modBus);
        SlowlightCrafts.COMPONENTS.register(modBus);
        SlowlightEntities.ENTITIES.register(modBus);
        SlowlightPotPatterns.PATTERNS.register(modBus);
        SlowlightSounds.SOUNDS.register(modBus);
        SlowlightBlockEntities.BLOCK_ENTITIES.register(modBus);
        SlowlightRecipes.RECIPE_TYPES.register(modBus);
        SlowlightRecipes.RECIPE_SERIALIZERS.register(modBus);
        SlowlightItems.TABS.register(modBus);
        SlowlightLockers.MENUS.register(modBus);
        modBus.addListener(SlowlightLockers::registerDataMaps);
        SlowlightWays.PARTICLES.register(modBus);
        SlowlightNights.STATS.register(modBus);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(dev.slowlight.item.UnfallingFeatherItem::tick);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(dev.slowlight.block.WaystoneBlock::nameTag);
        // branch rest
        SlowlightVillagers.POI_TYPES.register(modBus);
        SlowlightVillagers.PROFESSIONS.register(modBus);
        modBus.addListener(Slowlight::registerCapabilities);
        modBus.addListener(Slowlight::signBlocks);
        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
            Gloamwood.setup();
            SlowlightNights.registerStats();
        }));
        // Clients no longer get every recipe from the server; the ageing ones are sent along so the kiln's click,
        // JEI and the tooltips can still ask which items it takes.
        NeoForge.EVENT_BUS.addListener((OnDatapackSyncEvent event) -> event.sendRecipes(SlowlightRecipes.AGEING_TYPE.get(), SlowlightWays.TRANSIT_TYPE.get()));
        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            dev.slowlight.client.SlowlightClient.init(modBus);
        }
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        // The flower press is a one-slot WorldlyContainer; this lets a Create funnel see its sides as a hopper does.
        event.registerBlockEntity(Capabilities.Item.BLOCK, SlowlightCrafts.FLOWER_PRESS_BE.get(),
                (be, side) -> side == null ? VanillaContainerWrapper.of(be) : new WorldlyContainerWrapper(be, side));
        // The kiln takes work from above and gives it up below, so a Create funnel or a plain hopper
        // can tend it without a player ever lifting the lid.
        event.registerBlockEntity(Capabilities.Item.BLOCK, SlowlightBlockEntities.PATIENT_KILN.get(),
                (be, side) -> be.getItemHandler(side));
        event.registerBlockEntity(Capabilities.Item.BLOCK, SlowlightBlockEntities.LONG_KILN.get(),
                (be, side) -> be.getItemHandler(side));
        // branch rest
        event.registerBlockEntity(Capabilities.Item.BLOCK, SlowlightBlockEntities.EMBER_KILN.get(),
                (be, side) -> be.getItemHandler(side));
        // The urn is a plain container to anything that asks, except through its wax.
        event.registerBlockEntity(Capabilities.Item.BLOCK, SlowlightBlockEntities.KEEPSAKE_URN.get(),
                (be, side) -> side == null ? VanillaContainerWrapper.of(be) : new WorldlyContainerWrapper(be, side));
        // Every station takes from above and the sides and gives from below.
        event.registerBlockEntity(Capabilities.Item.BLOCK, SlowlightWays.WAYSTONE_BE.get(),
                (be, side) -> be.itemHandler(side));
        event.registerBlockEntity(Capabilities.Item.BLOCK, SlowlightWays.DISPLAY_PEDESTAL_BE.get(),
                (be, side) -> be.itemHandler(side));
        // A locked locker lets nothing in or out.
        event.registerBlockEntity(Capabilities.Item.BLOCK, SlowlightLockers.LOCKER_BE.get(),
                (be, side) -> be.itemHandler());
    }

    /** Gloamwood's signs are vanilla signs; the vanilla sign block entities only have to be told they may sit in them. */
    private static void signBlocks(BlockEntityTypeAddBlocksEvent event) {
        event.modify(BlockEntityTypes.SIGN, SlowlightBlocks.GLOAMWOOD_SIGN.get(), SlowlightBlocks.GLOAMWOOD_WALL_SIGN.get());
        event.modify(BlockEntityTypes.HANGING_SIGN, SlowlightBlocks.GLOAMWOOD_HANGING_SIGN.get(),
                SlowlightBlocks.GLOAMWOOD_WALL_HANGING_SIGN.get());
        event.modify(BlockEntityTypes.SIGN, SlowlightWeathering.SIGNS.stream().map(b -> b.get()).toArray(Block[]::new));
        event.modify(BlockEntityTypes.HANGING_SIGN, SlowlightWeathering.HANGING_SIGNS.stream().map(b -> b.get()).toArray(Block[]::new));
    }
}
