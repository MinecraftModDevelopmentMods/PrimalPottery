package net.modcrafters.minecraft.primalpottery.legacy;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;

public class VesselItem extends ItemBlock {
    public VesselItem(Block block) { super(block); }
    @Override public int getItemStackLimit(ItemStack stack) { return VesselData.limit(stack); }
    @Override public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        EnumActionResult result = VesselInteractions.useHeld(player, hand);
        return new ActionResult<>(result, player.getHeldItem(hand));
    }
    @Override public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
            EnumFacing face, float x, float y, float z) {
        EnumActionResult guard = VesselInteractions.beforePlace(player, world, pos, hand, face);
        return guard == EnumActionResult.PASS ? placeVessel(player, world, pos, hand, face, x, y, z) : guard;
    }
    protected EnumActionResult placeVessel(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
            EnumFacing face, float x, float y, float z) {
        return super.onItemUse(player, world, pos, hand, face, x, y, z);
    }
    @Override public boolean showDurabilityBar(ItemStack stack) { return VesselData.amount(stack) > 0; }
    @Override public double getDurabilityForDisplay(ItemStack stack) {
        int capacity = PaintedPotEntity.fromStack(stack).classify().volume();
        return capacity > 0 ? 1 - (double) VesselData.amount(stack) / capacity : 1;
    }
    @Override public int getRGBDurabilityForDisplay(ItemStack stack) {
        return VesselInteractions.fluidColor(stack);
    }
    @Override @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> lines, ITooltipFlag flag) {
        int capacity = PaintedPotEntity.fromStack(stack).classify().volume();
        if (capacity > 0) lines.add(I18n.format("tooltip.primalpottery.capacity", capacity));
        int amount = VesselData.amount(stack);
        if (amount > 0) lines.add(I18n.format("tooltip.primalpottery.contents", VesselInteractions.fluidName(stack), amount));
        if (VesselData.lid(stack)) lines.add(I18n.format("gui.primalpottery.lid.closed"));
    }
}
