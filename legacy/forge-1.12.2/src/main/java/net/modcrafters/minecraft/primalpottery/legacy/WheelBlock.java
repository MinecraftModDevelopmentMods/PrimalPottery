package net.modcrafters.minecraft.primalpottery.legacy;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.*;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

public final class WheelBlock extends Block {
    static final PropertyBool UPPER = PropertyBool.create("upper");
    private static final AxisAlignedBB TOP = new AxisAlignedBB(.1875, 0, .1875, .8125, .5, .8125);
    private static final AxisAlignedBB[] PARTS = {
        new AxisAlignedBB(0, 13.5/16, 0, 1, 15.5/16, 1),
        new AxisAlignedBB(3./16, 15.5/16, 3./16, 13./16, 1, 13./16),
        new AxisAlignedBB(1.5/16, 3./16, 1.5/16, 14.5/16, 5./16, 14.5/16)
    };

    WheelBlock() {
        super(Material.WOOD);
        setHardness(2);
        setCreativeTab(CreativeTabs.DECORATIONS);
        setUnlocalizedName("primalpottery.pottery_wheel");
        setDefaultState(blockState.getBaseState().withProperty(UPPER, false));
    }
    @Override protected BlockStateContainer createBlockState() { return new BlockStateContainer(this, UPPER); }
    @Override public int getMetaFromState(IBlockState state) { return state.getValue(UPPER) ? 1 : 0; }
    @Override public IBlockState getStateFromMeta(int meta) { return getDefaultState().withProperty(UPPER, (meta & 1) != 0); }
    @Override public boolean canPlaceBlockAt(World world, BlockPos pos) {
        return super.canPlaceBlockAt(world, pos) && pos.getY() + 1 < world.getHeight()
                && world.getBlockState(pos.up()).getBlock().isReplaceable(world, pos.up());
    }
    @Override public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state, EntityLivingBase placer, ItemStack stack) {
        world.setBlockState(pos.up(), state.withProperty(UPPER, true), 3);
    }
    @Override public boolean hasTileEntity(IBlockState state) { return !state.getValue(UPPER); }
    @Override public TileEntity createTileEntity(World world, IBlockState state) { return new WheelEntity(); }
    @Override public boolean isFullCube(IBlockState state) { return false; }
    @Override public boolean isOpaqueCube(IBlockState state) { return false; }
    @Override public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state.getValue(UPPER) ? TOP : FULL_BLOCK_AABB;
    }
    @Override public RayTraceResult collisionRayTrace(IBlockState state, World world, BlockPos pos, Vec3d from, Vec3d to) {
        if (state.getValue(UPPER)) return rayTrace(pos, from, to, TOP);
        RayTraceResult closest = null;
        for (AxisAlignedBB part : PARTS) {
            RayTraceResult hit = rayTrace(pos, from, to, part);
            if (hit != null && (closest == null || from.squareDistanceTo(hit.hitVec) < from.squareDistanceTo(closest.hitVec))) closest = hit;
        }
        return closest;
    }
    @Override public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
            EnumHand hand, EnumFacing side, float x, float y, float z) {
        boolean upper = state.getValue(UPPER);
        TileEntity tile = world.getTileEntity(upper ? pos.down() : pos);
        return tile instanceof WheelEntity && ((WheelEntity) tile).use(player, hand, x, upper ? y + 1 : y, z);
    }
    @Override public int quantityDropped(IBlockState state, int fortune, Random random) { return state.getValue(UPPER) ? 0 : 1; }
    @Override public void onBlockHarvested(World world, BlockPos pos, IBlockState state, EntityPlayer player) {
        if (!world.isRemote && player.capabilities.isCreativeMode && state.getValue(UPPER) && world.getBlockState(pos.down()).getBlock() == this) {
            world.setBlockToAir(pos.down());
        }
        super.onBlockHarvested(world, pos, state, player);
    }
    @Override public void breakBlock(World world, BlockPos pos, IBlockState state) {
        if (!world.isRemote) {
            TileEntity tile = world.getTileEntity(pos);
            if (tile instanceof WheelEntity) {
                WheelEntity wheel = (WheelEntity) tile;
                spawnAsEntity(world, pos, wheel.takeClay());
                spawnAsEntity(world, pos, wheel.takeBlueprint());
            }
            boolean upper = state.getValue(UPPER);
            BlockPos other = upper ? pos.down() : pos.up();
            IBlockState partner = world.getBlockState(other);
            if (partner.getBlock() == this && partner.getValue(UPPER) != upper) world.destroyBlock(other, upper);
        }
        super.breakBlock(world, pos, state);
    }
}
