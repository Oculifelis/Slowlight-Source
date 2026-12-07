package dev.slowlight.client;

import dev.slowlight.Gloamwood;
import dev.slowlight.Slowlight;
import dev.slowlight.SlowlightBlockEntities;
import dev.slowlight.SlowlightEntities;
import dev.slowlight.SlowlightRecipes;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.object.boat.BoatModel;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.entity.BoatRenderer;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Client-only wiring, hooked up from {@link Slowlight} only on the physical client. */
public final class SlowlightClient {
    /** The boats' model layers; the textures follow from the names (entity/boat/gloamwood, entity/chest_boat/gloamwood). */
    public static final ModelLayerLocation BOAT_LAYER = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(Slowlight.MOD_ID, "boat/gloamwood"), "main");
    public static final ModelLayerLocation CHEST_BOAT_LAYER = new ModelLayerLocation(
            Identifier.fromNamespaceAndPath(Slowlight.MOD_ID, "chest_boat/gloamwood"), "main");

    private SlowlightClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(SlowlightClient::renderers);
        modBus.addListener(DisplayPedestalRenderer::registerModels);
        modBus.addListener(LockerRenderer::registerModels);
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterMenuScreensEvent event) ->
                event.register(dev.slowlight.SlowlightLockers.LOCKER_MENU.get(), LockerScreen::new));
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent event) ->
                event.registerSpriteSet(dev.slowlight.SlowlightWays.STARWICK_FLAME.get(),
                        net.minecraft.client.particle.FlameParticle.Provider::new));
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent event) ->
                event.registerSpriteSet(dev.slowlight.SlowlightNights.MOTH.get(), MothParticle.Provider::new));
        modBus.addListener(SlowlightClient::layers);
        // The nether glass joins up with its neighbours: blockstates name {"type": "slowlight:connected"}.
        modBus.addListener(ConnectedGlassModel::register);
        // Laid-down Pressed Flowers read their colours from the flowers' icons; read them again after a reload.
        modBus.addListener((net.neoforged.neoforge.client.event.AddClientReloadListenersEvent event) ->
                event.addListener(Identifier.fromNamespaceAndPath(Slowlight.MOD_ID, "pressed_flowers"),
                        (net.minecraft.server.packs.resources.ResourceManagerReloadListener) rm -> {
                            FlowerColours.clear();
                            PressedLooks.clear();
                            DisplayPedestalRenderer.clear();
                        }));
        // A Pressed Flower's petals and pollen take the colours of the flower in it, named in items/pressed_flower.json.
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.ItemTintSources event) -> {
            event.register(Identifier.fromNamespaceAndPath(Slowlight.MOD_ID, "pressed_petals"), PressedFlowerTint.Petals.CODEC);
            event.register(Identifier.fromNamespaceAndPath(Slowlight.MOD_ID, "pressed_pollen"), PressedFlowerTint.Pollen.CODEC);
        });
        // Gloamwood's sign textures, entity/signs/gloamwood and entity/signs/hanging/gloamwood, join the sign sheet.
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> {
            Sheets.addWoodType(Gloamwood.WOOD);
            dev.slowlight.SlowlightWeathering.WOODS.forEach(Sheets::addWoodType);
        }));
        // Clients are no longer sent every recipe; the server sends the ageing ones and the kilns, JEI and Jade read
        // this copy. Highest priority, so it is in place before JEI reads it on the same event.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (RecipesReceivedEvent event) -> SlowlightRecipes.setClientRecipes(event.getRecipeMap()));
    }

    private static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(SlowlightBlockEntities.PATIENT_KILN.get(), PatientKilnRenderer::new);
        event.registerBlockEntityRenderer(SlowlightBlockEntities.LONG_KILN.get(), PatientKilnRenderer::new);
        event.registerBlockEntityRenderer(dev.slowlight.SlowlightCrafts.PRESSED_FLOWERS_BE.get(), PressedFlowersRenderer::new);
        event.registerBlockEntityRenderer(SlowlightBlockEntities.EMBER_KILN.get(), PatientKilnRenderer::new);
        event.registerBlockEntityRenderer(SlowlightBlockEntities.SANDGLASS.get(), SandglassRenderer::new);
        event.registerBlockEntityRenderer(dev.slowlight.SlowlightWays.DISPLAY_PEDESTAL_BE.get(), DisplayPedestalRenderer::new);
        event.registerBlockEntityRenderer(dev.slowlight.SlowlightLockers.LOCKER_BE.get(), LockerRenderer::new);
        event.registerEntityRenderer(SlowlightEntities.GLOAMWOOD_BOAT.get(), ctx -> new BoatRenderer(ctx, BOAT_LAYER));
        event.registerEntityRenderer(SlowlightEntities.GLOAMWOOD_CHEST_BOAT.get(), ctx -> new BoatRenderer(ctx, CHEST_BOAT_LAYER));
    }

    private static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(BOAT_LAYER, BoatModel::createBoatModel);
        event.registerLayerDefinition(CHEST_BOAT_LAYER, BoatModel::createChestBoatModel);
    }
}
