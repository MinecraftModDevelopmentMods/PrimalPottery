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
import net.minecraft.world.ChunkCache;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.property.ExtendedBlockState;
import net.minecraftforge.common.property.IExtendedBlockState;
import net.minecraftforge.common.property.IUnlistedProperty;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;

public final class PaintedPotBlock extends Block implements ITileEntityProvider {
    public static final IUnlistedProperty<Pottery> PROFILE = new IUnlistedProperty<Pottery>() {
        public String getName() { return "profile"; }
        public Class<Pottery> getType() { return Pottery.class; }
        public boolean isValid(Pottery pot) { return pot != null; }
        public String valueToString(Pottery pot) { return pot.cacheKey(); }
    };
    private static final AxisAlignedBB BOUNDS = new AxisAlignedBB(.25, 0, .25, .75, .5, .75);

    PaintedPotBlock() {
        super(Material.CLAY);
        setHardness(0.5F);
        setUnlocalizedName("primalpottery.pottery");
    }

    @Override protected BlockStateContainer createBlockState() {
        return new ExtendedBlockState(this, new IProperty<?>[0], new IUnlistedProperty<?>[]{PROFILE});
    }
    @Override public IBlockState getExtendedState(IBlockState state, IBlockAccess world, BlockPos pos) {
        TileEntity tile = world instanceof ChunkCache
                ? ((ChunkCache) world).getTileEntity(pos, Chunk.EnumCreateEntityType.CHECK) : world.getTileEntity(pos);
        return tile instanceof PaintedPotEntity ? ((IExtendedBlockState)state).withProperty(PROFILE, ((PaintedPotEntity)tile).profile()) : state;
    }
    @Override public TileEntity createNewTileEntity(World world, int metadata) { return new PaintedPotEntity(); }
    @Override public BlockRenderLayer getBlockLayer() { return BlockRenderLayer.CUTOUT_MIPPED; }
    @Override public boolean isOpaqueCube(IBlockState state) { return false; }
    @Override public boolean isFullCube(IBlockState state) { return false; }
    @Override public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) { return BOUNDS; }

    @Override public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state, EntityLivingBase placer, ItemStack stack) {
        TileEntity tile = world.getTileEntity(pos);
        if (!world.isRemote && tile instanceof PaintedPotEntity) ((PaintedPotEntity)tile).install(stack);
    }

    @Override public ItemStack getPickBlock(IBlockState state, RayTraceResult hit, World world, BlockPos pos, EntityPlayer player) {
        TileEntity tile = world.getTileEntity(pos);
        return tile instanceof PaintedPotEntity ? ((PaintedPotEntity)tile).pickup() : new ItemStack(this);
    }

    @Override public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune) {
        TileEntity tile = world.getTileEntity(pos);
        drops.add(tile instanceof PaintedPotEntity ? ((PaintedPotEntity)tile).pickup() : new ItemStack(this));
    }

    // Forge requests player drops after removedByPlayer. Keep the profile alive until harvest completes.
    @Override public boolean removedByPlayer(IBlockState state, World world, BlockPos pos, EntityPlayer player, boolean willHarvest) {
        return willHarvest || super.removedByPlayer(state, world, pos, player, false);
    }

    @Override public void harvestBlock(World world, EntityPlayer player, BlockPos pos, IBlockState state, TileEntity tile, ItemStack tool) {
        super.harvestBlock(world, player, pos, state, tile, tool);
        world.setBlockToAir(pos);
    }
}
