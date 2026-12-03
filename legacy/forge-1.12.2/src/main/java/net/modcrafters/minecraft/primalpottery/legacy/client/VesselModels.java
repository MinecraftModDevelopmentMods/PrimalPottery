package net.modcrafters.minecraft.primalpottery.legacy.client;

import java.util.*;
import java.lang.ref.WeakReference;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDoublePlant;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.*;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fluids.Fluid;
import net.modcrafters.minecraft.primalpottery.legacy.PaintingRegistration;
import net.modcrafters.minecraft.primalpottery.legacy.PaintedPotEntity;
import net.modcrafters.minecraft.primalpottery.legacy.VesselData;
import net.modcrafters.minecraft.primalpottery.legacy.PlanterPlants;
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
                int[] vertices = quad.getVertexData();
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
        final NBTTagCompound tag;
        final List<BakedQuad> body, decorated;
        final int slot;
        Cached(ItemStack pot, int slot, List<BakedQuad> body, List<BakedQuad> decorated) {
            this.tag = pot.getTagCompound() == null ? null : pot.getTagCompound().copy();
            this.slot = slot;
            this.body = body;
            this.decorated = decorated;
        }
    }

    private VesselModels(ItemStack stack, int slot) { super(PaintedPotEntity.fromStack(stack), slot, 7); }
    public static List<BakedQuad> append(List<BakedQuad> body, ItemStack stack, int slot) {
        boolean lidOnly = previewLid.get() == stack;
        if (!lidOnly && !VesselData.hasExtras(stack)) return body;
        synchronized (CACHE) {
            Cached cached = CACHE.get(stack);
            if (cached != null && cached.slot == slot && cached.body == body && Objects.equals(cached.tag, stack.getTagCompound())) return cached.decorated;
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
        return Minecraft.getMinecraft().getTextureMapBlocks().getAtlasSprite(id.toString());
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
                ResourceLocation texture = fluid.getStill();
                if (texture != null) {
                    int color = fluid == net.minecraftforge.fluids.FluidRegistry.WATER ? 0x3f76e4 : fluid.getColor();
                    surface(sprite(texture), color, VesselData.amount(stack), false);
                }
            }
            return;
        }
        boolean grass = soil == Blocks.GRASS;
        String texture = grass ? "grass_top" : soil == Blocks.SAND ? "sand" : "dirt";
        double ground = surface(sprite(new ResourceLocation("minecraft", "blocks/" + texture)), grass ? 0x78a753 : -1, 0, true);
        Block plant = VesselData.plant(stack);
        if (plant == Blocks.AIR) return;
        if (stack.getTagCompound().hasKey("tree", 9)) {
            tree(stack, ground);
            return;
        }
        IBlockState state = plant.getStateFromMeta(stack.getTagCompound().getInteger("plant_meta"));
        double size = plant == Blocks.CACTUS ? Math.min(14, radiusAt(ground) * 1.8) * scale : 14 * scale;
        model(state, x - size / 2, ground, z - size / 2, size, null, null);
        if (PlanterPlants.tall(plant)) {
            model(state.withProperty(BlockDoublePlant.HALF, BlockDoublePlant.EnumBlockHalf.UPPER),
                    x - size / 2, ground + size, z - size / 2, size, null, null);
        }
    }
    private void tree(ItemStack stack, double ground) {
        Map<BlockPos, IBlockState> voxels = new HashMap<>();
        NBTTagList groups = stack.getTagCompound().getTagList("tree", 10);
        for (int i = 0; i < groups.tagCount(); i++) {
            NBTTagCompound group = groups.getCompoundTagAt(i);
            Block block = Block.getBlockFromName(group.getString("block"));
            if (block == null || block == Blocks.AIR) continue;
            IBlockState state = block.getStateFromMeta(group.getInteger("meta"));
            int[] positions = group.getIntArray("positions");
            if (positions.length > 8192 - voxels.size()) return;
            for (int pos : positions) {
                if (pos >= 0 && pos < (1 << 18)) voxels.put(new BlockPos((pos & 63) - 32, pos >>> 12, ((pos >>> 6) & 63) - 32), state);
            }
        }
        double size = 4 * scale;
        voxels.forEach((pos, state) -> model(state, x + (pos.getX() - .5) * size,
                ground + pos.getY() * size, z + (pos.getZ() - .5) * size, size, voxels, pos));
    }

    private void model(IBlockState state, double bx, double by, double bz, double size,
            Map<BlockPos, IBlockState> tree, BlockPos pos) {
        IBakedModel model = Minecraft.getMinecraft().getBlockRendererDispatcher().getModelForState(state);
        boolean visible = tree == null;
        for (EnumFacing face : EnumFacing.values()) {
            IBlockState neighbor = tree == null ? null : tree.get(pos.offset(face));
            if (neighbor != null && (neighbor.isOpaqueCube() || neighbor.getBlock() == state.getBlock())) continue;
            visible = true;
            appendModel(model.getQuads(state, face, 42L), state, bx, by, bz, size);
        }
        if (visible) appendModel(model.getQuads(state, null, 42L), state, bx, by, bz, size);
    }
    private void appendModel(List<BakedQuad> source, IBlockState state, double bx, double by, double bz, double size) {
        for (BakedQuad quad : source) {
            int tint = quad.hasTintIndex() ? Minecraft.getMinecraft().getBlockColors().colorMultiplier(state, null, null, quad.getTintIndex()) : -1;
            int[] data = transform(quad.getVertexData(), bx, by, bz, size, tint);
            faces.add(new BakedQuad(data, -1, quad.getFace(), quad.getSprite(), quad.shouldApplyDiffuseLighting(), quad.getFormat()));
        }
    }
    @Override protected float u(TextureAtlasSprite sprite, double pixel) { return sprite.getInterpolatedU(pixel); }
    @Override protected float v(TextureAtlasSprite sprite, double pixel) { return sprite.getInterpolatedV(pixel); }
    @Override protected BakedQuad makeQuad(int[] vertices, TextureAtlasSprite sprite, double nx, double ny, double nz) {
        return new BakedQuad(vertices, -1, EnumFacing.getFacingFromVector((float) nx, (float) ny, (float) nz),
                sprite, true, DefaultVertexFormats.ITEM);
    }
}
