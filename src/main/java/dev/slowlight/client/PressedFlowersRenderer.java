package dev.slowlight.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.slowlight.Slowlight;
import dev.slowlight.block.PressedFlowersBlock;
import dev.slowlight.block.PressedFlowersBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Pressed Flowers laid down, as Pink Petals are: each flower fills its quarter of the block with petals pressed flat,
 * from one of many looks (textures/block/pressed, made by tools/make_crafts.py pressed_petals) tinted with that
 * flower's own colours (FlowerColours). The petal masks keep their donors' shading; only the colour comes from the
 * flower. Which look is PressedLooks' choice: by the size of the bloom and whether it has a second colour, then by id.
 *
 * <p>26.x: what to draw is copied off the block entity into a render state, then submitted as custom geometry.
 */
public class PressedFlowersRenderer implements BlockEntityRenderer<PressedFlowersBlockEntity, PressedFlowersRenderer.State> {
    /** The quarters' corners in the block's own plane, in the order they fill (as Pink Petals fill theirs). */
    private static final float[][] QUARTERS = {{0F, 0F}, {0.5F, 0F}, {0.5F, 0.5F}, {0F, 0.5F}};

    public PressedFlowersRenderer(BlockEntityRendererProvider.Context context) {
    }

    /** One laid-down flower: its petal and centre sprites, their colours, and the light it is drawn at. */
    public record Laid(TextureAtlasSprite petals, TextureAtlasSprite centre, int petalColour, int centreColour, int light) {
    }

    public static class State extends BlockEntityRenderState {
        public final List<Laid> flowers = new ArrayList<>();
        public Direction facing = Direction.NORTH;
        public boolean wall;
    }

    private static TextureAtlasSprite sprite(String name) {
        return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS)
                .getSprite(Identifier.fromNamespaceAndPath(Slowlight.MOD_ID, "block/pressed/" + name));
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(PressedFlowersBlockEntity be, State state, float partialTicks, Vec3 camera,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTicks, camera, breakProgress);
        state.flowers.clear();
        BlockState bs = be.getBlockState();
        if (!bs.hasProperty(PressedFlowersBlock.FACING)) {
            return;
        }
        state.facing = bs.getValue(PressedFlowersBlock.FACING);
        state.wall = bs.getValue(PressedFlowersBlock.FACE) == AttachFace.WALL;
        int light = state.lightCoords;
        for (Holder<Item> h : be.flowers()) {
            Item flower = h.value();
            FlowerColours.Look l = FlowerColours.of(flower);
            String name = PressedLooks.of(flower, l);
            // A glowing flower's petals stay as bright as the flower is drawn, even in the dark.
            int lit = l.glow() > LightCoordsUtil.block(light) ? LightCoordsUtil.pack(l.glow(), LightCoordsUtil.sky(light)) : light;
            state.flowers.add(new Laid(sprite(name), sprite(name + "_centre"), l.petals(), l.centre(), lit));
        }
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.flowers.isEmpty()) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        if (state.wall) {
            // Lay the block's plane against the wall behind, its front (+z) facing out.
            pose.mulPose(new org.joml.Matrix4f().rotation(Axis.YP.rotationDegrees(-state.facing.toYRot())));
            pose.translate(0F, 0F, -0.5F + 0.01F);
        } else {
            // Turn by FACING, then lay the plane on the ground, its front up.
            pose.mulPose(new org.joml.Matrix4f().rotation(Axis.YP.rotationDegrees(180F - state.facing.toYRot())));
            pose.translate(0F, -0.5F + 0.01F, 0F);
            pose.mulPose(new org.joml.Matrix4f().rotation(Axis.XP.rotationDegrees(-90F)));
        }
        List<Laid> flowers = List.copyOf(state.flowers);
        collector.submitCustomGeometry(pose, RenderTypes.cutoutMovingBlock(), (last, vc) -> {
            for (int i = 0; i < flowers.size(); i++) {
                Laid f = flowers.get(i);
                quarter(vc, last, f.petals(), QUARTERS[i], f.petalColour(), f.light());
                quarter(vc, last, f.centre(), QUARTERS[i], f.centreColour(), f.light());
            }
        });
        pose.popPose();
    }

    /** One quarter of the plane (-0.5..0.5 in x and y, facing +z), showing the same quarter of the texture. */
    private static void quarter(VertexConsumer vc, PoseStack.Pose pose, TextureAtlasSprite s, float[] q, int rgb, int light) {
        float x0 = q[0] - 0.5F, x1 = x0 + 0.5F;
        float y1 = 0.5F - q[1], y0 = y1 - 0.5F;
        float u0 = Mth.lerp(q[0], s.getU0(), s.getU1()), u1 = Mth.lerp(q[0] + 0.5F, s.getU0(), s.getU1());
        float v0 = Mth.lerp(q[1], s.getV0(), s.getV1()), v1 = Mth.lerp(q[1] + 0.5F, s.getV0(), s.getV1());
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
        vertex(vc, pose, x0, y0, u0, v1, r, g, b, light);
        vertex(vc, pose, x1, y0, u1, v1, r, g, b, light);
        vertex(vc, pose, x1, y1, u1, v0, r, g, b, light);
        vertex(vc, pose, x0, y1, u0, v0, r, g, b, light);
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose pose, float x, float y, float u, float v, int r, int g, int b, int light) {
        vc.addVertex(pose, x, y, 0F).setColor(r, g, b, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                .setNormal(pose, 0F, 0F, 1F);
    }
}
