package potterycheck;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.phys.*;
import net.modcrafters.minecraft.primalpottery.forge.ForgeStackProfiles;
import net.modcrafters.minecraft.primalpottery.forge.PaintedPotEntity;
import net.modcrafters.minecraft.primalpottery.forge.PrimalPotteryForge;
import net.modcrafters.minecraft.primalpottery.forge.WheelEntity;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;

/** Exercises the wheel item, block use, inventory and real furnace tick path in the disposable world. */
public final class WheelGameplay {
    public static final BlockPos BASE = new BlockPos(44, 80, 4);
    private final ServerLevel level;
    private final ServerPlayer player;
    private final Pottery expected;

    public WheelGameplay(ServerLevel level, ServerPlayer player, Pottery expected) {
        this.level = level;
        this.player = player;
        this.expected = expected;
    }
    public void start() {
        for (int x = -2; x <= 2; x++) for (int z = -4; z <= 2; z++) {
            level.setBlockAndUpdate(BASE.offset(x, -1, z), Blocks.STONE.defaultBlockState());
        }
        player.connection.teleport(44.5, 80, 1.5, 0, 12);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(PrimalPotteryForge.WHEEL.get()));
        place(BASE);
        use(InteractionHand.OFF_HAND, .08, .96, .12);
        check(player.getItemInHand(InteractionHand.OFF_HAND).isEmpty(), "Blueprint did not move onto table");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CLAY_BALL));
        use(InteractionHand.MAIN_HAND, .5, 1, .5);
        for (int kick = 0; kick < 5; kick++) use(InteractionHand.MAIN_HAND, .5, .25, .1);
        check(wheel().clay.target() != null && wheel().clay.momentum() == 120, "Clay or kicks missing");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }
    public boolean finished() { return wheel().clay.worked() == 100; }
    public void fire() {
        use(InteractionHand.MAIN_HAND, .5, 1, .5);
        ItemStack raw = player.getItemInHand(InteractionHand.MAIN_HAND);
        same(ForgeStackProfiles.INSTANCE.read(raw));
        check(raw.getItem() == PrimalPotteryForge.RAW.get(), "Did not take unfired clay");
        BlockPos oven = BASE.east(2);
        level.setBlockAndUpdate(oven, Blocks.FURNACE.defaultBlockState());
        FurnaceBlockEntity furnace = (FurnaceBlockEntity) level.getBlockEntity(oven);
        furnace.setItem(0, raw);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        furnace.setItem(1, new ItemStack(Items.COAL));
    }
    public boolean fired() {
        FurnaceBlockEntity furnace = (FurnaceBlockEntity) level.getBlockEntity(BASE.east(2));
        return !furnace.getItem(2).isEmpty();
    }
    public void verify() {
        FurnaceBlockEntity furnace = (FurnaceBlockEntity) level.getBlockEntity(BASE.east(2));
        ItemStack fired = furnace.removeItemNoUpdate(2);
        same(ForgeStackProfiles.INSTANCE.read(fired));
        player.setItemInHand(InteractionHand.MAIN_HAND, fired);
        BlockPos potPos = BASE.west();
        place(potPos);
        PaintedPotEntity pot = (PaintedPotEntity) level.getBlockEntity(potPos);
        same(ForgeStackProfiles.INSTANCE.read(level.getBlockState(potPos).getCloneItemStack(new BlockHitResult(Vec3.atCenterOf(potPos), Direction.UP, potPos, false),
                level, potPos, player)));
        check(pot != null, "Missing fired vessel");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        use(InteractionHand.MAIN_HAND, .08, .96, .12);
        same(ForgeStackProfiles.INSTANCE.read(player.getItemInHand(InteractionHand.MAIN_HAND)));
        check(wheel().blueprintStack().isEmpty(), "Blueprint stayed on the wheel");
        level.destroyBlock(BASE.above(), true);
        check(level.isEmptyBlock(BASE), "Breaking the head left a second wheel");
        System.out.println("POTTERY VERIFIED wheel: install, spin, take, furnace, place, pick and retrieve blueprint");
    }

    private WheelEntity wheel() { return (WheelEntity) level.getBlockEntity(BASE); }

    private void place(BlockPos pos) {
        var hit = new BlockHitResult(Vec3.atBottomCenterOf(pos), Direction.UP, pos.below(), false);
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
    }
    private void use(InteractionHand hand, double x, double y, double z) {
        var hit = new BlockHitResult(Vec3.atLowerCornerOf(BASE).add(x, y, z), Direction.UP, BASE, false);
        check(level.getBlockState(BASE).use(level, player, hand, hit).consumesAction(), "Wheel use");
    }
    private void same(Pottery shape) {
        check(shape != null && shape.size() == expected.size() && shape.discs().equals(expected.discs())
                && shape.paint().equals(expected.paint()), "Wheel or furnace lost the profile");
    }
    private static void check(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
}
