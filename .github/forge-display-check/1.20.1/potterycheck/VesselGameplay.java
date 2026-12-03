package potterycheck;

import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.nbt.ListTag;
import net.modcrafters.minecraft.primalpottery.forge.*;
import net.modcrafters.minecraft.primalpottery.pottery.*;

/** Uses the same held, placed and lid packet actions as the player in the disposable test world. */
public final class VesselGameplay {
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;
    private static final BlockPos PLACED = new BlockPos(55, 80, 4);
    private static final BlockPos WATER = new BlockPos(55, 81, 5);
    private static final int SLOT = PotteryLayout.CENTER;

    static volatile ItemStack water, planter;

    public static void verify(ServerLevel level, ServerPlayer player) {
        ItemStack original = player.getItemInHand(HAND);
        ItemStack offhand = player.getItemInHand(InteractionHand.OFF_HAND);
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        double x = player.getX(), y = player.getY(), z = player.getZ();
        float yaw = player.getYRot(), pitch = player.getXRot();
        try {
            player.connection.teleport(55.5, 80, 2.5, 0, 0);
            verifyVessels(level, player);
        } finally {
            level.removeBlock(WATER, false);
            level.removeBlock(PLACED, false);
            player.connection.teleport(x, y, z, yaw, pitch);
            player.setItemInHand(HAND, original);
            player.setItemInHand(InteractionHand.OFF_HAND, offhand);
        }
    }

    private static void verifyVessels(ServerLevel level, ServerPlayer player) {
        Block block = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(new net.minecraft.resources.ResourceLocation("primalpottery", "pottery"));
        Pottery shape = new Pottery(Pottery.Size.LARGE, Arrays.asList(new PotteryDisc(1, 16, 14), new PotteryDisc(30, 16, 14), new PotteryDisc(1, 16, 0)));
        int capacity = shape.classify().volume();
        require(capacity >= 1000 && shape.cover() != null, "Large planter fixture");
        ItemStack empty = new ItemStack(block);
        ForgeStackProfiles.INSTANCE.write(empty, shape);

        level.setBlockAndUpdate(WATER, net.minecraft.world.level.material.Fluids.FLOWING_WATER.getFlowing(6, false).createLegacyBlock());
        player.setItemInHand(HAND, empty.copy());
        VesselInteractions.setLid(player, HAND, null, -1, true);
        require(VesselData.lid(player.getItemInHand(HAND)), "Held lid did not close");
        VesselInteractions.useHeld(player, HAND);
        require(VesselData.amount(player.getItemInHand(HAND)) == 0, "Closed lid admitted water");
        VesselInteractions.setLid(player, HAND, null, -1, false);
        VesselInteractions.useHeld(player, HAND);
        ItemStack filled = player.getItemInHand(HAND);
        require(VesselData.amount(filled) == capacity && VesselData.fluidId(filled).equals("minecraft:water"), "Flowing water fill");
        require(level.getBlockState(WATER).getBlock() == Blocks.WATER, "Filling consumed the water");
        water = filled.copy();
        require(filled.getMaxStackSize() == 1, "Filled vessel stack limit");

        level.setBlockAndUpdate(PLACED, block.defaultBlockState());
        block.setPlacedBy(level, PLACED, block.defaultBlockState(), player, empty);
        PaintedPotEntity tile = (PaintedPotEntity) level.getBlockEntity(PLACED);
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
        player.setItemInHand(HAND, dirt);
        VesselInteractions.usePlaced(tile, SLOT, player, HAND);
        require(!VesselData.planted(pot), "Put soil in a full pot");
        VesselData.storeFluid(pot, "", 0);
        VesselInteractions.usePlaced(tile, SLOT, player, HAND);
        require(VesselData.soil(pot) == Blocks.DIRT, "Could not install soil");
        VesselInteractions.setLid(player, HAND, PLACED, SLOT, true);
        require(!VesselData.lid(pot), "Closed a planted pot");
        ItemStack saplings = new ItemStack(Blocks.OAK_SAPLING, 2);
        player.setItemInHand(HAND, saplings);
        VesselInteractions.usePlaced(tile, SLOT, player, HAND);
        require(VesselData.plant(pot) == Blocks.OAK_SAPLING && !pot.getTag().getList("tree", 10).isEmpty(), "Miniature oak failed to generate");
        ListTag before = pot.getTag().getList("tree", 10).copy();
        int remaining = saplings.getCount();
        VesselInteractions.usePlaced(tile, SLOT, player, HAND);
        require(saplings.getCount() == remaining && !pot.getTag().getList("tree", 10).equals(before), "Miniature oak reroll");
        ItemStack saved = ItemStack.of(pot.save(new net.minecraft.nbt.CompoundTag()).copy());
        require(saved.getTag().getList("tree", 10).equals(pot.getTag().getList("tree", 10)), "Planter tree lost in saved item");
        planter = saved.copy();
        List<ItemStack> drops = VesselInteractions.dropPlanting(saved);
        require(drops.size() == 2 && drops.get(0).getItem() == saplings.getItem() && drops.get(1).getItem() == new ItemStack(Blocks.DIRT).getItem()
                && !VesselData.planted(saved), "Break did not return plant and soil separately");
        player.setItemInHand(HAND, ItemStack.EMPTY);
        VesselInteractions.usePlaced(tile, SLOT, player, HAND);
        require(VesselData.plant(pot) == Blocks.AIR && VesselData.soil(pot) == Blocks.DIRT, "Empty hand did not remove the plant first");
        player.setItemInHand(HAND, ItemStack.EMPTY);
        VesselInteractions.usePlaced(tile, SLOT, player, HAND);
        require(!VesselData.planted(pot), "Empty hand did not remove the soil");
        System.out.println("POTTERY VERIFIED vessels: held/placed lids, flowing fill, transfer, light, soil, miniature tree, reroll and drops");
    }

    private static void require(boolean passed, String message) {
        if (!passed) throw new AssertionError(message);
    }
}
