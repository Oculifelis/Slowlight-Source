package dev.slowlight.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.slowlight.block.LongKilnBlock;
import dev.slowlight.block.PatientKilnBlock;
import dev.slowlight.block.PatientKilnBlockEntity;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What is waiting in an open kiln, standing in its mouth. A working kiln has its lid on, so there is nothing to see
 * until the wait is over; then the finished work stands up over the rim, turned toward whoever is looking, so it can
 * be noticed from across the room. It does not spin: the lid is the kiln's only movement.
 *
 * <p>Block entity renderers now work in two steps: what to draw is copied off the kiln into a render state, and the
 * state is drawn later.
 */
public class PatientKilnRenderer implements BlockEntityRenderer<PatientKilnBlockEntity, PatientKilnRenderer.State> {
    /** Height of the mouth's floor, as in the block model and PatientKilnBlock's shape. */
    private static final double FLOOR = 11.0D / 16.0D;

    private final ItemModelResolver itemModelResolver;

    public PatientKilnRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModelResolver = context.itemModelResolver();
    }

    public static class State extends BlockEntityRenderState {
        public final ItemStackRenderState item = new ItemStackRenderState();
        /** Facing of a Long Kiln's door, or null for a kiln with its mouth on top. */
        public @Nullable Direction door;
        /** Turn toward the camera, for a top-mouthed kiln. */
        public float yaw;
        public int itemLight;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(PatientKilnBlockEntity kiln, State state, float partialTicks, Vec3 camera,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(kiln, state, partialTicks, camera, breakProgress);
        state.item.clear();
        if (kiln.getLevel() == null || kiln.getBlockState().getValue(PatientKilnBlock.WORKING)) {
            return;
        }
        ItemStack shown = kiln.finished();
        if (shown.isEmpty()) {
            shown = kiln.working();
        }
        if (shown.isEmpty()) {
            return;
        }
        itemModelResolver.updateForTopItem(state.item, shown, ItemDisplayContext.GROUND, kiln.getLevel(), null,
                (int) kiln.getBlockPos().asLong());
        if (kiln.getBlockState().getBlock() instanceof LongKilnBlock) {
            state.door = kiln.getBlockState().getValue(LongKilnBlock.FACING);
            state.itemLight = LightCoordsUtil.getLightCoords(kiln.getLevel(), kiln.getBlockPos().relative(state.door));
        } else {
            state.door = null;
            // The mouth is walled in, so light it as the air above the kiln is lit rather than as the block itself.
            state.itemLight = LightCoordsUtil.getLightCoords(kiln.getLevel(), kiln.getBlockPos().above());
            double dx = camera.x - (kiln.getBlockPos().getX() + 0.5D);
            double dz = camera.z - (kiln.getBlockPos().getZ() + 0.5D);
            state.yaw = (float) Math.atan2(dx, dz);
        }
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.item.isEmpty()) {
            return;
        }
        pose.pushPose();
        if (state.door != null) {
            // In the door arch at the front, standing on its floor and facing out of the door.
            Direction facing = state.door;
            pose.translate(0.5D + facing.getStepX() * 0.3D, LongKilnBlock.DOOR_FLOOR / 16.0D + 0.125D * 0.75D,
                    0.5D + facing.getStepZ() * 0.3D);
            pose.mulPose(new org.joml.Matrix4f().rotation(Axis.YP.rotationDegrees(-facing.toYRot())));
            // The arch is 6px wide; the ground transform's 8px item would overhang it.
            pose.scale(0.75F, 0.75F, 0.75F);
        } else {
            // The ground transform lifts the item 2px and halves it; this puts its foot on the mouth's floor (y 11).
            pose.translate(0.5D, FLOOR + 0.125D, 0.5D);
            pose.mulPose(new org.joml.Matrix4f().rotation(Axis.YP.rotation(state.yaw)));
        }
        state.item.submit(pose, collector, state.itemLight, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
    }
}
