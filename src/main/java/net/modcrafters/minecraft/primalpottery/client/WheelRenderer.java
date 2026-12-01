package net.modcrafters.minecraft.primalpottery.client;

import static net.modcrafters.minecraft.primalpottery.block.PotteryWheelBlockEntity.TABLE_TOP;
import static net.modcrafters.minecraft.primalpottery.block.PotteryWheelBlockEntity.WHEEL_TOP;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
//? if >=26.1
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.modcrafters.minecraft.primalpottery.block.PotteryWheelBlockEntity;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;

//? if >=26.1 {
public final class WheelRenderer implements BlockEntityRenderer<PotteryWheelBlockEntity, WheelRenderer.State> {
//?} else {
/*public final class WheelRenderer implements BlockEntityRenderer<PotteryWheelBlockEntity> {
*///?}
    private static final WheelModel MODEL = WheelModel.load();

    //? if >=26.1 {
    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(
            PotteryWheelBlockEntity blockEntity,
            State state,
            float partialTick,
            net.minecraft.world.phys.Vec3 camera,
            net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay breakProgress
    ) {
        BlockEntityRenderState.extractBase(blockEntity, state, breakProgress);
        state.angle = blockEntity.angle();
        state.hasClay = blockEntity.hasClay();
        state.progress = blockEntity.clayProgress();
        state.template = blockEntity.template();
        state.start = blockEntity.start();
        state.target = state.hasClay ? blockEntity.formed() : null;
    }

    @Override
    public void submit(
            State state,
            PoseStack poseStack,
            net.minecraft.client.renderer.SubmitNodeCollector collector,
            net.minecraft.client.renderer.state.level.CameraRenderState camera
    ) {
        var renderType = net.minecraft.client.renderer.rendertype.RenderTypes.entitySolid(Sprites.blocks());
        poseStack.pushPose();
        poseStack.scale(1 / 32.0F, 1 / 32.0F, 1 / 32.0F);
        Mesh pattern = state.template == null ? null : pattern(state.template);
        collector.submitCustomGeometry(poseStack, renderType, (pose, buffer) -> {
            Sprites.draw(MODEL.stand(), buffer, pose, state.lightCoords);
            if (pattern != null) {
                Sprites.draw(pattern, buffer, pose, state.lightCoords);
            }
        });
        poseStack.translate(16, 0, 16);
        poseStack.rotate(Axis.YP, -state.angle);
        poseStack.translate(-16, 0, -16);
        Mesh clay = state.hasClay ? clay(Pottery.shaped(state.start, state.target, state.progress)) : null;
        collector.submitCustomGeometry(poseStack, renderType, (pose, buffer) -> {
            Sprites.draw(MODEL.spinning(), buffer, pose, state.lightCoords);
            if (clay != null) {
                Sprites.draw(clay, buffer, pose, state.lightCoords, Sprites.rawTexture());
            }
        });
        poseStack.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    public static final class State extends BlockEntityRenderState {
        public float angle;
        public boolean hasClay;
        public float progress;
        public Pottery template;
        public Pottery start;
        public Pottery target;
    }
    //?} else {
    /*@Override
    public void render(
            PotteryWheelBlockEntity blockEntity,
            float partialTick,
            PoseStack poseStack,
            net.minecraft.client.renderer.MultiBufferSource buffers,
            int light,
            int overlay
    ) {
        poseStack.pushPose();
        poseStack.scale(1 / 32.0F, 1 / 32.0F, 1 / 32.0F);
        var buffer = buffers.getBuffer(net.minecraft.client.renderer.RenderType.entitySolid(Sprites.blocks()));
        var pose = poseStack.last();
        Sprites.draw(MODEL.stand(), buffer, pose, light);
        Pottery template = blockEntity.template();
        if (template != null) {
            Sprites.draw(pattern(template), buffer, pose, light);
        }
        poseStack.pushPose();
        poseStack.translate(16, 0, 16);
        poseStack.mulPose(Axis.YP.rotation(-blockEntity.angle()));
        poseStack.translate(-16, 0, -16);
        pose = poseStack.last();
        Sprites.draw(MODEL.spinning(), buffer, pose, light);
        if (blockEntity.hasClay()) {
            Pottery shaped = Pottery.shaped(blockEntity.start(), blockEntity.formed(), blockEntity.clayProgress());
            Sprites.draw(clay(shaped), buffer, pose, light, Sprites.rawTexture());
        }
        poseStack.popPose();
        poseStack.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(PotteryWheelBlockEntity blockEntity) {
        return true;
    }
    *///?}

    static Mesh pattern(Pottery pottery) {
        Mesh mesh = new Mesh();
        mesh.edgeBoards(TABLE_TOP, WHEEL_TOP, pottery.discs(), Mesh.Texture.TIMBER);
        return mesh;
    }

    static Mesh clay(Pottery pottery) {
        Mesh mesh = new Mesh();
        mesh.vessel(16, WHEEL_TOP, 16, pottery.discs(), Mesh.Texture.CLAY);
        mesh.fitSprite();
        return mesh;
    }
}
