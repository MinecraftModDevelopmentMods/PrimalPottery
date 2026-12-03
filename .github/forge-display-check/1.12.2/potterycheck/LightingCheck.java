package potterycheck;

import java.util.stream.IntStream;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

final class LightingCheck {
    // A repeatable canopy two blocks above the soil, beside the overhead light.
    static void tallTree(ItemStack stack) {
        NBTTagList tree = new NBTTagList();
        tree.appendTag(group("minecraft:log", IntStream.range(0, 15).map(y -> voxel(0, y, 0))));
        tree.appendTag(group("minecraft:leaves", IntStream.range(0, 98)
                .map(i -> voxel(i % 7 - 3, 15 + i / 49, i / 7 % 7 - 3))));
        stack.getTagCompound().setTag("tree", tree);
    }

    static void verify(Minecraft mc) {
        BlockPos pos = new BlockPos(40, 81, 0);
        IBlockState state = mc.world.getBlockState(pos);
        IBakedModel model = mc.getBlockRendererDispatcher().getModelForState(state);
        IBlockState extended = state.getBlock().getExtendedState(state, mc.world, pos);
        int canopy = mc.world.getCombinedLight(pos.up(2), 0);
        if ((canopy & 255) <= (mc.world.getCombinedLight(pos, 0) & 255)) throw new AssertionError("Missing canopy light");
        boolean wall = false, leaves = false;
        for (BakedQuad quad : model.getQuads(extended, null, 0)) {
            String sprite = quad.getSprite().getIconName();
            int[] data = quad.getVertexData();
            if (sprite.contains("leaves") && quad.getFace() == EnumFacing.DOWN) {
                if (!quad.getFormat().equals(DefaultVertexFormats.BLOCK) || data[6] != canopy)
                    throw new AssertionError("Incorrect leaf light " + data[6] + " expected " + canopy);
                leaves = true;
            }
            if (sprite.equals("primalpottery:block/fired_clay") && quad.getFace() == EnumFacing.NORTH && (byte) data[6] == 0) {
                int shade = data[3] & 255;
                if (quad.shouldApplyDiffuseLighting() || shade < 190 || shade > 215)
                    throw new AssertionError("Incorrect clay wall shade " + shade);
                wall = true;
            }
        }
        if (!leaves || !wall) throw new AssertionError("Missing lighting fixture leaves=" + leaves + " wall=" + wall);
        System.out.println("POTTERY VERIFIED canopy light and clay wall shading");
    }

    private static int voxel(int x, int y, int z) {
        return (x + 32) | ((z + 32) << 6) | (y << 12);
    }

    private static NBTTagCompound group(String block, IntStream voxels) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("block", block);
        tag.setIntArray("positions", voxels.toArray());
        return tag;
    }
}
