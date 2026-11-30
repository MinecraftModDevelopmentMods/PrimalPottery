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
import net.modcrafters.minecraft.primalpottery.pottery.VesselContents;
import net.minecraft.world.phys.AABB;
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

    public PotteryRenderer(BlockEntityRendererProvider.Context context) {
        this.models = context.blockModelResolver();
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
        List<FluidDraw> draws = fluids(state.slots, state.contents);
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
                    net.minecraft.client.renderer.rendertype.RenderTypes.entitySolid(Sprites.blocks()),
                    (pose, buffer) -> {
                        drawClay(state.slots, state.lids, state.dyes, buffer, pose, state.lightCoords);
                        drawSoil(state.plantings, buffer, pose, state.lightCoords);
                        drawFluids(draws, buffer, pose, state.lightCoords, true);
                    }
            );
        }
        if (translucent) {
            collector.submitCustomGeometry(
                    poseStack,
                    net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucent(Sprites.blocks()),
                    (pose, buffer) -> drawFluids(draws, buffer, pose, state.lightCoords, false)
            );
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
        private List<Planting> plantings = List.of();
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
        List<Planting> plantings = plantings(blockEntity.slots(), blockEntity);
        List<FluidDraw> draws = fluids(blockEntity.slots(), blockEntity.contents());
        boolean solidFluid = has(draws, true);
        boolean translucent = has(draws, false);
        if (!occupied(blockEntity.slots()) && !solidFluid && !translucent) {
            return;
        }
        poseStack.pushPose();
        poseStack.scale(1 / 32.0F, 1 / 32.0F, 1 / 32.0F);
        if (occupied(blockEntity.slots()) || solidFluid) {
            var buffer = buffers.getBuffer(net.minecraft.client.renderer.RenderType.entitySolid(Sprites.blocks()));
            drawClay(blockEntity.slots(), blockEntity.lids(), blockEntity.dyes(), buffer, poseStack.last(), light);
            drawSoil(plantings, buffer, poseStack.last(), light);
            drawFluids(draws, buffer, poseStack.last(), light, true);
        }
        if (translucent) {
            var buffer = buffers.getBuffer(net.minecraft.client.renderer.RenderType.entityTranslucent(Sprites.blocks()));
            drawFluids(draws, buffer, poseStack.last(), light, false);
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

    private static void drawClay(
            Pottery[] slots, boolean[] lids, String[] dyes, com.mojang.blaze3d.vertex.VertexConsumer buffer, PoseStack.Pose pose, int light
    ) {
        if (slots == null) {
            return;
        }
        for (int index = 0; index < slots.length; index++) {
            Pottery pottery = slots[index];
            if (pottery == null) {
                continue;
            }
            String dye = dyes != null && index < dyes.length ? dyes[index] : null;
            Identifier texture = Sprites.clayTexture(dye);
            int color = Sprites.dyeTint(dye);
            AABB box = PotteryBlockEntity.box(index, pottery.size());
            double x = box.getCenter().x * 32;
            double z = box.getCenter().z * 32;
            Mesh vessel = new Mesh();
            vessel.vessel(x, 0, z, pottery.discs(), Mesh.Texture.FIRED_CLAY);
            vessel.fitSprite();
            boolean closed = lids != null && index < lids.length && lids[index];
            Pottery.Cover cover = closed ? pottery.cover() : null;
            Mesh lid = null;
            if (cover != null) {
                lid = new Mesh();
                lid.cover(x, 0, z, cover, Mesh.Texture.FIRED_CLAY);
                lid.fitSprite();
            }
            Sprites.draw(vessel, lid, buffer, pose, light, texture, color);
        }
    }

    private static List<FluidDraw> fluids(Pottery[] slots, VesselContents[] contents) {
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
            Mesh body = new Mesh();
            AABB box = PotteryBlockEntity.box(index, pottery.size());
            body.cavity(box.getCenter().x * 32, 0, box.getCenter().z * 32, pottery, held.amount());
            if (body.quads().isEmpty()) {
                continue;
            }
            draws.add(new FluidDraw(body, sprite, Sprites.fluidColor(held.fluid()), Sprites.fluidSolid(held.fluid())));
        }
        return draws;
    }

}
