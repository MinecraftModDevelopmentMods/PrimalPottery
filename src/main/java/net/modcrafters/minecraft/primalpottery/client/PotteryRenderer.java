package net.modcrafters.minecraft.primalpottery.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.modcrafters.minecraft.primalpottery.pottery.MiniatureTree;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
//? if >=26.1
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.modcrafters.minecraft.primalpottery.block.PotteryBlockEntity;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.FacePaint;
import net.modcrafters.minecraft.primalpottery.pottery.VesselContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.modcrafters.minecraft.primalpottery.pottery.Planter;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryProfile;
//? if >=26.1 {
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
//?}

//? if >=26.1 {
public final class PotteryRenderer implements BlockEntityRenderer<PotteryBlockEntity, PotteryRenderer.State> {
//?} else {
/*public final class PotteryRenderer implements BlockEntityRenderer<PotteryBlockEntity> {
*///?}

    //? if >=26.1 {
    private static final BlockDisplayContext PLANT_DISPLAY = BlockDisplayContext.create();
    private final BlockModelResolver models;
    private final net.minecraft.client.renderer.item.ItemModelResolver items;

    public PotteryRenderer(BlockEntityRendererProvider.Context context) {
        this.models = context.blockModelResolver();
        this.items = context.itemModelResolver();
    }
    //?} else {
    /*public PotteryRenderer(BlockEntityRendererProvider.Context context) {
    }
    *///?}

    //? if >=26.1 {
    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(
            PotteryBlockEntity blockEntity,
            State state,
            float partialTick,
            net.minecraft.world.phys.Vec3 camera,
            net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay breakProgress
    ) {
        BlockEntityRenderState.extractBase(blockEntity, state, breakProgress);
        state.slots = blockEntity.slots();
        state.contents = blockEntity.contents();
        state.lids = blockEntity.lids();
        state.dyes = blockEntity.dyes();
        state.cutlery = CutleryScene.extract(blockEntity, partialTick);
        state.displayed = null;
        for (int i = 0; i < state.slots.length; i++) {
            var stack = blockEntity.displayed(i);
            if (stack.isEmpty() || state.cutlery.replacesFood(i) || PotteryBlockEntity.servingDish(state.slots, i) == null) continue;
            if (state.displayed == null) state.displayed = new net.minecraft.client.renderer.item.ItemStackRenderState[state.slots.length];
            var item = new net.minecraft.client.renderer.item.ItemStackRenderState();
            items.updateForTopItem(item, stack, net.minecraft.world.item.ItemDisplayContext.FIXED, blockEntity.getLevel(), null, i);
            state.displayed[i] = item;
        }
        state.plantings = plantings(state.slots, blockEntity);
        for (Planting planting : state.plantings) {
            for (BlockState voxel : planting.tree.keySet()) {
                var model = new BlockModelRenderState();
                this.models.update(model, voxel, PLANT_DISPLAY);
                planting.treeModels.put(voxel, model);
            }
            if (planting.plant != null) {
                this.models.update(planting.model, planting.plant.defaultBlockState(), PLANT_DISPLAY);
                if (planting.tall) {
                    this.models.update(planting.upperModel, planting.plant.defaultBlockState()
                            .setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER), PLANT_DISPLAY);
                }
            }
        }
    }

    @Override
    public void submit(
            State state,
            PoseStack poseStack,
            net.minecraft.client.renderer.SubmitNodeCollector collector,
            net.minecraft.client.renderer.state.level.CameraRenderState camera
    ) {
        Vec3 eye = localEye(camera.pos, state.blockPos);
        PlacedPot[] bodies = bodies(state.slots, state.lids);
        List<FluidDraw> draws = fluids(bodies, state.slots, state.contents);
        boolean solidFluid = has(draws, true);
        boolean translucent = has(draws, false);
        if (!occupied(state.slots) && !solidFluid && !translucent) {
            return;
        }
        poseStack.pushPose();
        poseStack.scale(1 / 32.0F, 1 / 32.0F, 1 / 32.0F);
        if (occupied(state.slots) || solidFluid) {
            collector.submitCustomGeometry(
                    poseStack,
                    net.minecraft.client.renderer.rendertype.RenderTypes.entityCutoutCull(Sprites.blocks()),
                    (pose, buffer) -> {
                        drawClay(eye, bodies, state.lids, state.dyes, buffer, pose, state.lightCoords);
                        drawSoil(state.plantings, buffer, pose, state.lightCoords);
                        drawFluids(draws, buffer, pose, state.lightCoords, true);
                    }
            );
        }
        for (PlacedPot body : bodies) {
            if (body != null && body.tile != null) {
                collector.submitCustomGeometry(poseStack,
                        net.minecraft.client.renderer.rendertype.RenderTypes.entityCutoutCull(body.tile.page().texture),
                        (pose, buffer) -> Sprites.drawPaint(body.paint.visibleFrom(eye), body.tile, buffer, pose, state.lightCoords, false));
            }
        }
        if (translucent) {
            collector.submitCustomGeometry(
                    poseStack,
                    net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucent(Sprites.blocks()),
                    (pose, buffer) -> drawFluids(draws, buffer, pose, state.lightCoords, false)
            );
        }
        for (var part : state.cutlery.parts) {
            poseStack.pushPose();
            part.position(poseStack);
            collector.submitCustomGeometry(poseStack,
                    net.minecraft.client.renderer.rendertype.RenderTypes.entityCutoutCull(Sprites.blocks()),
                    (pose, buffer) -> Sprites.drawTinted(part.mesh(), buffer, pose, part.light(state.lightCoords), 0xffffff));
            poseStack.popPose();
        }
        for (DiningArm arm : state.cutlery.arms) arm.draw(poseStack, collector, state.lightCoords);
        if (state.displayed != null) {
            for (int i = 0; i < state.displayed.length; i++) {
                if (state.displayed[i] == null) continue;
                poseStack.pushPose();
                positionDisplay(poseStack, i, PotteryBlockEntity.servingDish(state.slots, i));
                state.displayed[i].submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
                poseStack.popPose();
            }
        }
        for (Planting planting : state.plantings) {
            planting.drawTree(poseStack, voxel -> planting.treeModels.get(voxel).submit(
                    poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0));
            if (planting.plant != null) {
                planting.positionPlant(poseStack);
                planting.model.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
                if (planting.tall) {
                    poseStack.translate(0, 1, 0);
                    planting.upperModel.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
                }
                poseStack.popPose();
            }
        }
        poseStack.popPose();
    }

    public static final class State extends BlockEntityRenderState {
        private CutleryScene cutlery;
        private List<Planting> plantings = List.of();
        private net.minecraft.client.renderer.item.ItemStackRenderState[] displayed;
        public Pottery[] slots = new Pottery[PotteryBlockEntity.SLOTS];
        public VesselContents[] contents = new VesselContents[PotteryBlockEntity.SLOTS];
        public boolean[] lids = new boolean[PotteryBlockEntity.SLOTS];
        public String[] dyes = new String[PotteryBlockEntity.SLOTS];
    }
    //?} else {
    /*@Override
    public void render(
            PotteryBlockEntity blockEntity,
            float partialTick,
            PoseStack poseStack,
            net.minecraft.client.renderer.MultiBufferSource buffers,
            int light,
            int overlay
    ) {
        Vec3 eye = localEye(net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition(), blockEntity.getBlockPos());
        var slots = blockEntity.slots();
        var lids = blockEntity.lids();
        PlacedPot[] bodies = bodies(slots, lids);
        List<Planting> plantings = plantings(slots, blockEntity);
        List<FluidDraw> draws = fluids(bodies, slots, blockEntity.contents());
        boolean solidFluid = has(draws, true);
        boolean translucent = has(draws, false);
        if (!occupied(slots) && !solidFluid && !translucent) {
            return;
        }
        poseStack.pushPose();
        poseStack.scale(1 / 32.0F, 1 / 32.0F, 1 / 32.0F);
        if (occupied(slots) || solidFluid) {
            var buffer = buffers.getBuffer(net.minecraft.client.renderer.RenderType.entityCutout(Sprites.blocks()));
            drawClay(eye, bodies, lids, blockEntity.dyes(), buffer, poseStack.last(), light);
            drawSoil(plantings, buffer, poseStack.last(), light);
            drawFluids(draws, buffer, poseStack.last(), light, true);
        }
        for (PlacedPot body : bodies) {
            if (body != null && body.tile != null) {
                var type = net.minecraft.client.renderer.RenderType.entityCutout(body.tile.page().texture);
                Sprites.drawPaint(body.paint.visibleFrom(eye), body.tile, buffers.getBuffer(type), poseStack.last(), light, false);
            }
        }
        if (translucent) {
            var buffer = buffers.getBuffer(net.minecraft.client.renderer.RenderType.entityTranslucent(Sprites.blocks()));
            drawFluids(draws, buffer, poseStack.last(), light, false);
        }
        var cutlery = CutleryScene.extract(blockEntity, partialTick);
        for (var part : cutlery.parts) {
            poseStack.pushPose();
            part.position(poseStack);
            Sprites.drawTinted(part.mesh(), buffers.getBuffer(net.minecraft.client.renderer.RenderType.entityCutout(Sprites.blocks())),
                    poseStack.last(), part.light(light), 0xffffff);
            poseStack.popPose();
        }
        for (DiningArm arm : cutlery.arms) arm.draw(poseStack, buffers, light);
        for (int i = 0; i < slots.length; i++) {
            if (cutlery.replacesFood(i)) continue;
            var stack = blockEntity.displayed(i);
            var dish = PotteryBlockEntity.servingDish(slots, i);
            if (stack.isEmpty() || dish == null) continue;
            poseStack.pushPose();
            positionDisplay(poseStack, i, dish);
            net.minecraft.client.Minecraft.getInstance().getItemRenderer().renderStatic(stack,
                    net.minecraft.world.item.ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, poseStack, buffers, blockEntity.getLevel(), i);
            poseStack.popPose();
        }
        for (Planting planting : plantings) {
            planting.drawTree(poseStack, voxel -> net.minecraft.client.Minecraft.getInstance().getBlockRenderer()
                    .renderSingleBlock(voxel, poseStack, buffers, light, OverlayTexture.NO_OVERLAY));
            if (planting.plant != null) {
                planting.positionPlant(poseStack);
                net.minecraft.client.Minecraft.getInstance().getBlockRenderer().renderSingleBlock(
                        planting.plant.defaultBlockState(), poseStack, buffers, light, OverlayTexture.NO_OVERLAY);
                if (planting.tall) {
                    poseStack.translate(0, 1, 0);
                    net.minecraft.client.Minecraft.getInstance().getBlockRenderer().renderSingleBlock(
                            planting.plant.defaultBlockState().setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER),
                            poseStack, buffers, light, OverlayTexture.NO_OVERLAY);
                }
                poseStack.popPose();
            }
        }
        poseStack.popPose();
    }
    *///?}

    static final double SERVING_CLEARANCE = 0.06;

    static float displayWidth(int slot, Pottery pottery) {
        return pottery.isPlatter() ? (float) (pottery.widestRadius() * 0.46)
                : (float) (pottery.discs().getFirst().radius() * 1.4
                * (slot >= PotteryBlockEntity.CORNERS ? PotteryBlockEntity.PLATE_SCALE : 1));
    }

    private static void positionDisplay(PoseStack pose, int slot, Pottery pottery) {
        var center = PotteryBlockEntity.servingPosition(pottery, slot);
        float width = displayWidth(slot, pottery);
        pose.translate(center.x * 32, center.y * 32 + SERVING_CLEARANCE + width / 32, center.z * 32);
        //? if >=26.1 {
        pose.rotateDegrees(com.mojang.math.Axis.XP, -90);
        //?} else
        //pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-90));
        pose.scale(width, width, width);
    }

    private static final float TREE_BLOCK_SIZE = 4.0F; // Two texture pixels in the pottery mesh's 32 units per block.
    private static final Map<MiniatureTree, Map<BlockState, List<BlockPos>>> TREE_SURFACES = new WeakHashMap<>();

    private static Map<BlockState, List<BlockPos>> visibleTreeBlocks(MiniatureTree tree) {
        Map<BlockState, List<BlockPos>> surface = new HashMap<>();
        tree.voxels().forEach((pos, state) -> {
            for (Direction face : Direction.values()) {
                BlockState neighbor = tree.voxels().get(pos.relative(face));
                if (neighbor == null || (!neighbor.canOcclude() && neighbor.getBlock() != state.getBlock())) {
                    surface.computeIfAbsent(state, ignored -> new ArrayList<>()).add(pos);
                    break;
                }
            }
        });
        return surface;
    }

    private static final class Planting {
        final Mesh soil = new Mesh();
        final int soilColor;
        final Block plant;
        final boolean tall;
        final Map<BlockState, List<BlockPos>> tree;
        //? if >=26.1
        final Map<BlockState, BlockModelRenderState> treeModels = new HashMap<>();
        final double x, y, z;
        final float scale;
        //? if >=26.1
        final BlockModelRenderState model = new BlockModelRenderState();

        //? if >=26.1
        final BlockModelRenderState upperModel = new BlockModelRenderState();

        Planting(int slot, Pottery pot, Planter planter, int soilColor) {
            var center = PotteryBlockEntity.box(slot, pot.size()).getCenter();
            this.x = center.x * 32;
            this.z = center.z * 32;
            var cavity = PotteryProfile.cavity(pot.discs());
            double rim = cavity.getLast().y();
            this.y = rim - Math.min(0.25, (rim - cavity.getFirst().y()) / 2);
            double radius = PotteryProfile.sample(cavity, this.y);
            if (slot >= PotteryBlockEntity.CORNERS) radius *= PotteryBlockEntity.PLATE_SCALE;
            Mesh.Texture texture = Mesh.Texture.DIRT;
            if (planter.soil() == Blocks.GRASS_BLOCK) {
                texture = Mesh.Texture.GRASS;
            } else if (planter.soil() == Blocks.SAND) {
                texture = Mesh.Texture.SAND;
            }
            this.soilColor = soilColor;
            this.soil.cap(this.x, this.z, this.y, radius, texture, true);
            this.soil.fitSprite();
            this.tree = planter.tree() == null ? Map.of() : TREE_SURFACES.computeIfAbsent(planter.tree(), PotteryRenderer::visibleTreeBlocks);
            this.plant = planter.tree() == null ? planter.plant() : null;
            this.tall = this.plant != null && Planter.isTall(this.plant);
            this.scale = this.plant == Blocks.CACTUS ? (float) Math.min(14, radius * 1.8) : 14;
        }

        void drawTree(PoseStack pose, Consumer<BlockState> drawBlock) {
            if (this.tree.isEmpty()) {
                return;
            }
            pose.pushPose();
            pose.translate(this.x, this.y, this.z);
            pose.scale(TREE_BLOCK_SIZE, TREE_BLOCK_SIZE, TREE_BLOCK_SIZE);
            pose.translate(-0.5, 0, -0.5);
            this.tree.forEach((state, positions) -> {
                for (BlockPos pos : positions) {
                    pose.pushPose();
                    pose.translate(pos.getX(), pos.getY(), pos.getZ());
                    drawBlock.accept(state);
                    pose.popPose();
                }
            });
            pose.popPose();
        }

        void positionPlant(PoseStack pose) {
            pose.pushPose();
            pose.translate(this.x, this.y, this.z);
            pose.scale(this.scale, this.scale, this.scale);
            pose.translate(-0.5, 0, -0.5);
        }
    }

    private static List<Planting> plantings(Pottery[] slots, PotteryBlockEntity blockEntity) {
        Planter[] planters = blockEntity.planters();
        List<Planting> result = new ArrayList<>();
        for (int i = 0; i < planters.length; i++) {
            if (planters[i] != null && slots[i] != null) {
                int color = planters[i].soil() == Blocks.GRASS_BLOCK && blockEntity.getLevel() instanceof ClientLevel level
                        ? BiomeColors.getAverageGrassColor(level, blockEntity.getBlockPos()) : 0xFFFFFF;
                result.add(new Planting(i, slots[i], planters[i], color));
            }
        }
        return result;
    }

    private static void drawSoil(List<Planting> plantings, com.mojang.blaze3d.vertex.VertexConsumer buffer, PoseStack.Pose pose, int light) {
        for (Planting planting : plantings) {
            Sprites.drawTinted(planting.soil, buffer, pose, light, planting.soilColor);
        }
    }

    private static boolean has(List<FluidDraw> draws, boolean solid) {
        for (FluidDraw draw : draws) {
            if (draw.solid == solid) {
                return true;
            }
        }
        return false;
    }

    private static void drawFluids(
            List<FluidDraw> draws, com.mojang.blaze3d.vertex.VertexConsumer buffer, PoseStack.Pose pose, int light, boolean solid
    ) {
        for (FluidDraw draw : draws) {
            if (draw.solid == solid) {
                Sprites.drawFluid(draw.mesh, buffer, pose, light, draw.sprite, draw.color);
            }
        }
    }

    private record FluidDraw(Mesh mesh, TextureAtlasSprite sprite, int color, boolean solid) {
    }

    private static boolean occupied(Pottery[] slots) {
        if (slots == null) {
            return false;
        }
        for (Pottery pottery : slots) {
            if (pottery != null) {
                return true;
            }
        }
        return false;
    }

    // Pottery is immutable. Entries go away with the loaded pots, regardless of how many are on screen.
    private final Map<Pottery, PlacedPot[]> placed = new WeakHashMap<>();

    private static final class PlacedPot {
        final PlacedFaces vessel;
        PlacedFaces lid;
        PlacedFaces paint;
        PaintAtlas.Tile tile;

        private Mesh fluid;
        private int fluidAmount;

        Mesh fluidMesh(int slot, Pottery pottery, int amount) {
            if (fluid == null || amount != fluidAmount) {
                var center = PotteryBlockEntity.box(slot, pottery.size()).getCenter();
                double x = center.x * 32, z = center.z * 32;
                Mesh mesh = new Mesh();
                mesh.cavity(x, 0, z, pottery, amount);
                if (slot >= PotteryBlockEntity.CORNERS) {
                    mesh.scaleWidth(x, z, PotteryBlockEntity.PLATE_SCALE);
                }
                fluid = mesh;
                fluidAmount = amount;
            }
            return fluid;
        }

        PlacedPot(Pottery pottery, double x, double z, double width) {
            Mesh clay = Mesh.placedVessel(x, z, pottery, width);
            vessel = clay.placedFaces();
            if (!FacePaint.EMPTY.equals(pottery.paint())) {
                paint = clay.paintSurface(x, 0, z, pottery, width).placedFaces();
                tile = PaintAtlas.acquire(pottery.paint());
            }
        }
    }

    private PlacedPot[] bodies(Pottery[] slots, boolean[] lids) {
        PlacedPot[] result = new PlacedPot[slots.length];
        for (int i = 0; i < slots.length; i++) {
            Pottery pottery = slots[i];
            if (pottery == null) continue;
            PlacedPot[] positions = placed.computeIfAbsent(pottery, unused -> new PlacedPot[PotteryBlockEntity.SLOTS]);
            if (positions[i] == null || lids[i] && positions[i].lid == null) {
                var center = PotteryBlockEntity.box(i, pottery.size()).getCenter();
                double x = center.x * 32, z = center.z * 32;
                if (positions[i] == null) {
                    double width = i >= PotteryBlockEntity.CORNERS ? PotteryBlockEntity.PLATE_SCALE : 1;
                    positions[i] = new PlacedPot(pottery, x, z, width);
                }
                if (lids[i]) {
                    var cover = pottery.cover();
                    Mesh lid = new Mesh();
                    if (cover != null) {
                        lid.cover(x, 0, z, cover, Mesh.Texture.FIRED_CLAY);
                        lid.fitSprite();
                        if (i >= PotteryBlockEntity.CORNERS) lid.scaleWidth(x, z, PotteryBlockEntity.PLATE_SCALE);
                    }
                    positions[i].lid = lid.placedFaces();
                }
            }
            result[i] = positions[i];
        }
        return result;
    }

    private static Vec3 localEye(Vec3 camera, BlockPos block) {
        return camera.subtract(block.getX(), block.getY(), block.getZ()).scale(32);
    }

    private static void drawClay(
            Vec3 eye, PlacedPot[] bodies, boolean[] lids, String[] dyes, com.mojang.blaze3d.vertex.VertexConsumer buffer, PoseStack.Pose pose, int light
    ) {
        for (int i = 0; i < bodies.length; i++) {
            PlacedPot body = bodies[i];
            if (body != null) {
                var sprite = Sprites.sprite(Sprites.clayTexture(dyes[i]));
                int tint = Sprites.dyeTint(dyes[i]);
                Sprites.drawPlacedClay(body.vessel.visibleFrom(eye), buffer, pose, light, sprite, tint);
                if (lids[i]) Sprites.drawPlacedClay(body.lid.visibleFrom(eye), buffer, pose, light, sprite, tint);
            }
        }
    }

    private static List<FluidDraw> fluids(PlacedPot[] bodies, Pottery[] slots, VesselContents[] contents) {
        List<FluidDraw> draws = new ArrayList<>();
        if (contents == null) {
            return draws;
        }
        for (int index = 0; index < slots.length && index < contents.length; index++) {
            Pottery pottery = slots[index];
            VesselContents held = contents[index];
            if (pottery == null || held == null || held.isEmpty()) {
                continue;
            }
            TextureAtlasSprite sprite = Sprites.fluid(held.fluid());
            if (sprite == null) {
                continue;
            }
            Mesh body = bodies[index].fluidMesh(index, pottery, held.amount());
            if (body.quads().isEmpty()) {
                continue;
            }
            draws.add(new FluidDraw(body, sprite, Sprites.fluidColor(held.fluid()), Sprites.fluidSolid(held.fluid())));
        }
        return draws;
    }

}
