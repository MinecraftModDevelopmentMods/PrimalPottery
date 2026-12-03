package net.modcrafters.minecraft.primalpottery.forge.dining;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.modcrafters.minecraft.primalpottery.dining.DiningUse;
import net.modcrafters.minecraft.primalpottery.dining.TableSetting;
import net.modcrafters.minecraft.primalpottery.forge.PaintedPotEntity;

@Mod.EventBusSubscriber(modid = "primalpottery")
public final class Dining {
    public static boolean use(PaintedPotEntity tile, Player player, InteractionHand hand, double x, double y, double z) {
        if (PlateMeal.blocksRepeat(player)) return true;
        DiningUse<ItemStack, InteractionHand> action = new DiningUse<ItemStack, InteractionHand>(tile.dining, ItemStack.EMPTY) {
            protected boolean server() { return !player.level().isClientSide; }
            protected boolean empty(ItemStack stack) { return stack.isEmpty(); }
            protected boolean tool(ItemStack stack) { return stack.getItem() == DiningRegistration.cutlery(); }
            protected boolean displayable(ItemStack stack) {
                return !stack.isEmpty() && (stack.isEdible() || !(stack.getItem() instanceof BlockItem));
            }
            protected boolean sneaking() { return player.isShiftKeyDown(); }
            protected InteractionHand main() { return InteractionHand.MAIN_HAND; }
            protected InteractionHand off() { return InteractionHand.OFF_HAND; }
            protected ItemStack held(InteractionHand h) { return player.getItemInHand(h); }
            protected ItemStack takeOne(InteractionHand h) {
                if (!player.getAbilities().instabuild) return held(h).split(1);
                ItemStack one = held(h).copy();
                one.setCount(1);
                return one;
            }
            protected void give(InteractionHand h, ItemStack stack) { player.setItemInHand(h, stack); }
            protected void stow(ItemStack stack) {
                if (!player.getInventory().add(stack)) player.drop(stack, false);
            }
            protected boolean eat(int slot, int serving, InteractionHand h) { return PlateMeal.start(tile, slot, serving, player, h); }
            protected void takeDish(int slot, InteractionHand h) {
                java.util.List<ItemStack> loose = tile.dining.remove(slot, tile.layout().at(slot));
                give(h, tile.take(slot));
                for (ItemStack drop : loose) stow(drop);
                if (tile.layout().count() == 0) player.level().removeBlock(tile.getBlockPos(), false);
            }
            protected void sync() { tile.sync(); }
        };
        return action.use(tile.layout(), hand, x, y, z);
    }

    /** A utensil can sit over an empty part of the footprint where the ray hits the support. */
    @SubscribeEvent public static void support(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        if (player.isSpectator()) return;
        Vec3 hit = event.getHitVec().getLocation();
        BlockPos clicked = event.getPos();
        boolean top = event.getFace() == Direction.UP;
        var tile = player.level().getBlockEntity(clicked);
        boolean support = !(tile instanceof PaintedPotEntity);
        if (support && top) {
            clicked = clicked.above();
            tile = player.level().getBlockEntity(clicked);
        }
        if (!(tile instanceof PaintedPotEntity)) return;
        PaintedPotEntity pots = (PaintedPotEntity) tile;
        double x = hit.x - clicked.getX(), y = hit.y - clicked.getY(), z = hit.z - clicked.getZ();
        int setting = TableSetting.settingAt(x, y, z, pots.layout());
        if (support && setting < 0 || !support && setting < 0 && !player.isShiftKeyDown()) return;
        if (!use(pots, player, event.getHand(), x, y, z)) return;
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }

    static BlockHitResult aim(Player player) {
        HitResult hit = player.pick(player.getBlockReach(), 1, false);
        return hit.getType() == HitResult.Type.BLOCK ? (BlockHitResult) hit : null;
    }

    public static VoxelShape outline(PaintedPotEntity tile, VoxelShape shape) {
        if (!tile.dining.hasVisuals()) return shape;
        for (int slot = 4; slot < 8; slot++) {
            if (tile.dining.utensil(slot).isEmpty()) continue;
            for (int side = 0; side < 2; side++) {
                boolean fork = side == 0;
                double x = TableSetting.utensilX(slot, fork), z = TableSetting.utensilZ(slot, fork);
                double w = TableSetting.halfX(slot, fork), d = TableSetting.halfZ(slot, fork);
                shape = Shapes.or(shape, Shapes.box(x - w, 0, z - d, x + w, .04, z + d));
            }
        }
        return shape;
    }

    public static ItemStack pickSetting(PaintedPotEntity tile, Vec3 hit) {
        BlockPos pos = tile.getBlockPos();
        int slot = TableSetting.settingAt(hit.x - pos.getX(), hit.y - pos.getY(), hit.z - pos.getZ(), tile.layout());
        return slot < 0 ? ItemStack.EMPTY : tile.dining.utensil(slot).copy();
    }

    public static boolean breakSetting(PaintedPotEntity tile, Player player) {
        BlockHitResult ray = aim(player);
        if (ray == null || !ray.getBlockPos().equals(tile.getBlockPos())) return false;
        Vec3 p = ray.getLocation();
        BlockPos pos = ray.getBlockPos();
        int setting = TableSetting.settingAt(p.x - pos.getX(), p.y - pos.getY(), p.z - pos.getZ(), tile.layout());
        if (setting < 0 || tile.dining.utensil(setting).isEmpty()) return false;
        if (!player.level().isClientSide) {
            if (!player.getAbilities().instabuild) player.drop(tile.dining.utensil(setting), false);
            tile.dining.placeTool(setting, ItemStack.EMPTY);
            tile.sync();
        }
        return true;
    }
    private Dining() {}
}
