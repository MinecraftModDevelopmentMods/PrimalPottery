package potterycheck;

import java.util.Arrays;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.modcrafters.minecraft.primalpottery.legacy.*;
import net.modcrafters.minecraft.primalpottery.pottery.*;

/** Uses the same held, placed and lid packet actions as the player in the disposable test world. */
public final class VesselGameplay {
    private static final EnumHand HAND = EnumHand.MAIN_HAND;
    private static final BlockPos PLACED = new BlockPos(55, 80, 4);
    private static final BlockPos WATER = new BlockPos(55, 81, 5);
    private static final int SLOT = PotteryLayout.CENTER;

    static volatile ItemStack water, planter;

    public static void verify(WorldServer level, EntityPlayerMP player) {
        ItemStack original = player.getHeldItem(HAND);
        ItemStack offhand = player.getHeldItem(EnumHand.OFF_HAND);
        player.setHeldItem(EnumHand.OFF_HAND, ItemStack.EMPTY);
        double x = player.posX, y = player.posY, z = player.posZ;
        float yaw = player.rotationYaw, pitch = player.rotationPitch;
        try {
            player.connection.setPlayerLocation(55.5, 80, 2.5, 0, 0);
            verifyVessels(level, player);
        } finally {
            level.setBlockToAir(WATER);
            level.setBlockToAir(PLACED);
            player.connection.setPlayerLocation(x, y, z, yaw, pitch);
            player.setHeldItem(HAND, original);
            player.setHeldItem(EnumHand.OFF_HAND, offhand);
        }
    }

    private static void verifyVessels(WorldServer level, EntityPlayerMP player) {
        Block block = PrimalPotteryForge.POT;
        Pottery shape = new Pottery(Pottery.Size.LARGE, Arrays.asList(new PotteryDisc(1, 16, 14), new PotteryDisc(30, 16, 14), new PotteryDisc(1, 16, 0)));
        int capacity = shape.classify().volume();
        require(capacity >= 1000 && shape.cover() != null, "Large planter fixture");
        ItemStack empty = new ItemStack(block);
        ForgeStackProfiles.INSTANCE.write(empty, shape);

        level.setBlockState(WATER, Blocks.FLOWING_WATER.getDefaultState().withProperty(net.minecraft.block.BlockLiquid.LEVEL, 2));
        player.setHeldItem(HAND, empty.copy());
        VesselInteractions.setLid(player, HAND, null, -1, true);
        require(VesselData.lid(player.getHeldItem(HAND)), "Held lid did not close");
        VesselInteractions.useHeld(player, HAND);
        require(VesselData.amount(player.getHeldItem(HAND)) == 0, "Closed lid admitted water");
        VesselInteractions.setLid(player, HAND, null, -1, false);
        VesselInteractions.useHeld(player, HAND);
        ItemStack filled = player.getHeldItem(HAND);
        require(VesselData.amount(filled) == capacity && VesselData.fluidId(filled).equals("minecraft:water"), "Flowing water fill");
        require(level.getBlockState(WATER).getBlock() == Blocks.FLOWING_WATER, "Filling consumed the water");
        water = filled.copy();
        require(filled.getMaxStackSize() == 1, "Filled vessel stack limit");

        level.setBlockState(PLACED, block.getDefaultState());
        block.onBlockPlacedBy(level, PLACED, block.getDefaultState(), player, empty);
        PaintedPotEntity tile = (PaintedPotEntity) level.getTileEntity(PLACED);
        ItemStack pot = tile.stack(SLOT);
        VesselInteractions.setLid(player, HAND, PLACED, SLOT, true);
        require(VesselData.lid(pot), "Placed lid did not close");
        VesselInteractions.usePlaced(tile, SLOT, player, HAND);
        require(VesselData.amount(filled) == capacity && VesselData.amount(pot) == 0, "Poured through a closed lid");
        VesselInteractions.setLid(player, HAND, PLACED, SLOT, false);
        VesselData.storeFluid(pot, "minecraft:lava", 42);
        require(VesselInteractions.light(tile) > 0, "Lava did not emit light");
        VesselInteractions.usePlaced(tile, SLOT, player, HAND);
        require(VesselData.amount(pot) == 42 && VesselData.amount(filled) == capacity, "Mixed water and lava");
        VesselData.storeFluid(pot, "minecraft:water", 42);
        VesselInteractions.usePlaced(tile, SLOT, player, HAND);
        require(VesselData.amount(pot) == capacity && VesselData.amount(filled) == 42, "Partial pour lost liquid");

        ItemStack dirt = new ItemStack(Blocks.DIRT);
        player.setHeldItem(HAND, dirt);
        VesselInteractions.usePlaced(tile, SLOT, player, HAND);
        require(!VesselData.planted(pot), "Put soil in a full pot");
        VesselData.storeFluid(pot, "", 0);
        VesselInteractions.usePlaced(tile, SLOT, player, HAND);
        require(VesselData.soil(pot) == Blocks.DIRT, "Could not install soil");
        VesselInteractions.setLid(player, HAND, PLACED, SLOT, true);
        require(!VesselData.lid(pot), "Closed a planted pot");
        ItemStack saplings = new ItemStack(Blocks.SAPLING, 2);
        player.setHeldItem(HAND, saplings);
        VesselInteractions.usePlaced(tile, SLOT, player, HAND);
        require(VesselData.plant(pot) == Blocks.SAPLING && !pot.getTagCompound().getTagList("tree", 10).hasNoTags(), "Miniature oak failed to generate");
        NBTTagList before = pot.getTagCompound().getTagList("tree", 10).copy();
        int remaining = saplings.getCount();
        VesselInteractions.usePlaced(tile, SLOT, player, HAND);
        require(saplings.getCount() == remaining && !pot.getTagCompound().getTagList("tree", 10).equals(before), "Miniature oak reroll");
        ItemStack saved = new ItemStack(pot.writeToNBT(new net.minecraft.nbt.NBTTagCompound()).copy());
        require(saved.getTagCompound().getTagList("tree", 10).equals(pot.getTagCompound().getTagList("tree", 10)), "Planter tree lost in saved item");
        planter = saved.copy();
        List<ItemStack> drops = VesselInteractions.dropPlanting(saved);
        require(drops.size() == 2 && drops.get(0).getItem() == saplings.getItem() && drops.get(1).getItem() == new ItemStack(Blocks.DIRT).getItem()
                && !VesselData.planted(saved), "Break did not return plant and soil separately");
        player.setHeldItem(HAND, ItemStack.EMPTY);
        VesselInteractions.usePlaced(tile, SLOT, player, HAND);
        require(VesselData.plant(pot) == Blocks.AIR && VesselData.soil(pot) == Blocks.DIRT, "Empty hand did not remove the plant first");
        player.setHeldItem(HAND, ItemStack.EMPTY);
        VesselInteractions.usePlaced(tile, SLOT, player, HAND);
        require(!VesselData.planted(pot), "Empty hand did not remove the soil");
        System.out.println("POTTERY VERIFIED vessels: held/placed lids, flowing fill, transfer, light, soil, miniature tree, reroll and drops");
    }

    private static void require(boolean passed, String message) {
        if (!passed) throw new AssertionError(message);
    }
}
