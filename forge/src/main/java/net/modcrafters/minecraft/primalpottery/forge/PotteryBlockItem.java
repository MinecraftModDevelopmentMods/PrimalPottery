package net.modcrafters.minecraft.primalpottery.forge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryLayout;

public final class PotteryBlockItem extends VesselItem {
    PotteryBlockItem(Block pottery) { super(pottery, new Properties().stacksTo(1)); }

    @Override protected InteractionResult placeVessel(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos clicked = context.getClickedPos();
        Direction face = context.getClickedFace();
        ItemStack held = context.getItemInHand();
        Player player = context.getPlayer();
        Pottery profile = PaintedPotEntity.fromStack(held);
        double x = context.getClickLocation().x - clicked.getX() - face.getStepX() * 1e-6;
        double z = context.getClickLocation().z - clicked.getZ() - face.getStepZ() * 1e-6;
        var existing = level.getBlockEntity(clicked);
        if (!(existing instanceof PaintedPotEntity) && face == Direction.UP) existing = level.getBlockEntity(clicked.above());
        if (existing instanceof PaintedPotEntity pottery) {
            int slot = pottery.layout().destination(profile, x, z, player != null && player.isShiftKeyDown(),
                    face.getStepX(), face.getStepZ());
            if (slot < 0 || player != null && !player.mayUseItemAt(pottery.getBlockPos(), face, held)) return InteractionResult.FAIL;
            if (!level.isClientSide) {
                pottery.installAt(slot, held);
                level.playSound(null, pottery.getBlockPos(), net.minecraft.sounds.SoundEvents.DECORATED_POT_PLACE, net.minecraft.sounds.SoundSource.BLOCKS, 1, .8F);
                if (player == null || !player.getAbilities().instabuild) held.shrink(1);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        var placement = new net.minecraft.world.item.context.BlockPlaceContext(context);
        BlockPos dest = placement.getClickedPos();
        InteractionResult result = super.placeVessel(context);
        if (result.consumesAction() && !level.isClientSide && level.getBlockEntity(dest) instanceof PaintedPotEntity pottery) {
            pottery.moveInitial(PotteryLayout.preferred(profile, x, z));
        }
        return result;
    }

    @Override public net.minecraft.network.chat.Component getName(ItemStack stack) {
        return PotteryNames.display(stack, false);
    }
}
