package net.modcrafters.minecraft.primalpottery.client;

import java.util.List;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.phys.Vec3;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryDisc;
//? if <26.1 {
/*import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
*///?}
//? if >=26.1 {
import com.mojang.blaze3d.platform.Lighting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
//?}
import org.jspecify.annotations.Nullable;

/** Draws pottery in the template editor and lid screen. */
public final class PotteryPreview {
    private static final float TILT = 30;

    private PotteryPreview() {
    }

    private static final List<Vec3> CENTER = List.of(Vec3.ZERO);
    private static final List<Vec3> QUARTERS = List.of(
            new Vec3(-8, 0, -8), new Vec3(8, 0, -8), new Vec3(8, 0, 8), new Vec3(-8, 0, 8));
    private static final Mesh DISPLAY_BLOCK = displayBlock();

    private static Mesh displayBlock() {
        Mesh block = new Mesh();
        block.box(-16, -32, -16, 16, -3, 16, Mesh.Texture.DIRT);
        block.box(-16, -3, -16, 16, 0, 16, Mesh.Texture.MOSS);
        block.fitSprite();
        return block;
    }

    record Placement(Mesh pot, @Nullable PaintLayer paint, List<Vec3> centers, double height, double reach) {
        Model frame(int width, int height, float tilt) {
            // Reserve the full sweep once. Neither the support's pivot nor the zoom moves during a drag.
            double corner = Math.hypot(16, 16);
            double below = Math.hypot(32, corner);
            double above = Math.max(corner, Math.hypot(this.height, this.reach));
            float pivot = (float) Math.min(height - 2, height * above / (above + below) + 3);
            float scale = (float) Math.min((width - 2) / (2 * corner),
                    Math.min((pivot - 1) / above, (height - pivot - 1) / below));
            return new Model(this.pot, this.paint, 0, 0, scale, pivot - height / 2F, DISPLAY_BLOCK, tilt, this.centers);
        }
    }

    static Placement placement(Pottery pottery) {
        boolean smallPlate = pottery.isPlate() && pottery.size() == Pottery.Size.SMALL;
        double width = smallPlate ? net.modcrafters.minecraft.primalpottery.block.PotteryBlockEntity.PLATE_SCALE : 1;
        Mesh pot = Mesh.placedVessel(0, 0, pottery, width);
        PaintLayer paint = PaintLayer.of(pot, pottery, width);
        if (smallPlate) {
            double offset = 32.0 / 3;
            return new Placement(pot, paint, List.of(new Vec3(0, 0, -offset), new Vec3(offset, 0, 0),
                    new Vec3(0, 0, offset), new Vec3(-offset, 0, 0)), pottery.height(), 16);
        }
        boolean small = pottery.size() == Pottery.Size.SMALL;
        double radius = pottery.discs().stream().mapToDouble(PotteryDisc::radius).max().orElse(0);
        double offset = small ? Math.hypot(8, 8) : 0;
        double height = pottery.discs().stream().mapToDouble(PotteryDisc::height).sum();
        return new Placement(pot, paint, small ? QUARTERS : CENTER, height, offset + radius);
    }

    static void drawModel(GuiGraphicsExtractor graphics, Model model, String dye, float spin, int x0, int y0, int x1, int y1) {
        drawModel(graphics, model, null, dye, spin, x0, y0, x1, y1);
    }

    static void drawModel(GuiGraphicsExtractor graphics, Model model, PotteryItemMesh.@Nullable FluidLayer fluid,
                                  String dye, float spin, int x0, int y0, int x1, int y1) {
        if (model.ground() == null && model.mesh().quads().isEmpty()) {
            return;
        }
        //? if >=26.1 {
        SINK.submit(graphics, new State(model, fluid, dye, spin, x0, y0, x1, y1));
        //?} else {
        /*PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate((x0 + x1) / 2.0F, (y0 + y1) / 2.0F, 100);
        pose.scale(model.scale(), -model.scale(), model.scale());
        orient(pose, model, spin);
        MultiBufferSource.BufferSource buffers = graphics.bufferSource();
        RenderType type = RenderType.entityCutout(Sprites.blocks());
        drawMeshes(model, dye, buffers.getBuffer(type), pose.last());
        buffers.endBatch(type);
        if (model.paint() != null) {
            for (Vec3 center : model.centers()) {
                pose.pushPose();
                pose.translate(center.x, 0, center.z);
                buffers.endBatch(model.paint().draw(pose, buffers, 0xF000F0, false));
                pose.popPose();
            }
        }
        if (fluid != null) {
            RenderType fluidType = fluid.solid() ? type : RenderType.entityTranslucent(Sprites.blocks());
            fluid.draw(pose.last(), buffers.getBuffer(fluidType), 0xF000F0);
            buffers.endBatch(fluidType);
        }
        pose.popPose();
        *///?}
    }

    static Model model(List<PotteryDisc> discs, int width, int height) {
        return model(new Pottery(discs), width, height, null, false);
    }

    static Model rotatablePot(Pottery pottery, int width, int height, float tilt) {
        double vesselHeight = pottery.height();
        double diameter = 2 * pottery.discs().stream().mapToDouble(PotteryDisc::radius).max().orElse(0);
        // Fit the full rotation once so a wide bowl or tall vase stays in frame at any tilt.
        double fit = Math.min((width-4) / Math.max(1, diameter),
                (height-4) / Math.max(1, Math.hypot(diameter, vesselHeight)));
        Mesh mesh = Mesh.firedVessel(0, 0, 0, pottery);
        return new Model(mesh, PaintLayer.of(mesh, pottery, 1), 0, (float) (vesselHeight / 2),
                (float) fit, 0, null, tilt, CENTER);
    }

    static Model model(Pottery pottery, int width, int height, Pottery.@Nullable Cover cover, boolean closed) {
        Mesh mesh = Mesh.firedVessel(0, 0, 0, pottery);
        PaintLayer paint = PaintLayer.of(mesh, pottery, 1);
        double vesselHeight = 0;
        double radius = 0;
        for (PotteryDisc disc : pottery.discs()) {
            vesselHeight += disc.height();
            radius = Math.max(radius, disc.radius());
        }
        double centerX = 0;
        double sceneWidth = 2 * radius;
        if (cover != null) {
            double beside = radius + cover.radius() + Math.max(1, radius * 0.2);
            Mesh lid = new Mesh();
            lid.cover(closed ? 0 : beside, closed ? 0 : -cover.top() - cover.layer(), 0, cover, Mesh.Texture.FIRED_CLAY);
            lid.fitSprite();
            Mesh pair = new Mesh();
            pair.add(mesh);
            pair.add(lid);
            mesh = pair;
            // Frame both states at the same scale. Center the pair while the lid is beside the pot.
            sceneWidth = radius + beside + cover.radius();
            centerX = closed ? 0 : sceneWidth / 2 - radius;
            vesselHeight += cover.layer() + Pottery.PIXEL * 2;
            radius = Math.max(radius, cover.radius());
        }
        double tilt = Math.toRadians(TILT);
        double projectedHeight = vesselHeight * Math.cos(tilt) + 2 * radius * Math.sin(tilt);
        double fit = Math.min((width - 4) / Math.max(1, sceneWidth), (height - 4) / Math.max(1, projectedHeight));
        return new Model(mesh, paint, (float) centerX, (float) (vesselHeight / 2), (float) fit, 0, null, TILT, CENTER);
    }

    static void orient(PoseStack pose, Model model, float spin) {
        //? if >=26.1 {
        // Picture-in-picture flips Z. Turn the Y-up mesh into GUI space with an X rotation.
        pose.translate(0, model.offsetY() / model.scale(), 0);
        pose.rotateDegrees(Axis.XP, 180 + model.tilt());
        pose.rotateDegrees(Axis.YP, -spin);
        //?} else {
        /*pose.translate(0, -model.offsetY() / model.scale(), 0);
        pose.mulPose(Axis.XP.rotationDegrees(model.tilt()));
        pose.mulPose(Axis.YP.rotationDegrees(-spin));
        *///?}
        pose.translate(-model.centerX(), -model.centerY(), 0);
    }

    private static void drawMeshes(Model model, String dye, com.mojang.blaze3d.vertex.VertexConsumer buffer, PoseStack.Pose pose) {
        if (model.ground() != null) {
            Sprites.draw(model.ground(), buffer, pose, 0xF000F0);
        }
        for (Vec3 center : model.centers()) {
            PoseStack.Pose placement = pose;
            if (center != Vec3.ZERO) {
                placement = pose.copy();
                placement.pose().translate((float) center.x, 0, (float) center.z);
            }
            Sprites.draw(model.mesh(), buffer, placement, 0xF000F0, Sprites.clayTexture(dye), Sprites.dyeTint(dye));
        }
    }

    record Model(Mesh mesh, @Nullable PaintLayer paint, float centerX, float centerY, float scale, float offsetY, @Nullable Mesh ground, float tilt, List<Vec3> centers) {
        Model withTilt(float angle) {
            return new Model(mesh, paint, centerX, centerY, scale, offsetY, ground, angle, centers);
        }
    }

    //? if >=26.1 {
    public static Sink SINK = (graphics, state) -> {
    };

    @FunctionalInterface
    public interface Sink {
        void submit(GuiGraphicsExtractor graphics, State state);
    }

    public record State(
            Model model,
            PotteryItemMesh.@Nullable FluidLayer fluid,
            @Nullable String dye,
            float spin,
            int x0,
            int y0,
            int x1,
            int y1,
            float scale,
            @Nullable ScreenRectangle scissorArea,
            @Nullable ScreenRectangle bounds
    ) implements PictureInPictureRenderState {
        private State(Model model, PotteryItemMesh.@Nullable FluidLayer fluid, @Nullable String dye, float spin, int x0, int y0, int x1, int y1) {
            this(
                    model,
                    fluid,
                    dye,
                    spin,
                    x0,
                    y0,
                    x1,
                    y1,
                    model.scale(),
                    null,
                    PictureInPictureRenderState.getBounds(x0, y0, x1, y1, null)
            );
        }
    }

    public static final class Renderer extends PictureInPictureRenderer<State> {
        @Override
        public Class<State> getRenderStateClass() {
            return State.class;
        }

        @Override
        protected void renderToTexture(State state, PoseStack pose, SubmitNodeCollector collector) {
            Minecraft.getInstance().gameRenderer.lighting().setupFor(Lighting.Entry.ENTITY_IN_UI);
            orient(pose, state.model(), state.spin());
            collector.submitCustomGeometry(
                    pose,
                    RenderTypes.entityCutoutCull(Sprites.blocks()),
                    (entry, buffer) -> drawMeshes(state.model(), state.dye(), buffer, entry)
            );
            Model model = state.model();
            if (model.paint() != null) {
                for (Vec3 center : model.centers()) {
                    pose.pushPose();
                    pose.translate(center.x, 0, center.z);
                    model.paint().submit(pose, collector, 0xF000F0);
                    pose.popPose();
                }
            }
            var fluid = state.fluid();
            if (fluid != null) {
                collector.submitCustomGeometry(pose, fluid.solid() ? RenderTypes.entitySolid(Sprites.blocks())
                        : RenderTypes.entityTranslucent(Sprites.blocks()), (entry, buffer) -> fluid.draw(entry, buffer, 0xF000F0));
            }
        }

        @Override
        protected float getTranslateY(int height, int guiScale) {
            return height / 2.0F;
        }

        @Override
        protected String getTextureLabel() {
            return "pottery template";
        }
    }
    //?}
}
