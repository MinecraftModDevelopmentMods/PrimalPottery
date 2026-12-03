package net.modcrafters.minecraft.primalpottery.legacy;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.block.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.IFluidBlock;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryLayout;
import net.modcrafters.minecraft.primalpottery.vessel.VesselRules;
import net.modcrafters.minecraft.primalpottery.legacy.client.VesselScreen;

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
    static String fluidName(ItemStack pot) {
        Fluid fluid = VesselData.fluid(pot);
        if (fluid == null) return I18n.format("gui.primalpottery.lid.empty");
        return fluid.getLocalizedName(new net.minecraftforge.fluids.FluidStack(fluid, VesselData.amount(pot)));
    }
    public static String contentsLabel(ItemStack pot) {
        Pottery.Info info = PaintedPotEntity.fromStack(pot).classify();
        if (!info.type().isVessel()) return I18n.format("pottery.primalpottery.type.lump");
        return I18n.format("gui.primalpottery.lid.contents", fluidName(pot), VesselData.amount(pot), info.volume());
    }

    private static void editOne(EntityPlayer player, EnumHand hand, Consumer<ItemStack> edit) {
        ItemStack current = player.getHeldItem(hand);
        if (current.getCount() == 1) {
            edit.accept(current);
            return;
        }
        ItemStack one = current.splitStack(1);
        edit.accept(one);
        player.setHeldItem(hand, one);
        give(player, current);
    }
    private static void give(EntityPlayer player, ItemStack stack) {
        if (!stack.isEmpty() && !player.inventory.addItemStackToInventory(stack)) player.dropItem(stack, false);
    }

    public static EnumActionResult useHeld(EntityPlayer player, EnumHand hand) {
        ItemStack pot = player.getHeldItem(hand);
        if (PaintedPotEntity.fromStack(pot).isPlate()) return EnumActionResult.PASS;
        EnumActionResult fill = fillLookedAt(player, hand);
        if (fill != EnumActionResult.PASS) return fill;
        if (player.world.isRemote) VesselScreen.openHeld(hand, pot);
        return EnumActionResult.SUCCESS;
    }

    public static EnumActionResult beforePlace(EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing face) {

        EnumActionResult fill = fillLookedAt(player, hand);
        if (fill != EnumActionResult.PASS) return fill;
        BlockPos target = world.getBlockState(pos).getBlock().isReplaceable(world, pos) ? pos : pos.offset(face);
        IBlockState state = world.getBlockState(target);
        Fluid fluid = fluidAt(state.getBlock());
        if (fluid != null) {
            boolean source = state.getBlock() instanceof BlockLiquid && state.getValue(BlockLiquid.LEVEL) == 0;
            if (!(source && player.isSneaking() && VesselData.amount(player.getHeldItem(hand)) > 0)) return EnumActionResult.FAIL;
        }
        return EnumActionResult.PASS;
    }

    private static Fluid fluidAt(Block block) {
        if (block == Blocks.WATER || block == Blocks.FLOWING_WATER) return FluidRegistry.WATER;
        if (block == Blocks.LAVA || block == Blocks.FLOWING_LAVA) return FluidRegistry.LAVA;
        return block instanceof IFluidBlock ? ((IFluidBlock) block).getFluid() : FluidRegistry.lookupFluidForBlock(block);
    }

    private static EnumActionResult fillLookedAt(EntityPlayer player, EnumHand hand) {
        ItemStack pot = player.getHeldItem(hand);
        int capacity = PaintedPotEntity.fromStack(pot).classify().volume();
        if (capacity <= 0 || VesselData.amount(pot) > 0) return EnumActionResult.PASS;
        World world = player.world;
        Vec3d eye = player.getPositionEyes(1);
        Vec3d end = eye.add(player.getLook(1).scale(player.getEntityAttribute(EntityPlayer.REACH_DISTANCE).getAttributeValue()));
        RayTraceResult stop = world.rayTraceBlocks(eye, end, false, true, false);
        if (stop != null) end = stop.hitVec;
        // The 1.12 bucket ray only collides with sources. Inspect the cells before the first solid face for flowing liquid.
        Vec3d ray = end.subtract(eye);
        int steps = Math.max(1, (int) Math.ceil(ray.lengthVector() * 32));
        for (int i = 0; i <= steps; i++) {
            Vec3d sample = eye.add(ray.scale((double) i / steps));
            BlockPos pos = new BlockPos(sample);
            IBlockState state = world.getBlockState(pos);
            Fluid fluid = fluidAt(state.getBlock());
            if (fluid == null) continue;
            if (state.getBlock() instanceof BlockLiquid && sample.y - pos.getY() >
                    1 - BlockLiquid.getLiquidHeightPercent(state.getValue(BlockLiquid.LEVEL))) continue;
            if (!world.isBlockModifiable(player, pos) || !player.canPlayerEdit(pos, EnumFacing.UP, pot)) return EnumActionResult.FAIL;
            if (!world.isRemote && !VesselData.lid(pot) && !VesselData.planted(pot)) {
                String id = fluid == FluidRegistry.WATER ? "minecraft:water" : fluid == FluidRegistry.LAVA ? "minecraft:lava" : fluid.getName();
                editOne(player, hand, one -> VesselData.storeFluid(one, id, capacity));
                world.playSound(null, pos, fluid.getFillSound(), SoundCategory.BLOCKS, 1, 1);
            }
            return EnumActionResult.SUCCESS;
        }
        return EnumActionResult.PASS;
    }

    public static boolean usePlaced(PaintedPotEntity pottery, int slot, EntityPlayer player, EnumHand hand) {
        ItemStack pot = pottery.stack(slot);
        if (pot.isEmpty() || pottery.layout().at(slot).isPlate()) return false;
        ItemStack held = player.getHeldItem(hand);
        if (held.isEmpty() && hand == EnumHand.MAIN_HAND && !player.isSneaking()) {
            ItemStack offhand = player.getHeldItem(EnumHand.OFF_HAND);
            if (offhand.getItem() instanceof PotteryBlockItem) return false;
            if (offhand.getItem() instanceof ItemBlock) {
                Block offer = ((ItemBlock) offhand.getItem()).getBlock();
                if (PlanterPlants.soil(offer) || PlanterPlants.accepts(pottery.layout().at(slot).size(), offer, offhand.getMetadata())) held = offhand;
            }
        }
        World world = player.world;
        BlockPos pos = pottery.getPos();
        if (held.isEmpty()) {
            if (player.isSneaking()) return false;
            if (VesselData.planted(pot)) {
                if (!world.isRemote) {
                    give(player, takePlanting(pot));
                    pottery.sync();
                }
            } else if (world.isRemote) VesselScreen.open(hand, pos, slot, pot);
            return true;
        }
        if (held.getItem() == pot.getItem()) {
            int amount = VesselData.amount(held);
            if (amount <= 0 || player.isSneaking()) return false;
            if (world.isRemote || VesselData.lid(pot) || VesselData.planted(pot) || VesselData.lid(held)) return true;
            String id = VesselData.fluidId(held);
            int stored = VesselData.amount(pot);
            int move = VesselRules.transfer(id, amount, VesselData.fluidId(pot), stored, PaintedPotEntity.fromStack(pot).classify().volume());
            if (move > 0) {
                VesselData.storeFluid(pot, id, stored + move);
                VesselData.storeFluid(held, id, amount - move);
                pottery.sync();
                world.checkLight(pos);
                Fluid liquid = VesselData.fluid(pot);
                if (liquid != null && liquid.getFillSound() != null) world.playSound(null, pos, liquid.getFillSound(), SoundCategory.BLOCKS, 1, 1);
            }
            return true;
        }
        if (!(held.getItem() instanceof ItemBlock)) return false;
        Block offered = ((ItemBlock) held.getItem()).getBlock();
        return plant(pottery, pot, held, offered, player);
    }

    private static boolean plant(PaintedPotEntity pottery, ItemStack pot, ItemStack held, Block offered, EntityPlayer player) {
        Pottery shape = PaintedPotEntity.fromStack(pot);
        boolean soil = PlanterPlants.soil(offered);
        int meta = held.getMetadata();
        if (soil) {
            String warning = VesselRules.soilWarning(shape, VesselData.lid(pot), VesselData.amount(pot), VesselData.planted(pot));
            if (warning != null) {
                if (!player.world.isRemote) player.sendStatusMessage(new TextComponentTranslation(warning, VesselRules.planterCapacity(shape)), true);
                return true;
            }
        } else if (!PlanterPlants.accepts(shape.size(), offered, meta)) {
            return VesselData.planted(pot);
        }
        boolean tree = !soil && shape.size() == Pottery.Size.LARGE && PlanterPlants.sapling(offered);
        boolean reroll = tree && VesselData.plant(pot) == offered && pot.getTagCompound().getInteger("plant_meta") == meta;
        if (!soil && (!VesselData.planted(pot) || (VesselData.plant(pot) != Blocks.AIR && !reroll))) return true;
        if (!player.world.isRemote) {
            if (tree && !PlanterPlants.grow((WorldServer) player.world, offered, meta, pot)) return true;
            VesselData.setBlock(pot, soil ? "soil" : "plant", offered, meta);
            if (!reroll && !player.capabilities.isCreativeMode) held.shrink(1);
            pottery.sync();
            player.world.playSound(null, pottery.getPos(), offered.getDefaultState().getBlock().getSoundType()
                    .getPlaceSound(), SoundCategory.BLOCKS, 1, 1);
        }
        return true;
    }

    private static ItemStack takePlanting(ItemStack pot) {
        String key = VesselData.plant(pot) != Blocks.AIR ? "plant" : "soil";
        Block removed = key.equals("plant") ? VesselData.plant(pot) : VesselData.soil(pot);
        ItemStack drop = new ItemStack(removed, 1, pot.getTagCompound().getInteger(key + "_meta"));
        VesselData.setBlock(pot, key, Blocks.AIR, 0);
        VesselData.data(pot).removeTag("tree");
        return drop;
    }
    public static List<ItemStack> dropPlanting(ItemStack pot) {
        List<ItemStack> drops = new ArrayList<>();
        while (VesselData.planted(pot)) drops.add(takePlanting(pot));
        return drops;
    }

    public static void setLid(EntityPlayer player, EnumHand hand, BlockPos pos, int slot, boolean closed) {
        if (player.isSpectator()) return;
        PaintedPotEntity pottery = null;
        ItemStack stack;
        if (pos == null) {
            stack = player.getHeldItem(hand);
            if (!(stack.getItem() instanceof VesselItem)) return;
        } else {
            World world = player.world;
            if (!world.isBlockLoaded(pos) || !world.isBlockModifiable(player, pos)) return;
            double reach = player.getEntityAttribute(EntityPlayer.REACH_DISTANCE).getAttributeValue() + 1;
            if (player.getDistanceSq(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5) > reach * reach) return;
            if (!(world.getTileEntity(pos) instanceof PaintedPotEntity)) return;
            pottery = (PaintedPotEntity) world.getTileEntity(pos);
            stack = pottery.stack(slot);
        }
        if (stack.isEmpty() || VesselData.lid(stack) == closed || VesselData.planted(stack)
                || closed && PaintedPotEntity.fromStack(stack).cover() == null) return;
        Consumer<ItemStack> change = one -> {
            if (closed) VesselData.data(one).setBoolean("lid", true);
            else VesselData.data(one).removeTag("lid");
        };
        if (pottery == null) editOne(player, hand, change);
        else {
            change.accept(stack);
            pottery.sync();
        }
    }
}
