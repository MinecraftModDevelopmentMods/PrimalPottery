package net.modcrafters.minecraft.primalpottery.legacy.dining;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.modcrafters.minecraft.primalpottery.dining.DiningUse;
import net.modcrafters.minecraft.primalpottery.dining.TableSetting;
import net.modcrafters.minecraft.primalpottery.legacy.PaintedPotEntity;

@Mod.EventBusSubscriber(modid = "primalpottery")
public final class Dining {
    public static boolean use(PaintedPotEntity tile, EntityPlayer player, EnumHand hand, double x, double y, double z) {
        if (PlateMeal.blocksRepeat(player)) return true;
        DiningUse<ItemStack, EnumHand> action = new DiningUse<ItemStack, EnumHand>(tile.dining, ItemStack.EMPTY) {
            protected boolean server() { return !player.world.isRemote; }
            protected boolean empty(ItemStack stack) { return stack.isEmpty(); }
            protected boolean tool(ItemStack stack) { return stack.getItem() == DiningRegistration.cutlery(); }
            protected boolean displayable(ItemStack stack) {
                return !stack.isEmpty() && (stack.getItem() instanceof ItemFood || !(stack.getItem() instanceof ItemBlock));
            }
            protected boolean sneaking() { return player.isSneaking(); }
            protected EnumHand main() { return EnumHand.MAIN_HAND; }
            protected EnumHand off() { return EnumHand.OFF_HAND; }
            protected ItemStack held(EnumHand h) { return player.getHeldItem(h); }
            protected ItemStack takeOne(EnumHand h) {
                if (!player.capabilities.isCreativeMode) return held(h).splitStack(1);
                ItemStack one = held(h).copy();
                one.setCount(1);
                return one;
            }
            protected void give(EnumHand h, ItemStack stack) { player.setHeldItem(h, stack); }
            protected void stow(ItemStack stack) {
                if (!player.inventory.addItemStackToInventory(stack)) player.dropItem(stack, false);
            }
            protected boolean eat(int slot, int serving, EnumHand h) { return PlateMeal.start(tile, slot, serving, player, h); }
            protected void takeDish(int slot, EnumHand h) {
                java.util.List<ItemStack> loose = tile.dining.remove(slot, tile.layout().at(slot));
                give(h, tile.take(slot));
                for (ItemStack drop : loose) stow(drop);
                if (tile.layout().count() == 0) player.world.setBlockToAir(tile.getPos());
            }
            protected void sync() { tile.sync(); }
        };
        return action.use(tile.layout(), hand, x, y, z);
    }

    /** A utensil can sit over an empty part of the footprint where the ray hits the support. */
    @SubscribeEvent public static void support(PlayerInteractEvent.RightClickBlock event) {
        EntityPlayer player = event.getEntityPlayer();
        if (player.isSpectator()) return;
        Vec3d hit = event.getHitVec();
        if (hit == null) return;
        BlockPos clicked = event.getPos();
        boolean top = event.getFace() == EnumFacing.UP;
        net.minecraft.tileentity.TileEntity tile = player.world.getTileEntity(clicked);
        boolean support = !(tile instanceof PaintedPotEntity);
        if (support && top) {
            clicked = clicked.up();
            tile = player.world.getTileEntity(clicked);
        }
        if (!(tile instanceof PaintedPotEntity)) return;
        PaintedPotEntity pots = (PaintedPotEntity) tile;
        double x = hit.x - clicked.getX(), y = hit.y - clicked.getY(), z = hit.z - clicked.getZ();
        int setting = TableSetting.settingAt(x, y, z, pots.layout());
        if (support && setting < 0 || !support && setting < 0 && !player.isSneaking()) return;
        if (!use(pots, player, event.getHand(), x, y, z)) return;
        event.setCancellationResult(EnumActionResult.SUCCESS);
        event.setCanceled(true);
    }

    static RayTraceResult aim(EntityPlayer player) {
        Vec3d eye = player.getPositionEyes(1);
        double reach = player.getEntityAttribute(EntityPlayer.REACH_DISTANCE).getAttributeValue();
        return player.world.rayTraceBlocks(eye, eye.add(player.getLookVec().scale(reach)), false, false, false);
    }

    public static RayTraceResult hitSetting(PaintedPotEntity tile, Vec3d from, Vec3d to, RayTraceResult best) {
        if (!tile.dining.hasVisuals()) return best;
        for (int slot = 4; slot < 8; slot++) {
            if (tile.dining.utensil(slot).isEmpty()) continue;
            for (int side = 0; side < 2; side++) {
                boolean fork = side == 0;
                double x = TableSetting.utensilX(slot, fork), z = TableSetting.utensilZ(slot, fork);
                double w = TableSetting.halfX(slot, fork), d = TableSetting.halfZ(slot, fork);
                AxisAlignedBB bounds = new AxisAlignedBB(x - w, 0, z - d, x + w, .04, z + d).offset(tile.getPos());
                RayTraceResult hit = bounds.calculateIntercept(from, to);
                if (hit != null && (best == null || from.squareDistanceTo(hit.hitVec) < from.squareDistanceTo(best.hitVec))) {
                    best = new RayTraceResult(hit.hitVec, hit.sideHit, tile.getPos());
                }
            }
        }
        return best;
    }

    public static ItemStack pickSetting(PaintedPotEntity tile, Vec3d hit) {
        BlockPos pos = tile.getPos();
        int slot = TableSetting.settingAt(hit.x - pos.getX(), hit.y - pos.getY(), hit.z - pos.getZ(), tile.layout());
        return slot < 0 ? ItemStack.EMPTY : tile.dining.utensil(slot).copy();
    }

    public static boolean breakSetting(PaintedPotEntity tile, EntityPlayer player) {
        RayTraceResult ray = aim(player);
        if (ray == null || !ray.getBlockPos().equals(tile.getPos())) return false;
        Vec3d p = ray.hitVec;
        BlockPos pos = ray.getBlockPos();
        int setting = TableSetting.settingAt(p.x - pos.getX(), p.y - pos.getY(), p.z - pos.getZ(), tile.layout());
        if (setting < 0 || tile.dining.utensil(setting).isEmpty()) return false;
        if (!player.world.isRemote) {
            if (!player.capabilities.isCreativeMode) player.dropItem(tile.dining.utensil(setting), false);
            tile.dining.placeTool(setting, ItemStack.EMPTY);
            tile.sync();
        }
        return true;
    }
    private Dining() {}
}
