package potterycheck;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.WorldServer;
import net.modcrafters.minecraft.primalpottery.legacy.*;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;

/** Exercises shared footprints through the block item and survival harvest, and tests hopper-style furnace input. */
final class PlacementGameplay {
    private static final BlockPos SITE = WheelGameplay.BASE.west(2);
    private static final BlockPos OVEN = WheelGameplay.BASE.east(2);
    private static final Pottery FIRST = Pottery.jug().withHeight(10);
    private static final Pottery SECOND = Pottery.jug().withHeight(14);

    static void verify(WorldServer level, EntityPlayerMP player) {
        level.setBlockToAir(SITE);
        place(level, player, FIRST, .25F);
        place(level, player, SECOND, .75F);
        PaintedPotEntity pots = (PaintedPotEntity) level.getTileEntity(SITE);
        check(pots != null && pots.layout().count() == 2, "Two distinct pottery items should share a block");
        RayTraceResult ray = new RayTraceResult(new Vec3d(SITE).addVector(.75, .5, .25), EnumFacing.UP, SITE);
        ItemStack picked = level.getBlockState(SITE).getBlock().getPickBlock(level.getBlockState(SITE), ray, level, SITE, player);
        net.minecraft.world.GameType previousMode = player.interactionManager.getGameType();
        player.setGameType(net.minecraft.world.GameType.SURVIVAL);
        player.setPositionAndRotation(SITE.getX() + .75, SITE.getY() + 1, SITE.getZ() + .25, 0, 90);
        player.interactionManager.tryHarvestBlock(SITE);
        player.setGameType(previousMode);
        check(ForgeStackProfiles.INSTANCE.read(picked).discs().equals(SECOND.discs()), "Picked neighbor");
        check(pots.layout().count() == 1 && pots.profile().discs().equals(FIRST.discs()), "Targeted harvest removed neighbor");
        check(!level.getEntitiesWithinAABB(net.minecraft.entity.item.EntityItem.class, new AxisAlignedBB(SITE).grow(1),
                drop -> drop.getItem().getItem() == net.minecraft.item.Item.getItemFromBlock(PrimalPotteryForge.POT)
                        && PaintedPotEntity.fromStack(drop.getItem()).discs().equals(SECOND.discs())).isEmpty(), "Missing harvested pottery drop");
        TileEntityFurnace furnace = (TileEntityFurnace) level.getTileEntity(OVEN);
        ItemStack output = shaped(false, FIRST);
        furnace.setInventorySlotContents(2, output);
        furnace.setInventorySlotContents(0, shaped(true, SECOND));
        furnace.setInventorySlotContents(1, new ItemStack(Items.COAL));
        tick(level, furnace);
        check(furnace.getStackInSlot(2).getCount() == 1 && !furnace.getStackInSlot(0).isEmpty(), "Furnace merged different shapes");
        furnace.setInventorySlotContents(0, shaped(true, FIRST));
        tick(level, furnace);
        check(furnace.getStackInSlot(2).getCount() == 2 && furnace.getStackInSlot(0).isEmpty(), "Matching pottery failed to stack");
        System.out.println("POTTERY VERIFIED selective survival harvest, pick and occupied furnace output");
    }

    private static void place(WorldServer level, EntityPlayerMP player, Pottery shape, float x) {
        ItemStack item = shaped(false, shape);
        player.setHeldItem(EnumHand.MAIN_HAND, item);
        item.onItemUse(player, level, SITE.down(), EnumHand.MAIN_HAND, EnumFacing.UP, x, 1, .25F);
    }
    private static ItemStack shaped(boolean raw, Pottery shape) {
        ItemStack stack = raw ? new ItemStack(PrimalPotteryForge.RAW) : new ItemStack(PrimalPotteryForge.POT);
        ForgeStackProfiles.INSTANCE.write(stack, shape);
        return stack;
    }
    private static void tick(WorldServer level, TileEntityFurnace furnace) {
        for (int i = 0; i < 205; i++) furnace.update();
    }
    private static void check(boolean passed, String message) { if (!passed) throw new AssertionError(message); }
    private PlacementGameplay() {}
}
