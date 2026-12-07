package dev.slowlight.client;

import com.mojang.datafixers.util.Pair;
import dev.slowlight.Gloamwood;
import dev.slowlight.Slowlight;
import dev.slowlight.SlowlightBlockEntities;
import dev.slowlight.SlowlightEntities;
import dev.slowlight.SlowlightPotPatterns;
import dev.slowlight.SlowlightWeathering;
import net.minecraft.client.model.BoatModel;
import net.minecraft.client.model.ChestBoatModel;
import net.minecraft.client.model.ListModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.entity.BoatRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.resources.model.Material;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.block.entity.DecoratedPotPatterns;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-only wiring, hooked up from {@link Slowlight} only on the physical client. */
public final class SlowlightClient {
    private SlowlightClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(SlowlightClient::renderers);
        modBus.addListener(DisplayPedestalRenderer::registerModels);
        modBus.addListener(LockerRenderer::registerModels);
        // The nether glass joins up with its neighbours: block models name {"loader": "slowlight:connected"}.
        modBus.addListener(ConnectedGlassModel::register);
        modBus.addListener((net.minecraftforge.client.event.RegisterParticleProvidersEvent event) ->
                event.registerSpriteSet(dev.slowlight.SlowlightWays.STARWICK_FLAME.get(),
                        net.minecraft.client.particle.FlameParticle.Provider::new));
        modBus.addListener((net.minecraftforge.client.event.RegisterParticleProvidersEvent event) ->
                event.registerSpriteSet(dev.slowlight.SlowlightNights.MOTH.get(), MothParticle.Provider::new));
        // Laid-down Pressed Flowers read their colours from the flowers' icons; read them again after a reload.
        // (The Pressed Flower's item renderer is handed over by PressedFlowerItem#initializeClient on 1.20.1.)
        // A Pressed Flower's petals and pollen take the colours of the flower in it.
        modBus.addListener((net.minecraftforge.client.event.RegisterColorHandlersEvent.Item event) ->
                event.register((stack, layer) -> {
                    var flower = dev.slowlight.SlowlightCrafts.pressedFrom(stack);
                    var item = flower == null ? net.minecraft.world.item.Items.POPPY : flower;
                    return layer == 0 ? FlowerColours.petalsTint(item) : FlowerColours.pollenTint(item);
                }, dev.slowlight.SlowlightCrafts.PRESSED_FLOWER.get()));
        modBus.addListener((net.minecraftforge.client.event.RegisterClientReloadListenersEvent event) ->
                event.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener) rm -> {
                    FlowerColours.clear();
                    PressedLooks.clear();
                    DisplayPedestalRenderer.clear();
                }));
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> {
            net.minecraft.client.gui.screens.MenuScreens.register(dev.slowlight.SlowlightLockers.LOCKER_MENU.get(), LockerScreen::new);
            // Gloamwood's sign textures, entity/signs/gloamwood and entity/signs/hanging/gloamwood, join the sign sheet.
            Sheets.addWoodType(Gloamwood.WOOD);
            SlowlightWeathering.WOODS.forEach(Sheets::addWoodType);
            // The pot sheet's table of pattern materials is built once from the registry; make sure Patience is in it.
            Sheets.DECORATED_POT_MATERIALS.computeIfAbsent(SlowlightPotPatterns.PATIENCE,
                    key -> new Material(Sheets.DECORATED_POT_SHEET, DecoratedPotPatterns.location(key)));
        }));
    }

    private static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(SlowlightBlockEntities.PATIENT_KILN.get(), PatientKilnRenderer::new);
        event.registerBlockEntityRenderer(dev.slowlight.SlowlightCrafts.PRESSED_FLOWERS_BE.get(), PressedFlowersRenderer::new);
        event.registerBlockEntityRenderer(SlowlightBlockEntities.LONG_KILN.get(), PatientKilnRenderer::new);
        event.registerBlockEntityRenderer(SlowlightBlockEntities.EMBER_KILN.get(), PatientKilnRenderer::new);
        event.registerBlockEntityRenderer(SlowlightBlockEntities.SANDGLASS.get(), SandglassRenderer::new);
        event.registerBlockEntityRenderer(dev.slowlight.SlowlightWays.DISPLAY_PEDESTAL_BE.get(), DisplayPedestalRenderer::new);
        event.registerBlockEntityRenderer(dev.slowlight.SlowlightLockers.LOCKER_BE.get(), LockerRenderer::new);
        event.registerEntityRenderer(SlowlightEntities.GLOAMWOOD_BOAT.get(), ctx -> new GloamwoodBoatRenderer(ctx, false));
        event.registerEntityRenderer(SlowlightEntities.GLOAMWOOD_CHEST_BOAT.get(), ctx -> new GloamwoodBoatRenderer(ctx, true));
    }

    /** Vanilla's boat renderer, drawing vanilla's oak boat model with Gloamwood's own texture. */
    public static class GloamwoodBoatRenderer extends BoatRenderer {
        private final Pair<ResourceLocation, ListModel<Boat>> gloamwood;

        public GloamwoodBoatRenderer(EntityRendererProvider.Context context, boolean chest) {
            super(context, chest);
            ResourceLocation texture = new ResourceLocation(Slowlight.MOD_ID,
                    chest ? "textures/entity/chest_boat/gloamwood.png" : "textures/entity/boat/gloamwood.png");
            ListModel<Boat> model = chest
                    ? new ChestBoatModel(context.bakeLayer(ModelLayers.createChestBoatModelName(Boat.Type.OAK)))
                    : new BoatModel(context.bakeLayer(ModelLayers.createBoatModelName(Boat.Type.OAK)));
            gloamwood = Pair.of(texture, model);
        }

        @Override
        public Pair<ResourceLocation, ListModel<Boat>> getModelWithLocation(Boat boat) {
            return gloamwood;
        }
    }
}
