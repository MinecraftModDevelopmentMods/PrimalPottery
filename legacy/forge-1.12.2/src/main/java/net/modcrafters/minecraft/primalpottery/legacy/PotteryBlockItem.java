package net.modcrafters.minecraft.primalpottery.legacy;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryLayout;

public final class PotteryBlockItem extends VesselItem {
    PotteryBlockItem(Block pottery) { super(pottery); setMaxStackSize(1); }

    public static PaintedPotEntity existingAt(World level, BlockPos clicked, EnumFacing face) {
        TileEntity tile = level.getTileEntity(clicked);
        if (!(tile instanceof PaintedPotEntity) && face == EnumFacing.UP) tile = level.getTileEntity(clicked.up());
        return tile instanceof PaintedPotEntity ? (PaintedPotEntity) tile : null;
    }

    @Override @SideOnly(Side.CLIENT)
    public boolean canPlaceBlockOnSide(World level, BlockPos pos, EnumFacing face, EntityPlayer player, ItemStack held) {
        // The 1.12 client checks whole-block placement before it sends the click to the server.
        // An existing pottery block handles its own slot and edit checks in placeVessel.
        return existingAt(level, pos, face) != null || super.canPlaceBlockOnSide(level, pos, face, player, held);
    }

    @Override protected EnumActionResult placeVessel(EntityPlayer player, World level, BlockPos clicked, EnumHand hand,
            EnumFacing face, float hitX, float hitY, float hitZ) {
        ItemStack held = player.getHeldItem(hand);
        BlockPos dest = level.getBlockState(clicked).getBlock().isReplaceable(level, clicked) ? clicked : clicked.offset(face);
        PaintedPotEntity pottery = existingAt(level, clicked, face);
        double x = hitX - face.getDirectionVec().getX() * 1e-6;
        double z = hitZ - face.getDirectionVec().getZ() * 1e-6;
        Pottery profile = PaintedPotEntity.fromStack(held);
        if (pottery != null) {
            int slot = pottery.layout().destination(profile, x, z, player.isSneaking(),
                    face.getDirectionVec().getX(), face.getDirectionVec().getZ());
            if (slot < 0 || !player.canPlayerEdit(pottery.getPos(), face, held)) return EnumActionResult.FAIL;
            if (!level.isRemote) {
                pottery.installAt(slot, held);
                level.playSound(null, pottery.getPos(), net.minecraft.init.SoundEvents.BLOCK_STONE_PLACE, net.minecraft.util.SoundCategory.BLOCKS, 1, .8F);
                if (!player.capabilities.isCreativeMode) held.shrink(1);
            }
            return EnumActionResult.SUCCESS;
        }
        EnumActionResult placed = super.placeVessel(player, level, clicked, hand, face, hitX, hitY, hitZ);
        if (placed == EnumActionResult.SUCCESS && !level.isRemote && level.getTileEntity(dest) instanceof PaintedPotEntity) {
            ((PaintedPotEntity) level.getTileEntity(dest)).moveInitial(PotteryLayout.preferred(profile, x, z));
        }
        return placed;
    }

    @Override public String getItemStackDisplayName(ItemStack stack) {
        return PotteryNames.display(stack, false);
    }
}
