package net.modcrafters.minecraft.primalpottery.pottery;

import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FlowerPotBlock;
import org.jspecify.annotations.Nullable;

/** The substrate and optional plant in one placed pottery slot. */
public record Planter(Block soil, @Nullable Block plant, @Nullable MiniatureTree tree) {
    public Planter(Block soil, @Nullable Block plant) {
        this(soil, plant, null);
    }

    private static final class Flowers {
        static final Set<Block> ACCEPTED = BuiltInRegistries.BLOCK.stream()
                .filter(block -> block instanceof FlowerPotBlock && "minecraft".equals(BuiltInRegistries.BLOCK.getKey(block).getNamespace()))
                .map(block -> ((FlowerPotBlock) block).getPotted())
                .filter(block -> block != Blocks.AIR)
                .collect(Collectors.toUnmodifiableSet());
    }

    public static boolean isTall(Block block) {
        var state = block.defaultBlockState();
        return state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
                && (state.is(BlockTags.FLOWERS) || block == Blocks.TALL_GRASS || block == Blocks.LARGE_FERN);
    }

    public static boolean acceptsPlant(Pottery.Size size, Block block) {
        return block == Blocks.SHORT_GRASS || Flowers.ACCEPTED.contains(block) || size == Pottery.Size.LARGE && isTall(block);
    }

    public static boolean isSoil(Block block) {
        return block == Blocks.DIRT || block == Blocks.GRASS_BLOCK || block == Blocks.SAND;
    }

    public static boolean fits(Pottery pot) {
        return pot.classify().volume() >= minimumCapacity(pot.size());
    }

    public static int minimumCapacity(Pottery.Size size) {
        return size == Pottery.Size.LARGE ? 1000 : 250;
    }

    public void save(CompoundTag tag) {
        tag.putString("soil", BuiltInRegistries.BLOCK.getKey(this.soil).toString());
        if (this.tree != null) {
            tag.put("tree", this.tree.save());
        }
        if (this.plant != null) {
            tag.putString("plant", BuiltInRegistries.BLOCK.getKey(this.plant).toString());
        }
    }

    public static @Nullable Planter load(CompoundTag tag, Pottery.Size size) {
        Block soil = block(tag, "soil");
        if (!isSoil(soil)) {
            return null;
        }
        Block plant = block(tag, "plant");
        if (!acceptsPlant(size, plant)) {
            return new Planter(soil, null);
        }
        MiniatureTree tree = size == Pottery.Size.LARGE && MiniatureTree.isSapling(plant) && tag.contains("tree")
                ? MiniatureTree.load(Nbt.list(tag, "tree")) : null;
        return new Planter(soil, plant, tree);
    }

    private static Block block(CompoundTag tag, String key) {
        String name = Nbt.getString(tag, key);
        Identifier id = name.isEmpty() ? null : Identifier.tryParse(name);
        if (id == null || !BuiltInRegistries.BLOCK.containsKey(id)) {
            return Blocks.AIR;
        }
        //? if >=26.1 {
        return BuiltInRegistries.BLOCK.getValue(id);
        //?} else
        //return BuiltInRegistries.BLOCK.get(id);
    }
}
