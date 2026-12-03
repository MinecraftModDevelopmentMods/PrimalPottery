package net.modcrafters.minecraft.primalpottery.forge.client;

import java.util.*;
import java.lang.ref.WeakReference;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.modcrafters.minecraft.primalpottery.forge.MiniatureTree;
import net.modcrafters.minecraft.primalpottery.forge.PaintingRegistration;
import net.modcrafters.minecraft.primalpottery.forge.PaintedPotEntity;
import net.modcrafters.minecraft.primalpottery.forge.VesselData;
import net.modcrafters.minecraft.primalpottery.forge.PlanterPlants;
import net.modcrafters.minecraft.primalpottery.vessel.VesselMesh;
import net.modcrafters.minecraft.primalpottery.vessel.VesselPreviewFrame;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryLayout;

public final class VesselModels extends VesselMesh<BakedQuad, TextureAtlasSprite> {
    // A screen owns its lid-only preview stack. World and inventory models always use their complete vessel.
    private static volatile WeakReference<ItemStack> previewLid = new WeakReference<>(null);

    static ItemStack detachedLid(ItemStack vessel) {
        ItemStack lid = vessel.copy();
        previewLid = new WeakReference<>(lid);
        return lid;
    }

    static VesselPreviewFrame frame(ItemStack pot) {
        boolean planted = VesselData.planted(pot);
        double radius = 0, height = 0;
        if (planted) {
            for (BakedQuad quad : append(Collections.emptyList(), pot, PotteryLayout.CENTER)) {
                int[] vertices = quad.getVertices();
                for (int i = 0; i < vertices.length; i += vertices.length / 4) {
                    double x = Float.intBitsToFloat(vertices[i]) - .5;
                    double z = Float.intBitsToFloat(vertices[i + 2]) - .5;
                    radius = Math.max(radius, 32 * Math.hypot(x, z));
                    height = Math.max(height, 32 * Float.intBitsToFloat(vertices[i + 1]));
                }
            }
        }
        return new VesselPreviewFrame(PaintedPotEntity.fromStack(pot), radius, height, planted);
    }

    private static final Map<ItemStack, Cached> CACHE = new WeakHashMap<>();
    private static final class Cached {
        final CompoundTag tag;
        final List<BakedQuad> body, decorated;
        final int slot;
        Cached(ItemStack pot, int slot, List<BakedQuad> body, List<BakedQuad> decorated) {
            this.tag = pot.getTag() == null ? null : pot.getTag().copy();
            this.slot = slot;
            this.body = body;
            this.decorated = decorated;
        }
    }

    private VesselModels(ItemStack stack, int slot) { super(PaintedPotEntity.fromStack(stack), slot, 8); }
    public static List<BakedQuad> append(List<BakedQuad> body, ItemStack stack, int slot) {
        boolean lidOnly = previewLid.get() == stack;
        if (!lidOnly && !VesselData.hasExtras(stack)) return body;
        synchronized (CACHE) {
            Cached cached = CACHE.get(stack);
            if (cached != null && cached.slot == slot && cached.body == body && Objects.equals(cached.tag, stack.getTag())) return cached.decorated;
            VesselModels mesh = new VesselModels(stack, slot);
            if (lidOnly) {
                mesh.lid(stack, true);
            } else {
                mesh.faces.addAll(body);
                mesh.decorate(stack);
            }
            List<BakedQuad> decorated = Collections.unmodifiableList(mesh.faces);
            CACHE.put(stack, new Cached(stack, slot, body, decorated));
            return decorated;
        }
    }

    private static TextureAtlasSprite sprite(ResourceLocation id) {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(id);
    }

    private void lid(ItemStack stack, boolean beside) {
        int tint = PaintingRegistration.tint(stack);
        lid(sprite(new ResourceLocation("primalpottery", tint == -1 ? "block/fired_clay" : "block/dyed_clay")), tint, beside);
    }

    private void decorate(ItemStack stack) {
        if (VesselData.lid(stack)) {
            lid(stack, false);
            return;
        }
        Block soil = VesselData.soil(stack);
        if (soil == Blocks.AIR) {
            Fluid fluid = VesselData.fluid(stack);
            if (fluid != null) {
                ResourceLocation texture = IClientFluidTypeExtensions.of(fluid).getStillTexture();
                if (texture != null) {
                    int color = IClientFluidTypeExtensions.of(fluid).getTintColor();
                    surface(sprite(texture), color, VesselData.amount(stack), false);
                }
            }
            return;
        }
        boolean grass = soil == Blocks.GRASS_BLOCK;
        String texture = grass ? "grass_block_top" : soil == Blocks.SAND ? "sand" : "dirt";
        double ground = surface(sprite(new ResourceLocation("minecraft", "block/" + texture)), grass ? 0x78a753 : -1, 0, true);
        Block plant = VesselData.plant(stack);
        if (plant == Blocks.AIR) return;
        if (stack.getTag().contains("tree", 9)) {
            tree(stack, ground);
            return;
        }
        BlockState state = plant.defaultBlockState();
        double size = plant == Blocks.CACTUS ? Math.min(14, radiusAt(ground) * 1.8) * scale : 14 * scale;
        model(state, x - size / 2, ground, z - size / 2, size, null, null);
        if (PlanterPlants.tall(plant)) {
            model(state.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER),
                    x - size / 2, ground + size, z - size / 2, size, null, null);
        }
    }
    private void tree(ItemStack stack, double ground) {
        MiniatureTree tree = MiniatureTree.load(stack.getTag().getList("tree", 10));
        if (tree == null) return;
        Map<BlockPos, BlockState> voxels = tree.voxels();
        double size = 4 * scale;
        voxels.forEach((pos, state) -> model(state, x + (pos.getX() - .5) * size,
                ground + pos.getY() * size, z + (pos.getZ() - .5) * size, size, voxels, pos));
    }

    private void model(BlockState state, double bx, double by, double bz, double size,
            Map<BlockPos, BlockState> tree, BlockPos pos) {
        BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
        boolean visible = tree == null;
        for (Direction face : Direction.values()) {
            BlockState neighbor = tree == null ? null : tree.get(pos.relative(face));
            if (neighbor != null && (neighbor.canOcclude() || neighbor.getBlock() == state.getBlock())) continue;
            visible = true;
            appendModel(model.getQuads(state, face, RandomSource.create(42)), state, bx, by, bz, size);
        }
        if (visible) appendModel(model.getQuads(state, null, RandomSource.create(42)), state, bx, by, bz, size);
    }
    private void appendModel(List<BakedQuad> source, BlockState state, double bx, double by, double bz, double size) {
        if (source.isEmpty()) return;
        BlockPos cell = BlockPos.containing(bx + size / 2, by + size / 2, bz + size / 2);
        for (BakedQuad quad : source) {
            int tint = quad.isTinted() ? Minecraft.getInstance().getBlockColors().getColor(state, null, null, quad.getTintIndex()) : -1;
            int[] data = transform(quad.getVertices(), bx, by, bz, size, tint);
            faces.add(new PlantQuad(data, quad, cell));
        }
    }
    @Override protected float u(TextureAtlasSprite sprite, double pixel) { return sprite.getU(pixel); }
    @Override protected float v(TextureAtlasSprite sprite, double pixel) { return sprite.getV(pixel); }
    @Override protected BakedQuad makeQuad(int[] vertices, TextureAtlasSprite sprite, double nx, double ny, double nz) {
        return new BakedQuad(vertices, -1, Direction.getNearest((float) nx, (float) ny, (float) nz),
                sprite, true, false);
    }
}
