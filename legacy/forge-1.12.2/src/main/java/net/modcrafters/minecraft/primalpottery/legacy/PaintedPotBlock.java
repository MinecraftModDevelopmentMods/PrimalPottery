package net.modcrafters.minecraft.primalpottery.legacy;

import net.minecraft.block.Block;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.ChunkCache;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.property.ExtendedBlockState;
import net.minecraftforge.common.property.IExtendedBlockState;
import net.minecraftforge.common.property.IUnlistedProperty;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.legacy.dining.Dining;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryLayout;

public final class PaintedPotBlock extends Block implements ITileEntityProvider {
    public static final IUnlistedProperty<Pottery> PROFILE = new IUnlistedProperty<Pottery>() {
        public String getName() { return "profile"; }
        public Class<Pottery> getType() { return Pottery.class; }
        public boolean isValid(Pottery pot) { return pot != null; }
        public String valueToString(Pottery pot) { return pot.cacheKey(); }
    };
    public static final IUnlistedProperty<PotteryLayout> LAYOUT = new IUnlistedProperty<PotteryLayout>() {
        public String getName() { return "layout"; }
        public Class<PotteryLayout> getType() { return PotteryLayout.class; }
        public boolean isValid(PotteryLayout layout) { return layout != null; }
        public String valueToString(PotteryLayout layout) { return Integer.toString(layout.count()); }
    };
    public static final IUnlistedProperty<ItemStack[]> STACKS = new IUnlistedProperty<ItemStack[]>() {
        public String getName() { return "vessels"; }
        public Class<ItemStack[]> getType() { return ItemStack[].class; }
        public boolean isValid(ItemStack[] stacks) { return stacks != null; }
        public String valueToString(ItemStack[] stacks) { return Integer.toString(stacks.length); }
    };
    public interface PlantLight {
        int at(BlockPos cell);
    }
    public static final IUnlistedProperty<PlantLight> PLANT_LIGHT = new IUnlistedProperty<PlantLight>() {
        public String getName() { return "plant_light"; }
        public Class<PlantLight> getType() { return PlantLight.class; }
        public boolean isValid(PlantLight light) { return light != null; }
        public String valueToString(PlantLight light) { return "local"; }
    };
    private static final AxisAlignedBB BOUNDS = new AxisAlignedBB(.25, 0, .25, .75, .5, .75);

    PaintedPotBlock() {
        super(Material.CLAY);
        setHardness(0.5F);
        setUnlocalizedName("primalpottery.pottery");
    }

    @Override protected BlockStateContainer createBlockState() {
        return new ExtendedBlockState(this, new IProperty<?>[0], new IUnlistedProperty<?>[]{PROFILE, LAYOUT, STACKS, PLANT_LIGHT});
    }
    @Override public IBlockState getExtendedState(IBlockState state, IBlockAccess world, BlockPos pos) {
        TileEntity tile = world instanceof ChunkCache
                ? ((ChunkCache) world).getTileEntity(pos, Chunk.EnumCreateEntityType.CHECK) : world.getTileEntity(pos);
        if (!(tile instanceof PaintedPotEntity)) return state;
        PaintedPotEntity pot = (PaintedPotEntity) tile;
        ItemStack[] stacks = pot.snapshot();
        IExtendedBlockState extended = ((IExtendedBlockState) state).withProperty(PROFILE, pot.profile())
                .withProperty(LAYOUT, pot.layout()).withProperty(STACKS, stacks);
        for (ItemStack stack : stacks) {
            if (stack != null && stack.hasTagCompound() && stack.getTagCompound().hasKey("plant")) {
                BlockPos origin = pos.toImmutable();
                return extended.withProperty(PLANT_LIGHT, cell -> world.getCombinedLight(origin.add(cell), 0));
            }
        }
        return extended;
    }
    @Override public TileEntity createNewTileEntity(World world, int metadata) { return new PaintedPotEntity(); }
    @Override public BlockRenderLayer getBlockLayer() { return BlockRenderLayer.CUTOUT_MIPPED; }
    @Override public boolean isOpaqueCube(IBlockState state) { return false; }
    @Override public boolean isFullCube(IBlockState state) { return false; }
    @Override public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        TileEntity tile = world.getTileEntity(pos);
        if (!(tile instanceof PaintedPotEntity)) return BOUNDS;
        PotteryLayout layout = ((PaintedPotEntity) tile).layout();
        AxisAlignedBB bounds = null;
        for (int i = 0; i < PotteryLayout.COUNT; i++) {
            if (layout.at(i) == null) continue;
            AxisAlignedBB next = PotBounds.box(i, layout.at(i));
            bounds = bounds == null ? next : bounds.union(next);
        }
        return bounds == null ? BOUNDS : bounds;
    }
    @Override public RayTraceResult collisionRayTrace(IBlockState state, World level, BlockPos pos, Vec3d from, Vec3d to) {
        TileEntity tile = level.getTileEntity(pos);
        if (!(tile instanceof PaintedPotEntity)) return super.collisionRayTrace(state, level, pos, from, to);
        PotteryLayout layout = ((PaintedPotEntity) tile).layout();
        int slot = PotBounds.nearest(layout, pos, from, to);
        RayTraceResult hit = slot < 0 ? null : rayTrace(pos, from, to, PotBounds.box(slot, layout.at(slot)));
        return Dining.hitSetting((PaintedPotEntity) tile, from, to, hit);
    }

    @Override public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state, EntityLivingBase placer, ItemStack stack) {
        TileEntity tile = world.getTileEntity(pos);
        if (!world.isRemote && tile instanceof PaintedPotEntity) ((PaintedPotEntity)tile).install(stack);
    }

    @Override public int getLightValue(IBlockState state, IBlockAccess world, BlockPos pos) {
        TileEntity tile = world instanceof ChunkCache ? ((ChunkCache) world).getTileEntity(pos, Chunk.EnumCreateEntityType.CHECK)
                : world.getTileEntity(pos);
        return tile instanceof PaintedPotEntity ? ((PaintedPotEntity) tile).emission() : 0;
    }
    @Override public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
            net.minecraft.util.EnumHand hand, net.minecraft.util.EnumFacing face, float x, float y, float z) {
        TileEntity tile = world.getTileEntity(pos);
        if (!(tile instanceof PaintedPotEntity)) return false;
        PaintedPotEntity pots = (PaintedPotEntity) tile;
        if (Dining.use(pots, player, hand, x, y, z)) return true;
        int slot = pots.hit(x, z);
        if (slot < 0) return false;
        if (player.isSneaking() && player.getHeldItem(hand).isEmpty()) {
            if (!world.isRemote) {
                ItemStack removed = pots.take(slot);
                for (ItemStack plant : VesselInteractions.dropPlanting(removed)) spawnAsEntity(world, pos, plant);
                spawnAsEntity(world, pos, removed);
                if (pots.layout().first() < 0) world.setBlockToAir(pos);
            }
            return true;
        }
        return VesselInteractions.usePlaced(pots, slot, player, hand);
    }
    @Override public ItemStack getPickBlock(IBlockState state, RayTraceResult hit, World world, BlockPos pos, EntityPlayer player) {
        TileEntity tile = world.getTileEntity(pos);
        if (!(tile instanceof PaintedPotEntity)) return new ItemStack(this);
        PaintedPotEntity pots = (PaintedPotEntity) tile;
        ItemStack setting = Dining.pickSetting(pots, hit.hitVec);
        if (!setting.isEmpty()) return setting;
        if (pots.layout().count() == 1) return pots.pickup();
        return pots.stack(pots.hit(hit.hitVec.x - pos.getX(), hit.hitVec.z - pos.getZ())).copy();
    }

    @Override public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune) {
        TileEntity tile = world.getTileEntity(pos);
        if (tile instanceof PaintedPotEntity) drops.addAll(((PaintedPotEntity) tile).drops());
        else drops.add(new ItemStack(this));
    }

    // Forge requests player drops after removedByPlayer. Keep the profile alive until harvest completes.
    @Override public boolean removedByPlayer(IBlockState state, World world, BlockPos pos, EntityPlayer player, boolean willHarvest) {
        TileEntity tile = world.getTileEntity(pos);
        if (tile instanceof PaintedPotEntity && Dining.breakSetting((PaintedPotEntity) tile, player)) return false;
        if (tile instanceof PaintedPotEntity && ((PaintedPotEntity) tile).layout().count() > 1) {
            if (!world.isRemote) {
                PaintedPotEntity pots = (PaintedPotEntity) tile;
                Vec3d from = player.getPositionEyes(1);
                double reach = player.getEntityAttribute(EntityPlayer.REACH_DISTANCE).getAttributeValue() + 1;
                int slot = PotBounds.nearest(pots.layout(), pos, from, from.add(player.getLookVec().scale(reach)));
                if (slot < 0) return false;
                java.util.List<ItemStack> dishes = pots.dining.remove(slot, pots.layout().at(slot));
                ItemStack removed = pots.take(slot);
                if (!player.capabilities.isCreativeMode) {
                    for (ItemStack dish : dishes) spawnAsEntity(world, pos, dish);
                    for (ItemStack plant : VesselInteractions.dropPlanting(removed)) spawnAsEntity(world, pos, plant);
                    spawnAsEntity(world, pos, removed);
                }
            }
            return false;
        }
        return willHarvest || super.removedByPlayer(state, world, pos, player, false);
    }

    @Override public void harvestBlock(World world, EntityPlayer player, BlockPos pos, IBlockState state, TileEntity tile, ItemStack tool) {
        super.harvestBlock(world, player, pos, state, tile, tool);
        world.setBlockToAir(pos);
    }
}
