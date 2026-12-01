package net.modcrafters.minecraft.primalpottery.pottery;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkSource;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.ticks.BlackholeTickAccess;
import net.minecraft.world.ticks.LevelTickAccess;
import org.jspecify.annotations.Nullable;

/** A flat, private patch of soil for one vanilla feature invocation. All block writes are local. */
final class TreePlot implements WorldGenLevel {
    private final ServerLevel context;
    private final RandomSource random;
    private final Map<BlockPos, BlockState> blocks = new HashMap<>();
    private boolean overflow;

    TreePlot(ServerLevel context, RandomSource random) {
        this.context = context;
        this.random = random;
    }

    @Nullable MiniatureTree harvest() {
        Map<BlockPos, BlockState> visible = new HashMap<>();
        this.blocks.forEach((pos, state) -> {
            if (pos.getY() >= 0 && !state.isAir()) {
                visible.put(pos, state);
            }
        });
        return this.overflow || visible.isEmpty() ? null : new MiniatureTree(visible);
    }

    @Override
    public BlockState getBlockState(BlockPos pos) {
        return this.blocks.getOrDefault(pos, pos.getY() < 0 ? Blocks.DIRT.defaultBlockState() : Blocks.AIR.defaultBlockState());
    }

    @Override
    public boolean setBlock(BlockPos pos, BlockState state, int flags, int recursion) {
        if (pos.getX() < -32 || pos.getX() >= 32 || pos.getZ() < -32 || pos.getZ() >= 32
                || pos.getY() < -16 || pos.getY() >= 64 || this.blocks.size() >= MiniatureTree.LIMIT && !this.blocks.containsKey(pos)) {
            this.overflow = true;
            return false;
        }
        this.blocks.put(pos.immutable(), state);
        return true;
    }

    @Override
    public boolean removeBlock(BlockPos pos, boolean moving) {
        return this.setBlock(pos, Blocks.AIR.defaultBlockState(), 0);
    }

    @Override
    public boolean destroyBlock(BlockPos pos, boolean drops, @Nullable Entity breaker, int recursion) {
        return this.removeBlock(pos, false);
    }

    @Override
    public boolean isStateAtPosition(BlockPos pos, Predicate<BlockState> predicate) {
        return predicate.test(this.getBlockState(pos));
    }

    @Override
    public boolean isFluidAtPosition(BlockPos pos, Predicate<FluidState> predicate) {
        return predicate.test(this.getFluidState(pos));
    }

    @Override
    public FluidState getFluidState(BlockPos pos) {
        return this.getBlockState(pos).getFluidState();
    }

    @Override
    public int getHeight(Heightmap.Types type, int x, int z) {
        for (int y = 63; y >= 0; y--) {
            if (type.isOpaque().test(this.getBlockState(new BlockPos(x, y, z)))) {
                return y + 1;
            }
        }
        return 0;
    }

    @Override
    public List<Entity> getEntities(@Nullable Entity except, AABB bounds, Predicate<? super Entity> filter) {
        return List.of();
    }

    @Override
    public <T extends Entity> List<T> getEntities(EntityTypeTest<Entity, T> type, AABB bounds, Predicate<? super T> filter) {
        return List.of();
    }

    //? if >=26.1 {
    @Override
    public int getMinY() { return -16; }

    @Override
    public net.minecraft.world.attribute.EnvironmentAttributeReader environmentAttributes() {
        return this.context.environmentAttributes();
    }

    @Override
    public void playSound(@Nullable Entity entity, BlockPos pos, SoundEvent sound, SoundSource source, float volume, float pitch) {}

    @Override
    public void levelEvent(@Nullable Entity entity, int type, BlockPos pos, int data) {}
    //?} else {
    /*@Override
    public int getMinBuildHeight() { return -16; }

    @Override
    public float getShade(net.minecraft.core.Direction direction, boolean shade) { return 1; }

    @Override
    public void playSound(@Nullable Player player, BlockPos pos, SoundEvent sound, SoundSource source, float volume, float pitch) {}

    @Override
    public void levelEvent(@Nullable Player player, int type, BlockPos pos, int data) {}
    *///?}

    @Override
    public void gameEvent(Holder<GameEvent> event, Vec3 position, GameEvent.Context context) {}

    @Override
    public void addParticle(ParticleOptions particle, double x, double y, double z, double dx, double dy, double dz) {}

    @Override
    public int getHeight() {
        return 80;
    }

    @Override
    public RandomSource getRandom() {
        return this.random;
    }

    @Override
    public long getSeed() {
        return this.context.getSeed();
    }

    @Override
    public long nextSubTickCount() {
        return 0;
    }

    @Override
    public List<? extends Player> players() {
        return List.of();
    }

    @Override
    public boolean addFreshEntity(Entity entity) {
        return false;
    }

    @Override
    public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
        return null;
    }

    @Override
    public @Nullable ChunkAccess getChunk(int x, int z, ChunkStatus status, boolean create) {
        return null;
    }

    @Override
    public boolean hasChunk(int x, int z) {
        return false;
    }

    @Override
    public int getSkyDarken() {
        return 0;
    }

    @Override
    public int getSeaLevel() {
        return 0;
    }

    @Override
    public boolean isClientSide() {
        return false;
    }

    @Override
    public LevelTickAccess<Block> getBlockTicks() {
        return BlackholeTickAccess.emptyLevelList();
    }

    @Override
    public LevelTickAccess<Fluid> getFluidTicks() {
        return BlackholeTickAccess.emptyLevelList();
    }

    @Override
    public ServerLevel getLevel() {
        return this.context;
    }

    @Override
    public MinecraftServer getServer() {
        return this.context.getServer();
    }

    @Override
    public ChunkSource getChunkSource() {
        return this.context.getChunkSource();
    }

    @Override
    public LevelData getLevelData() {
        return this.context.getLevelData();
    }

    @Override
    public DifficultyInstance getCurrentDifficultyAt(BlockPos pos) {
        return new DifficultyInstance(this.context.getDifficulty(), 0, 0, 0);
    }

    @Override
    public RegistryAccess registryAccess() {
        return this.context.registryAccess();
    }

    @Override
    public FeatureFlagSet enabledFeatures() {
        return this.context.enabledFeatures();
    }

    @Override
    public BiomeManager getBiomeManager() {
        return this.context.getBiomeManager();
    }

    @Override
    public Holder<Biome> getUncachedNoiseBiome(int x, int y, int z) {
        return this.context.getUncachedNoiseBiome(x, y, z);
    }

    @Override
    public DimensionType dimensionType() {
        return this.context.dimensionType();
    }

    @Override
    public WorldBorder getWorldBorder() {
        return this.context.getWorldBorder();
    }

    @Override
    public LevelLightEngine getLightEngine() {
        return this.context.getLightEngine();
    }
}
