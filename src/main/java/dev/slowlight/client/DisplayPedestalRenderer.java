package dev.slowlight.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import com.mojang.math.Axis;
import dev.slowlight.block.DisplayPedestalBlock;
import dev.slowlight.block.DisplayPedestalBlockEntity;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.standalone.SimpleUnbakedStandaloneModel;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

/**
 * Draws what sits in a Display Pedestal's bowl. Things with a display model of their own (listed in
 * assets/&lt;ns&gt;/slowlight_displays/*.json as {"item": id, "model": "ns:block/display/name"}, or "items": [...]) sit as
 * that model, drawn in the pedestal's own block space; anything else turns slowly in the bowl as its item.
 */
public class DisplayPedestalRenderer implements BlockEntityRenderer<DisplayPedestalBlockEntity, DisplayPedestalRenderer.State> {
    private static final org.slf4j.Logger LOGGER = LogUtils.getLogger();
    private static final String MAPPINGS = "slowlight_displays";
    private static final String MODELS = "models/block/display";
    /** Standalone model keys are looked up by identity, so each model name keeps one key for the whole session. */
    private static final Map<Identifier, StandaloneModelKey<BlockStateModelPart>> KEYS = new ConcurrentHashMap<>();
    private static Map<Item, Identifier> displays;

    private final ItemModelResolver itemModelResolver;

    public DisplayPedestalRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModelResolver = context.itemModelResolver();
    }

    public static class State extends BlockEntityRenderState {
        public final BlockModelRenderState model = new BlockModelRenderState();
        public final ItemStackRenderState item = new ItemStackRenderState();
        public float spin;
    }

    public static void clear() {
        displays = null;
    }

    private static StandaloneModelKey<BlockStateModelPart> key(Identifier model) {
        return KEYS.computeIfAbsent(model, m -> new StandaloneModelKey<>(m::toString));
    }

    /** Every model under models/block/display gets baked, whether or not a mapping uses it yet. */
    public static void registerModels(ModelEvent.RegisterStandalone event) {
        Minecraft.getInstance().getResourceManager().listResources(MODELS, rl -> rl.getPath().endsWith(".json"))
                .keySet().forEach(rl -> {
                    Identifier model = model(rl);
                    event.register(key(model), SimpleUnbakedStandaloneModel.simpleModelWrapper(model));
                });
    }

    /** models/block/display/x.json -> ns:block/display/x */
    private static Identifier model(Identifier file) {
        String path = file.getPath();
        return Identifier.fromNamespaceAndPath(file.getNamespace(),
                path.substring("models/".length(), path.length() - ".json".length()));
    }

    private static Map<Item, Identifier> displays() {
        if (displays == null) {
            displays = new HashMap<>();
            var resources = Minecraft.getInstance().getResourceManager();
            resources.listResources(MAPPINGS, rl -> rl.getPath().endsWith(".json")).forEach((file, resource) -> {
                try (Reader in = resource.openAsReader()) {
                    JsonObject o = JsonParser.parseReader(in).getAsJsonObject();
                    Identifier model = Identifier.parse(o.get("model").getAsString());
                    if (o.has("item")) {
                        put(o.get("item"), model);
                    }
                    if (o.has("items")) {
                        o.getAsJsonArray("items").forEach(e -> put(e, model));
                    }
                } catch (Exception e) {
                    LOGGER.warn("Could not read display {}: {}", file, e.toString());
                }
            });
        }
        return displays;
    }

    private static void put(JsonElement id, Identifier model) {
        BuiltInRegistries.ITEM.getOptional(Identifier.parse(id.getAsString())).ifPresent(i -> displays.put(i, model));
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(DisplayPedestalBlockEntity stand, State state, float partialTicks, Vec3 camera,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(stand, state, partialTicks, camera, breakProgress);
        state.model.clear();
        state.item.clear();
        ItemStack item = stand.item();
        if (item.isEmpty()) {
            return;
        }
        Identifier name = displays().get(item.getItem());
        if (name != null) {
            StandaloneModelKey<BlockStateModelPart> key = KEYS.get(name);
            BlockStateModelPart part = key == null ? null : Minecraft.getInstance().getModelManager().getStandaloneModel(key);
            if (part != null) {
                state.model.setupModel(new Matrix4f(), false).add(part);
                return;
            }
        }
        state.spin = stand.getLevel() == null ? 0.0F : stand.getLevel().getGameTime() + partialTicks;
        itemModelResolver.updateForTopItem(state.item, item, ItemDisplayContext.FIXED, stand.getLevel(), null,
                (int) stand.getBlockPos().asLong());
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.model.isEmpty()) {
            state.model.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            return;
        }
        if (state.item.isEmpty()) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5D, DisplayPedestalBlock.BOWL_Y / 16.0D + 0.22D, 0.5D);
        pose.mulPose(new org.joml.Matrix4f().rotation(Axis.YP.rotationDegrees(state.spin * 1.5F % 360.0F)));
        pose.scale(0.5F, 0.5F, 0.5F);
        state.item.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
    }
}
