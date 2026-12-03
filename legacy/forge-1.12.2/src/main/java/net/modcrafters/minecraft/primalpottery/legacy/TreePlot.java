package net.modcrafters.minecraft.primalpottery.legacy;

import java.util.*;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.*;
import net.minecraft.world.chunk.IChunkProvider;

/** A private patch of soil for vanilla's 1.12 tree generators. It has no loaded chunks. */
final class TreePlot extends World {
    static final BlockPos ROOT = new BlockPos(0, 32, 0);
    private final Map<BlockPos,IBlockState> blocks = new HashMap<>();
    private boolean overflow;

    TreePlot(WorldServer context) {
        super(context.getSaveHandler(), context.getWorldInfo(), new WorldProviderSurface(), context.profiler, false);
    }
    @Override protected IChunkProvider createChunkProvider() { return null; }
    @Override protected boolean isChunkLoaded(int x, int z, boolean empty) { return false; }
    @Override public IBlockState getBlockState(BlockPos pos) {
        return blocks.getOrDefault(pos, pos.getY() < ROOT.getY() ? Blocks.DIRT.getDefaultState() : Blocks.AIR.getDefaultState());
    }
    @Override public boolean setBlockState(BlockPos pos, IBlockState state, int flags) {
        int y = pos.getY() - ROOT.getY();
        if (pos.getX() < -32 || pos.getX() >= 32 || pos.getZ() < -32 || pos.getZ() >= 32
                || y < -16 || y >= 64 || blocks.size() >= 8192 && !blocks.containsKey(pos)) {
            overflow = true;
            return false;
        }
        blocks.put(pos.toImmutable(), state);
        return true;
    }

    NBTTagList harvest() {
        if (overflow) return null;
        Map<IBlockState,List<Integer>> byState = new LinkedHashMap<>();
        blocks.forEach((pos, state) -> {
            int y = pos.getY() - ROOT.getY();
            if (y >= 0 && state.getBlock() != Blocks.AIR) {
                byState.computeIfAbsent(state, ignored -> new ArrayList<>()).add((pos.getX() + 32) | (pos.getZ() + 32) << 6 | y << 12);
            }
        });
        NBTTagList groups = new NBTTagList();
        byState.forEach((state, positions) -> {
            NBTTagCompound group = new NBTTagCompound();
            group.setString("block", state.getBlock().getRegistryName().toString());
            group.setInteger("meta", state.getBlock().getMetaFromState(state));
            group.setIntArray("positions", positions.stream().mapToInt(Integer::intValue).toArray());
            groups.appendTag(group);
        });
        return groups.hasNoTags() ? null : groups;
    }
}
