package net.modcrafters.minecraft.primalpottery.pottery;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.modcrafters.minecraft.primalpottery.block.ModBlocks;
import net.modcrafters.minecraft.primalpottery.block.PotteryBlockEntity;
import net.modcrafters.minecraft.primalpottery.block.PotteryWheelBlock;
import net.modcrafters.minecraft.primalpottery.item.ModItems;
import net.modcrafters.minecraft.primalpottery.item.PotteryItem;
import org.jspecify.annotations.Nullable;

public final class Placement {
    private Placement() {
    }

    public static @Nullable AABB outline(Level level, @Nullable Player player, BlockHitResult hit) {
        BlockPos pos = hit.getBlockPos();
        var state = level.getBlockState(pos);
        if (state.is(ModBlocks.WHEEL)) {
            return PotteryWheelBlock.outline(state, pos);
        }
        if (player == null) return null;
        ItemStack held = player.getMainHandItem().isEmpty() ? player.getOffhandItem() : player.getMainHandItem();
        if (!held.is(ModItems.POTTERY)) {
            return null;
        }
        Pottery profile = PotteryItem.read(held);
        PotteryBlockEntity pottery = existingPottery(level, pos, hit.getDirection());
        if (pottery != null) {
            pos = pottery.getBlockPos();
            int part = destination(
                    pottery,
                    PartHits.placementSlot(profile, pos, hit.getLocation(), hit.getDirection()),
                    player.isShiftKeyDown(),
                    hit.getDirection(), profile
            );
            if (part < 0) {
                return null;
            }
            return PotteryBlockEntity.box(part, profile.size()).move(pos);
        }
        if (hit.getDirection() != Direction.UP) {
            return null;
        }
        BlockPos above = pos.above();
        return PotteryBlockEntity.box(PartHits.placementSlot(profile, pos, hit.getLocation(), hit.getDirection()), profile.size()).move(above);
    }

    public static Vec3 reachEnd(Player player) {
        Vec3 from = player.getEyePosition();
        return from.add(player.getViewVector(1).scale(player.blockInteractionRange() + 1));
    }

    public static boolean holding(ItemStack stack) {
        return stack.is(ModItems.POTTERY);
    }

    public static @Nullable PotteryBlockEntity existingPottery(Level level, BlockPos clicked, Direction face) {
        if (level.getBlockEntity(clicked) instanceof PotteryBlockEntity pottery) return pottery;
        // A ray through an empty slot hits the support beneath the pottery block.
        if (face == Direction.UP && level.getBlockEntity(clicked.above()) instanceof PotteryBlockEntity pottery) return pottery;
        return null;
    }

    public static int destination(PotteryBlockEntity pottery, int part, boolean sneak, Direction face, Pottery profile) {
        if (profile.size() == Pottery.Size.LARGE) return pottery.canPlace(0, profile) ? 0 : -1;
        if (pottery.canPlace(part, profile)) return part;
        if (!sneak) return -1;
        if (profile.isPlate()) {
            for (int step = 1; step < 4; step++) {
                int next = 4 + (part - 4 + step) % 4;
                if (pottery.canPlace(next, profile)) return next;
            }
        } else {
            int facing = PartHits.beside(part, face);
            if (pottery.canPlace(facing, profile)) return facing;
            for (int next : PartHits.neighbors(part)) {
                if (pottery.canPlace(next, profile)) return next;
            }
        }
        return -1;
    }

}
