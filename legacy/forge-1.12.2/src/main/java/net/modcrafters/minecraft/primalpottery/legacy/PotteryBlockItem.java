package net.modcrafters.minecraft.primalpottery.legacy;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryLayout;

public final class PotteryBlockItem extends VesselItem {
    PotteryBlockItem(Block pottery) { super(pottery); setMaxStackSize(1); }

    @Override protected EnumActionResult placeVessel(EntityPlayer player, World level, BlockPos clicked, EnumHand hand,
            EnumFacing face, float hitX, float hitY, float hitZ) {
        ItemStack held = player.getHeldItem(hand);
        BlockPos dest = level.getBlockState(clicked).getBlock().isReplaceable(level, clicked) ? clicked : clicked.offset(face);
        TileEntity existing = level.getTileEntity(clicked);
        if (!(existing instanceof PaintedPotEntity) && face == EnumFacing.UP) existing = level.getTileEntity(clicked.up());
        double x = hitX - face.getDirectionVec().getX() * 1e-6;
        double z = hitZ - face.getDirectionVec().getZ() * 1e-6;
        Pottery profile = PaintedPotEntity.fromStack(held);
        if (existing instanceof PaintedPotEntity) {
            PaintedPotEntity pottery = (PaintedPotEntity) existing;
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
