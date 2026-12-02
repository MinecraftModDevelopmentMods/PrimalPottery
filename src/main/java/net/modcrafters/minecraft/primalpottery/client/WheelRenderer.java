package net.modcrafters.minecraft.primalpottery.client;

import static net.modcrafters.minecraft.primalpottery.block.PotteryWheelBlockEntity.TABLE_TOP;
import static net.modcrafters.minecraft.primalpottery.block.PotteryWheelBlockEntity.WHEEL_TOP;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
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

    private final Map<PotteryWheelBlockEntity, WheelMeshes> meshes = new WeakHashMap<>();

    private static final class WheelMeshes {
        private ItemStack blueprint;
        private CustomData blueprintData;
        private Mesh guides;
        private Pottery start;
        private Pottery target;
        private float progress;
        private Mesh forming;

        void update(PotteryWheelBlockEntity wheel) {
            ItemStack installed = wheel.templateItem();
            if (installed.isEmpty()) installed = ItemStack.EMPTY;
            CustomData data = installed.get(DataComponents.CUSTOM_DATA);
            if (installed != blueprint || data != blueprintData) {
                blueprint = installed;
                blueprintData = data;
                Pottery template = wheel.template();
                guides = template == null ? null : pattern(template);
            }

            Pottery nextTarget = wheel.hasClay() ? wheel.formed() : null;
            if (target != nextTarget || start != wheel.start() || progress != wheel.clayProgress()) {
                target = nextTarget;
                start = wheel.start();
                progress = wheel.clayProgress();
                forming = target == null ? null : clay(Pottery.shaped(start, target, progress));
            }
        }
    }

    private WheelMeshes meshesFor(PotteryWheelBlockEntity wheel) {
        WheelMeshes result = meshes.computeIfAbsent(wheel, ignored -> new WheelMeshes());
        result.update(wheel);
        return result;
    }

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
        WheelMeshes meshes = meshesFor(blockEntity);
        state.guides = meshes.guides;
        state.forming = meshes.forming;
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
        Mesh pattern = state.guides;
        collector.submitCustomGeometry(poseStack, renderType, (pose, buffer) -> {
            Sprites.draw(MODEL.stand(), buffer, pose, state.lightCoords);
            if (pattern != null) {
                Sprites.draw(pattern, buffer, pose, state.lightCoords);
            }
        });
        poseStack.translate(16, 0, 16);
        poseStack.rotate(Axis.YP, -state.angle);
        poseStack.translate(-16, 0, -16);
        Mesh clay = state.forming;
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
        private Mesh guides;
        private Mesh forming;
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
        WheelMeshes meshes = meshesFor(blockEntity);
        if (meshes.guides != null) {
            Sprites.draw(meshes.guides, buffer, pose, light);
        }
        poseStack.pushPose();
        poseStack.translate(16, 0, 16);
        poseStack.mulPose(Axis.YP.rotation(-blockEntity.angle()));
        poseStack.translate(-16, 0, -16);
        pose = poseStack.last();
        Sprites.draw(MODEL.spinning(), buffer, pose, light);
        if (meshes.forming != null) {
            Sprites.draw(meshes.forming, buffer, pose, light, Sprites.rawTexture());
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
