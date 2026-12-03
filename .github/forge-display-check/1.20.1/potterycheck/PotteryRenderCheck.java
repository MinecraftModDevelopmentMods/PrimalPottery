package potterycheck;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.model.IQuadTransformer;
import net.modcrafters.minecraft.primalpottery.forge.PaintedPotEntity;
import org.joml.Vector3f;

final class PotteryRenderCheck {
    static void verify(Minecraft client) {
        for (int slot = 2; slot <= 6; slot++) checkIcon(client, client.player.getInventory().getItem(slot));

        BlockPos pos = new BlockPos(40, 81, 0);
        var planter = (PaintedPotEntity) client.level.getBlockEntity(pos);
        var state = client.level.getBlockState(pos);
        if (state.getShadeBrightness(client.level, pos) < 1) throw new AssertionError("Large planter casts a full-cube shadow");
        var model = client.getBlockRenderer().getBlockModel(state);
        var data = model.getModelData(client.level, pos, state, planter.getModelData());
        boolean underside = false, wall = false;
        for (var quad : model.getQuads(state, null, RandomSource.create(42), data, null)) {
            String texture = quad.getSprite().contents().name().getPath();
            if (texture.endsWith("_leaves") && quad.getDirection() == Direction.DOWN) {
                underside = true;
                if (quad.hasAmbientOcclusion() || LightTexture.sky(quad.getVertices()[IQuadTransformer.UV2]) == 0) {
                    throw new AssertionError("Sunlit miniature leaves sampled the dark support");
                }
            }
            int normalX = (byte) quad.getVertices()[IQuadTransformer.NORMAL];
            if (texture.equals("block/fired_clay") && quad.getDirection() == Direction.NORTH && normalX == 0) {
                wall = true;
                int brightness = quad.getVertices()[IQuadTransformer.COLOR] & 255;
                if (quad.isShade() || quad.hasAmbientOcclusion() || brightness < 190 || brightness > 215) {
                    throw new AssertionError("Inconsistent directional shade on north wall: " + brightness);
                }
            }
        }
        if (!underside || !wall) throw new AssertionError("Missing tree or clay in reference scene");
        System.out.println("POTTERY VERIFIED icon bounds, canopy light and curved clay shading after reload");
    }

    private static void checkIcon(Minecraft client, ItemStack stack) {
        var model = client.getItemRenderer().getModel(stack, client.level, client.player, 0);
        PoseStack pose = new PoseStack();
        model = model.applyTransform(ItemDisplayContext.GUI, pose, false);
        pose.translate(-.5f, -.5f, -.5f);
        var quads = model.getQuads(null, null, RandomSource.create(42));
        if (stack.isEmpty() || quads.isEmpty()) throw new AssertionError("Missing inventory model for " + stack);
        Vector3f point = new Vector3f();
        for (var quad : quads) {
            int[] vertices = quad.getVertices();
            for (int i = 0; i < vertices.length; i += IQuadTransformer.STRIDE) {
                point.set(Float.intBitsToFloat(vertices[i]), Float.intBitsToFloat(vertices[i + 1]), Float.intBitsToFloat(vertices[i + 2]));
                pose.last().pose().transformPosition(point);
                if (Math.max(Math.abs(point.x), Math.abs(point.y)) * 16 > 7.001f) {
                    throw new AssertionError("Inventory icon crossed its one-pixel margin: " + stack);
                }
            }
        }
    }
}
