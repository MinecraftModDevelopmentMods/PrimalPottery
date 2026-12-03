package net.modcrafters.minecraft.primalpottery.legacy;

import java.util.*;
import net.minecraft.block.Block;
import net.minecraft.block.BlockSapling;
import net.minecraft.block.BlockPlanks;
import net.minecraft.block.BlockOldLog;
import net.minecraft.block.BlockOldLeaf;
import net.minecraft.block.BlockLeaves;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraft.world.gen.feature.*;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;

public final class PlanterPlants {
    private PlanterPlants() {}

    static boolean sapling(Block block) { return block instanceof BlockSapling; }
    public static boolean tall(Block block) { return block == Blocks.DOUBLE_PLANT; }
    static boolean soil(Block block) {
        return block == Blocks.DIRT || block == Blocks.GRASS || block == Blocks.SAND;
    }

    static boolean accepts(Pottery.Size size, Block block, int meta) {
        return block == Blocks.RED_FLOWER || block == Blocks.YELLOW_FLOWER || block == Blocks.SAPLING
                || block == Blocks.RED_MUSHROOM || block == Blocks.BROWN_MUSHROOM || block == Blocks.CACTUS
                || block == Blocks.DEADBUSH || block == Blocks.TALLGRASS && meta != 0
                || size == Pottery.Size.LARGE && tall(block);
    }

    private static WorldGenerator feature(int meta, Random random) {
        switch (BlockPlanks.EnumType.byMetadata(meta)) {
            case BIRCH: return new WorldGenBirchTree(false, false);
            case SPRUCE: return new WorldGenTaiga2(false);
            case DARK_OAK: return new WorldGenCanopyTree(false);
            case ACACIA: return new WorldGenSavannaTree(false);
            case JUNGLE:
                IBlockState log = Blocks.LOG.getDefaultState().withProperty(BlockOldLog.VARIANT, BlockPlanks.EnumType.JUNGLE);
                IBlockState leaves = Blocks.LEAVES.getDefaultState().withProperty(BlockOldLeaf.VARIANT, BlockPlanks.EnumType.JUNGLE)
                        .withProperty(BlockLeaves.CHECK_DECAY, false);
                return new WorldGenTrees(false, 4 + random.nextInt(7), log, leaves, false);
            default: return random.nextInt(10) == 0 ? new WorldGenBigTree(false) : new WorldGenTrees(false);
        }
    }

    static boolean grow(WorldServer world, Block block, int meta, ItemStack pot) {
        Random random = new Random(world.rand.nextLong());
        NBTTagList previous = VesselData.data(pot).getTagList("tree", 10);
        WorldGenerator feature = feature(meta, random);
        for (int attempt = 0; attempt < 4; attempt++) {
            TreePlot plot = new TreePlot(world);
            if (!feature.generate(plot, random, TreePlot.ROOT)) continue;
            NBTTagList tree = plot.harvest();
            if (tree != null && !previous.equals(tree)) {
                VesselData.data(pot).setTag("tree", tree);
                return true;
            }
        }
        return false;
    }
}
