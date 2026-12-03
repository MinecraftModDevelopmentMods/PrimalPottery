package net.modcrafters.minecraft.primalpottery.forge;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import javax.annotation.Nullable;

/** Above-ground block states placed by the sapling's worldgen feature, in generator coordinates. */
public final class MiniatureTree {
    static final int LIMIT = 8192;
    private final Map<BlockPos, BlockState> voxels;

    MiniatureTree(Map<BlockPos, BlockState> voxels) {
        this.voxels = Map.copyOf(voxels);
    }

    public Map<BlockPos, BlockState> voxels() {
        return this.voxels;
    }

    public static boolean isSapling(Block block) {
        return block instanceof SaplingBlock || block == Blocks.AZALEA || block == Blocks.FLOWERING_AZALEA;
    }

    public static @Nullable MiniatureTree grow(ServerLevel level, Block plant) {
        return grow(level, plant, null);
    }

    public static @Nullable MiniatureTree grow(ServerLevel level, Block plant, @Nullable MiniatureTree previous) {
        RandomSource random = RandomSource.create(level.getRandom().nextLong());
        var key = switch (BuiltInRegistries.BLOCK.getKey(plant).getPath()) {
            case "oak_sapling" -> random.nextInt(10) == 0 ? TreeFeatures.FANCY_OAK : TreeFeatures.OAK;
            case "birch_sapling" -> TreeFeatures.BIRCH;
            case "spruce_sapling" -> TreeFeatures.SPRUCE;
            case "jungle_sapling" -> TreeFeatures.JUNGLE_TREE_NO_VINE;
            case "dark_oak_sapling" -> TreeFeatures.DARK_OAK;
            case "acacia_sapling" -> TreeFeatures.ACACIA;
            case "cherry_sapling" -> TreeFeatures.CHERRY;
            case "mangrove_propagule" -> random.nextFloat() < 0.85F ? TreeFeatures.TALL_MANGROVE : TreeFeatures.MANGROVE;
            case "azalea", "flowering_azalea" -> TreeFeatures.AZALEA_TREE;
            default -> null;
        };
        if (key == null) {
            return null;
        }
        var feature = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).getHolder(key);
        if (feature.isEmpty()) {
            return null;
        }
        for (int attempt = 0; attempt < 4; attempt++) {
            TreePlot plot = new TreePlot(level, random);
            if (feature.get().value().place(plot, level.getChunkSource().getGenerator(), random, BlockPos.ZERO)) {
                MiniatureTree tree = plot.harvest();
                if (tree != null && (previous == null || !tree.voxels.equals(previous.voxels))) {
                    return tree;
                }
            }
        }
        return null;
    }

    ListTag save() {
        Map<BlockState, List<Integer>> groups = new HashMap<>();
        this.voxels.forEach((pos, state) -> groups.computeIfAbsent(state, ignored -> new ArrayList<>())
                .add((pos.getX() + 32) | ((pos.getZ() + 32) << 6) | (pos.getY() << 12)));
        ListTag list = new ListTag();
        groups.forEach((state, positions) -> {
            CompoundTag group = new CompoundTag();
            group.putString("block", BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
            CompoundTag properties = new CompoundTag();
            for (Property<?> property : state.getProperties()) {
                properties.putString(property.getName(), propertyValue(state, property));
            }
            if (!properties.isEmpty()) {
                group.put("properties", properties);
            }
            group.putIntArray("positions", positions.stream().mapToInt(Integer::intValue).toArray());
            list.add(group);
        });
        return list;
    }

    private static <T extends Comparable<T>> String propertyValue(BlockState state, Property<T> property) {
        return property.getName(state.getValue(property));
    }

    private static <T extends Comparable<T>> BlockState withProperty(BlockState state, Property<T> property, String value) {
        return property.getValue(value).map(parsed -> state.setValue(property, parsed)).orElse(state);
    }

    public static @Nullable MiniatureTree load(ListTag list) {
        Map<BlockPos, BlockState> voxels = new HashMap<>();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag group = list.getCompound(i);
            ResourceLocation id = ResourceLocation.tryParse(group.getString("block"));
            if (id == null || !BuiltInRegistries.BLOCK.containsKey(id)) {
                continue;
            }
            BlockState state = BuiltInRegistries.BLOCK.get(id).defaultBlockState();
            int[] positions = group.getIntArray("positions");
            CompoundTag properties = group.getCompound("properties");
            for (Property<?> property : state.getProperties()) {
                if (properties.contains(property.getName())) {
                    state = withProperty(state, property, properties.getString(property.getName()));
                }
            }
            if (positions.length > LIMIT - voxels.size()) {
                return null;
            }
            for (int p : positions) {
                if (p >= 0 && p < (1 << 18) && !state.isAir()) {
                    voxels.put(new BlockPos((p & 63) - 32, p >> 12, ((p >> 6) & 63) - 32), state);
                }
            }
        }
        return voxels.isEmpty() ? null : new MiniatureTree(voxels);
    }
}
