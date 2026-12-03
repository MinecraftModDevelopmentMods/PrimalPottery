package net.modcrafters.minecraft.primalpottery.forge;

import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;

public final class PlanterPlants {
    private PlanterPlants() {}

    private static final class Flowers {
        static final Set<Block> POTTED = BuiltInRegistries.BLOCK.stream()
                .filter(block -> block instanceof FlowerPotBlock && BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals("minecraft"))
                .map(block -> ((FlowerPotBlock) block).getContent())
                .filter(block -> block != Blocks.AIR).collect(Collectors.toSet());
    }
    public static boolean tall(Block block) {
        return block.defaultBlockState().hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
                && (block.defaultBlockState().is(BlockTags.FLOWERS) || block == Blocks.TALL_GRASS || block == Blocks.LARGE_FERN);
    }
    static boolean soil(Block block) {
        return block == Blocks.DIRT || block == Blocks.GRASS_BLOCK || block == Blocks.SAND;
    }

    static boolean accepts(Pottery.Size size, Block block) {
        return block == Blocks.GRASS || Flowers.POTTED.contains(block) || size == Pottery.Size.LARGE && tall(block);
    }
    static boolean sapling(Block block) { return MiniatureTree.isSapling(block); }
    static boolean grow(ServerLevel level, Block block, ItemStack stack) {
        MiniatureTree previous = MiniatureTree.load(stack.getOrCreateTag().getList("tree", 10));
        MiniatureTree tree = MiniatureTree.grow(level, block, previous);
        if (tree == null) return false;
        stack.getOrCreateTag().put("tree", tree.save());
        return true;
    }
}
