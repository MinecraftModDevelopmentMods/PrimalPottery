package net.modcrafters.minecraft.primalpottery.forge;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.*;
import net.minecraft.world.phys.*;
import net.minecraftforge.common.ForgeMod;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryLayout;
import net.modcrafters.minecraft.primalpottery.vessel.VesselRules;
import net.modcrafters.minecraft.primalpottery.forge.client.VesselScreen;

public final class VesselInteractions {
    private VesselInteractions() {}

    public static int light(PaintedPotEntity pottery) {
        int maximum = 0;
        for (int i = 0; i < PotteryLayout.COUNT; i++) maximum = Math.max(maximum, VesselData.light(pottery.stack(i)));
        return maximum;
    }
    public static int fluidColor(ItemStack pot) {
        String id = VesselData.fluidId(pot);
        if (id.equals("minecraft:water") || id.equals("water")) return 0x3f76e4;
        if (id.equals("minecraft:lava") || id.equals("lava")) return 0xff7800;
        return 0xffffff;
    }
    static Component fluidName(ItemStack pot) {
        Fluid fluid = VesselData.fluid(pot);
        if (fluid == null) return Component.translatable("gui.primalpottery.lid.empty");
        Component name = fluid.getFluidType().getDescription();
        return fluid == Fluids.WATER ? name.copy().withStyle(style -> style.withColor(0x3f76e4)) : name;
    }
    public static Component contentsLabel(ItemStack pot) {
        Pottery.Info info = PaintedPotEntity.fromStack(pot).classify();
        if (!info.type().isVessel()) return Component.translatable("pottery.primalpottery.type.lump");
        return Component.translatable("gui.primalpottery.lid.contents", fluidName(pot), VesselData.amount(pot), info.volume());
    }

    private static void editOne(Player player, InteractionHand hand, Consumer<ItemStack> edit) {
        ItemStack current = player.getItemInHand(hand);
        if (current.getCount() == 1) {
            edit.accept(current);
            return;
        }
        ItemStack one = current.split(1);
        edit.accept(one);
        player.setItemInHand(hand, one);
        give(player, current);
    }
    private static void give(Player player, ItemStack stack) {
        if (!stack.isEmpty() && !player.getInventory().add(stack)) player.drop(stack, false);
    }

    public static InteractionResult useHeld(Player player, InteractionHand hand) {
        ItemStack pot = player.getItemInHand(hand);
        if (PaintedPotEntity.fromStack(pot).isPlate()) return InteractionResult.PASS;
        InteractionResult fill = fillLookedAt(player, hand);
        if (fill != InteractionResult.PASS) return fill;
        if (player.level().isClientSide) VesselScreen.open(hand, null, -1, pot);
        return InteractionResult.SUCCESS;
    }

    public static InteractionResult beforePlace(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        InteractionHand hand = context.getHand();
        Level world = context.getLevel();
        InteractionResult fill = fillLookedAt(player, hand);
        if (fill != InteractionResult.PASS) return fill;
        BlockPlaceContext place = new BlockPlaceContext(context);
        BlockState state = world.getBlockState(place.getClickedPos());
        if (place.canPlace() && !state.getFluidState().isEmpty()) {
            boolean source = state.getFluidState().isSource() && (state.is(Blocks.WATER) || state.is(Blocks.LAVA));
            if (!(source && player.isShiftKeyDown() && VesselData.amount(context.getItemInHand()) > 0)) return InteractionResult.FAIL;
        }
        return InteractionResult.PASS;
    }

    private static InteractionResult fillLookedAt(Player player, InteractionHand hand) {
        ItemStack pot = player.getItemInHand(hand);
        int capacity = PaintedPotEntity.fromStack(pot).classify().volume();
        if (capacity <= 0 || VesselData.amount(pot) > 0) return InteractionResult.PASS;
        Level world = player.level();
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(player.getAttributeValue(ForgeMod.BLOCK_REACH.get())));
        BlockHitResult hit = world.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, player));
        if (hit.getType() != HitResult.Type.BLOCK) return InteractionResult.PASS;
        BlockPos pos = hit.getBlockPos();
        BlockState state = world.getBlockState(pos);
        FluidState liquid = state.getFluidState();
        if (liquid.isEmpty() || !state.is(liquid.createLegacyBlock().getBlock())) return InteractionResult.PASS;
        if (!world.mayInteract(player, pos) || !player.mayUseItemAt(pos.relative(hit.getDirection()), hit.getDirection(), pot)) return InteractionResult.FAIL;
        if (!world.isClientSide && !VesselData.lid(pot) && !VesselData.planted(pot)) {
            Fluid fluid = liquid.getType() instanceof FlowingFluid flowing ? flowing.getSource() : liquid.getType();
            editOne(player, hand, one -> VesselData.storeFluid(one, BuiltInRegistries.FLUID.getKey(fluid).toString(), capacity));
            fluid.getPickupSound().ifPresent(sound -> world.playSound(null, pos, sound, SoundSource.BLOCKS, 1, 1));
        }
        return InteractionResult.SUCCESS;
    }

    public static boolean usePlaced(PaintedPotEntity pottery, int slot, Player player, InteractionHand hand) {
        ItemStack pot = pottery.stack(slot);
        if (pot.isEmpty() || pottery.layout().at(slot).isPlate()) return false;
        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty() && hand == InteractionHand.MAIN_HAND && !player.isShiftKeyDown()) {
            ItemStack offhand = player.getItemInHand(InteractionHand.OFF_HAND);
            if (offhand.getItem() instanceof BlockItem) {
                Block offer = ((BlockItem) offhand.getItem()).getBlock();
                if (PlanterPlants.soil(offer) || PlanterPlants.accepts(pottery.layout().at(slot).size(), offer)) held = offhand;
            }
        }
        Level world = player.level();
        BlockPos pos = pottery.getBlockPos();
        if (held.isEmpty()) {
            if (player.isShiftKeyDown()) return false;
            if (VesselData.planted(pot)) {
                if (!world.isClientSide) {
                    give(player, takePlanting(pot));
                    pottery.sync();
                }
            } else if (world.isClientSide) VesselScreen.open(hand, pos, slot, pot);
            return true;
        }
        if (held.getItem() == pot.getItem()) {
            int amount = VesselData.amount(held);
            if (amount <= 0 || player.isShiftKeyDown()) return false;
            if (world.isClientSide || VesselData.lid(pot) || VesselData.planted(pot) || VesselData.lid(held)) return true;
            String id = VesselData.fluidId(held);
            int stored = VesselData.amount(pot);
            int move = VesselRules.transfer(id, amount, VesselData.fluidId(pot), stored, PaintedPotEntity.fromStack(pot).classify().volume());
            if (move > 0) {
                VesselData.storeFluid(pot, id, stored + move);
                VesselData.storeFluid(held, id, amount - move);
                pottery.sync();
                world.getChunkSource().getLightEngine().checkBlock(pos);
                VesselData.fluid(pot).getPickupSound().ifPresent(sound -> world.playSound(null, pos, sound, SoundSource.BLOCKS, 1, 1));
            }
            return true;
        }
        if (!(held.getItem() instanceof BlockItem)) return false;
        Block offered = ((BlockItem) held.getItem()).getBlock();
        return plant(pottery, pot, held, offered, player);
    }

    private static boolean plant(PaintedPotEntity pottery, ItemStack pot, ItemStack held, Block offered, Player player) {
        Pottery shape = PaintedPotEntity.fromStack(pot);
        boolean soil = PlanterPlants.soil(offered);
        if (soil) {
            String warning = VesselRules.soilWarning(shape, VesselData.lid(pot), VesselData.amount(pot), VesselData.planted(pot));
            if (warning != null) {
                if (!player.level().isClientSide) player.displayClientMessage(Component.translatable(warning, VesselRules.planterCapacity(shape)), true);
                return true;
            }
        } else if (!PlanterPlants.accepts(shape.size(), offered)) {
            return VesselData.planted(pot);
        }
        boolean tree = !soil && shape.size() == Pottery.Size.LARGE && PlanterPlants.sapling(offered);
        boolean reroll = tree && VesselData.plant(pot) == offered;
        if (!soil && (!VesselData.planted(pot) || (VesselData.plant(pot) != Blocks.AIR && !reroll))) return true;
        if (!player.level().isClientSide) {
            if (tree && !PlanterPlants.grow((ServerLevel) player.level(), offered, pot)) return true;
            VesselData.setBlock(pot, soil ? "soil" : "plant", offered);
            if (!reroll && !player.getAbilities().instabuild) held.shrink(1);
            pottery.sync();
            player.level().playSound(null, pottery.getBlockPos(), offered.defaultBlockState().getSoundType()
                    .getPlaceSound(), SoundSource.BLOCKS, 1, 1);
        }
        return true;
    }

    private static ItemStack takePlanting(ItemStack pot) {
        String key = VesselData.plant(pot) != Blocks.AIR ? "plant" : "soil";
        Block removed = key.equals("plant") ? VesselData.plant(pot) : VesselData.soil(pot);
        ItemStack drop = new ItemStack(removed);
        VesselData.setBlock(pot, key, Blocks.AIR);
        VesselData.data(pot).remove("tree");
        return drop;
    }
    public static List<ItemStack> dropPlanting(ItemStack pot) {
        List<ItemStack> drops = new ArrayList<>();
        while (VesselData.planted(pot)) drops.add(takePlanting(pot));
        return drops;
    }

    public static void setLid(Player player, InteractionHand hand, BlockPos pos, int slot, boolean closed) {
        if (player.isSpectator()) return;
        PaintedPotEntity pottery = null;
        ItemStack stack;
        if (pos == null) {
            stack = player.getItemInHand(hand);
            if (!(stack.getItem() instanceof VesselItem)) return;
        } else {
            Level world = player.level();
            if (!world.hasChunkAt(pos) || !world.mayInteract(player, pos)) return;
            double reach = player.getAttributeValue(ForgeMod.BLOCK_REACH.get()) + 1;
            if (player.distanceToSqr(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5) > reach * reach) return;
            if (!(world.getBlockEntity(pos) instanceof PaintedPotEntity)) return;
            pottery = (PaintedPotEntity) world.getBlockEntity(pos);
            stack = pottery.stack(slot);
        }
        if (stack.isEmpty() || VesselData.lid(stack) == closed || VesselData.planted(stack)
                || closed && PaintedPotEntity.fromStack(stack).cover() == null) return;
        Consumer<ItemStack> change = one -> {
            if (closed) VesselData.data(one).putBoolean("lid", true);
            else VesselData.data(one).remove("lid");
        };
        if (pottery == null) editOne(player, hand, change);
        else {
            change.accept(stack);
            pottery.sync();
        }
    }
}
