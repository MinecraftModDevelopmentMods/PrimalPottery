package net.modcrafters.minecraft.primalpottery.forge;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;

public class VesselItem extends BlockItem {
    public VesselItem(Block block, Properties properties) { super(block, properties); }
    @Override public int getMaxStackSize(ItemStack stack) { return VesselData.limit(stack); }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return new InteractionResultHolder<>(VesselInteractions.useHeld(player, hand), player.getItemInHand(hand));
    }
    @Override public InteractionResult useOn(UseOnContext context) {
        InteractionResult guard = VesselInteractions.beforePlace(context);
        return guard == InteractionResult.PASS ? placeVessel(context) : guard;
    }
    protected InteractionResult placeVessel(UseOnContext context) {
        return super.useOn(context);
    }
    @Override public boolean isBarVisible(ItemStack stack) { return VesselData.amount(stack) > 0; }
    @Override public int getBarWidth(ItemStack stack) {
        int capacity = PaintedPotEntity.fromStack(stack).classify().volume();
        return capacity <= 0 ? 0 : Math.max(1, Math.round(13F * VesselData.amount(stack) / capacity));
    }
    @Override public int getBarColor(ItemStack stack) { return VesselInteractions.fluidColor(stack); }
    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        int capacity = PaintedPotEntity.fromStack(stack).classify().volume();
        if (capacity > 0) lines.add(Component.translatable("tooltip.primalpottery.capacity", capacity));
        int amount = VesselData.amount(stack);
        if (amount > 0) lines.add(Component.translatable("tooltip.primalpottery.contents", VesselInteractions.fluidName(stack), amount));
        if (VesselData.lid(stack)) lines.add(Component.translatable("gui.primalpottery.lid.closed").withStyle(ChatFormatting.GRAY));
    }
}
