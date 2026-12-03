package potterycheck;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.modcrafters.minecraft.primalpottery.legacy.ForgeStackProfiles;
import net.modcrafters.minecraft.primalpottery.legacy.PaintedPotEntity;
import net.modcrafters.minecraft.primalpottery.legacy.PrimalPotteryForge;
import net.modcrafters.minecraft.primalpottery.legacy.WheelEntity;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;

/** Exercises the wheel item, block use, inventory and real furnace tick path in the disposable world. */
public final class WheelGameplay {
    public static final BlockPos BASE = new BlockPos(44, 80, 4);
    private final WorldServer level;
    private final EntityPlayerMP player;
    private final Pottery expected;

    public WheelGameplay(WorldServer level, EntityPlayerMP player, Pottery expected) {
        this.level = level;
        this.player = player;
        this.expected = expected;
    }
    public void start() {
        for (int x = -2; x <= 2; x++) for (int z = -4; z <= 2; z++) {
            level.setBlockState(BASE.add(x, -1, z), Blocks.STONE.getDefaultState());
        }
        player.connection.setPlayerLocation(44.5, 80, 1.5, 0, 12);
        player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(PrimalPotteryForge.WHEEL));
        place(BASE);
        use(EnumHand.OFF_HAND, .08, .96, .12);
        check(player.getHeldItem(EnumHand.OFF_HAND).isEmpty(), "Blueprint did not move onto table");
        player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(Items.CLAY_BALL));
        use(EnumHand.MAIN_HAND, .5, 1, .5);
        for (int kick = 0; kick < 5; kick++) use(EnumHand.MAIN_HAND, .5, .25, .1);
        check(wheel().clay.target() != null && wheel().clay.momentum() == 120, "Clay or kicks missing");
        player.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
    }
    public boolean finished() { return wheel().clay.worked() == 100; }
    public void fire() {
        use(EnumHand.MAIN_HAND, .5, 1, .5);
        ItemStack raw = player.getHeldItem(EnumHand.MAIN_HAND);
        same(ForgeStackProfiles.INSTANCE.read(raw));
        check(raw.getItem() == PrimalPotteryForge.RAW, "Did not take unfired clay");
        BlockPos oven = BASE.east(2);
        level.setBlockState(oven, Blocks.FURNACE.getDefaultState());
        TileEntityFurnace furnace = (TileEntityFurnace) level.getTileEntity(oven);
        furnace.setInventorySlotContents(0, raw);
        player.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
        furnace.setInventorySlotContents(1, new ItemStack(Items.COAL));
    }
    public boolean fired() {
        TileEntityFurnace furnace = (TileEntityFurnace) level.getTileEntity(BASE.east(2));
        return !furnace.getStackInSlot(2).isEmpty();
    }
    public void verify() {
        TileEntityFurnace furnace = (TileEntityFurnace) level.getTileEntity(BASE.east(2));
        ItemStack fired = furnace.removeStackFromSlot(2);
        same(ForgeStackProfiles.INSTANCE.read(fired));
        player.setHeldItem(EnumHand.MAIN_HAND, fired);
        BlockPos potPos = BASE.west();
        place(potPos);
        PaintedPotEntity pot = (PaintedPotEntity) level.getTileEntity(potPos);
        same(ForgeStackProfiles.INSTANCE.read(level.getBlockState(potPos).getBlock().getPickBlock(level.getBlockState(potPos),
                new net.minecraft.util.math.RayTraceResult(player.getPositionVector(), EnumFacing.UP, potPos), level, potPos, player)));
        check(pot != null, "Missing fired vessel");
        player.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
        use(EnumHand.MAIN_HAND, .08, .96, .12);
        same(ForgeStackProfiles.INSTANCE.read(player.getHeldItem(EnumHand.MAIN_HAND)));
        check(wheel().blueprintStack().isEmpty(), "Blueprint stayed on the wheel");
        level.destroyBlock(BASE.up(), true);
        check(level.isAirBlock(BASE), "Breaking the head left a second wheel");
        System.out.println("POTTERY VERIFIED wheel: install, spin, take, furnace, place, pick and retrieve blueprint");
    }

    private WheelEntity wheel() { return (WheelEntity) level.getTileEntity(BASE); }

    private void place(BlockPos pos) {
        player.getHeldItemMainhand().onItemUse(player, level, pos.down(), EnumHand.MAIN_HAND, EnumFacing.UP, .5F, 1, .5F);
    }
    private void use(EnumHand hand, double x, double y, double z) {
        IBlockState state = level.getBlockState(BASE);
        check(state.getBlock().onBlockActivated(level, BASE, state, player, hand, EnumFacing.UP, (float) x, (float) y, (float) z), "Wheel use");
    }
    private void same(Pottery shape) {
        check(shape != null && shape.size() == expected.size() && shape.discs().equals(expected.discs())
                && shape.paint().equals(expected.paint()), "Wheel or furnace lost the profile");
    }
    private static void check(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
}
