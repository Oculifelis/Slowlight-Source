package dev.slowlight.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.slowlight.Slowlight;
import dev.slowlight.locker.LockerBlock;
import dev.slowlight.locker.LockerBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.standalone.SimpleUnbakedStandaloneModel;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

/**
 * Draws a locker's door. The carcass is a plain block model; the door is a separate model turned on its hinge.
 * A single locker hinges on the viewer's left. In a wide locker the LEFT piece (the one on the viewer's right)
 * hinges on the right, so the pair opens like a wardrobe.
 */
public class LockerRenderer implements BlockEntityRenderer<LockerBlockEntity, LockerRenderer.State> {
    private static final Identifier DOOR_ID = id("block/locker_door");
    private static final Identifier DOOR_MIRRORED_ID = id("block/locker_door_mirrored");
    private static final Identifier REINFORCED_DOOR_ID = id("block/reinforced_locker_door");
    private static final Identifier REINFORCED_DOOR_MIRRORED_ID = id("block/reinforced_locker_door_mirrored");
    private static final StandaloneModelKey<BlockStateModelPart> DOOR = new StandaloneModelKey<>(DOOR_ID::toString);
    private static final StandaloneModelKey<BlockStateModelPart> DOOR_MIRRORED = new StandaloneModelKey<>(DOOR_MIRRORED_ID::toString);
    private static final StandaloneModelKey<BlockStateModelPart> REINFORCED_DOOR = new StandaloneModelKey<>(REINFORCED_DOOR_ID::toString);
    private static final StandaloneModelKey<BlockStateModelPart> REINFORCED_DOOR_MIRRORED =
            new StandaloneModelKey<>(REINFORCED_DOOR_MIRRORED_ID::toString);

    public LockerRenderer(BlockEntityRendererProvider.Context context) {
    }

    public static class State extends BlockEntityRenderState {
        public final BlockModelRenderState model = new BlockModelRenderState();
        public Direction facing = Direction.NORTH;
        public boolean mirrored;
        public float open;
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Slowlight.MOD_ID, path);
    }

    public static void registerModels(ModelEvent.RegisterStandalone event) {
        event.register(DOOR, SimpleUnbakedStandaloneModel.simpleModelWrapper(DOOR_ID));
        event.register(DOOR_MIRRORED, SimpleUnbakedStandaloneModel.simpleModelWrapper(DOOR_MIRRORED_ID));
        event.register(REINFORCED_DOOR, SimpleUnbakedStandaloneModel.simpleModelWrapper(REINFORCED_DOOR_ID));
        event.register(REINFORCED_DOOR_MIRRORED, SimpleUnbakedStandaloneModel.simpleModelWrapper(REINFORCED_DOOR_MIRRORED_ID));
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(LockerBlockEntity be, State state, float partialTicks, Vec3 camera,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTicks, camera, breakProgress);
        state.model.clear();
        BlockState block = be.getBlockState();
        if (!(block.getBlock() instanceof LockerBlock locker)) {
            return;
        }
        state.facing = block.getValue(LockerBlock.FACING);
        state.mirrored = block.getValue(LockerBlock.TYPE) == ChestType.LEFT;
        float shut = 1.0F - be.openness(partialTicks);
        state.open = 1.0F - shut * shut * shut;
        StandaloneModelKey<BlockStateModelPart> key = locker.lockable()
                ? (state.mirrored ? REINFORCED_DOOR_MIRRORED : REINFORCED_DOOR)
                : (state.mirrored ? DOOR_MIRRORED : DOOR);
        BlockStateModelPart part = Minecraft.getInstance().getModelManager().getStandaloneModel(key);
        if (part != null) {
            state.model.setupModel(new Matrix4f(), false).add(part);
        }
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.model.isEmpty()) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.mulPose(new org.joml.Matrix4f().rotation(Axis.YP.rotationDegrees(180.0F - state.facing.toYRot())));
        pose.translate(-0.5F, 0.0F, -0.5F);
        // The model faces north; its hinge edge is x = 1 (x = 0 when mirrored), on the front face z = 0.
        float hinge = state.mirrored ? 0.0F : 1.0F;
        pose.translate(hinge, 0.0F, 0.0F);
        pose.mulPose(new org.joml.Matrix4f().rotation(Axis.YP.rotationDegrees((state.mirrored ? 90.0F : -90.0F) * state.open)));
        pose.translate(-hinge, 0.0F, 0.0F);
        state.model.submit(pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(LockerBlockEntity be) {
        BlockPos p = be.getBlockPos();
        return new AABB(p.getX() - 1, p.getY(), p.getZ() - 1, p.getX() + 2, p.getY() + 2, p.getZ() + 2);
    }
}
