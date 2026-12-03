package potterycheck;

import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.phys.*;
import net.modcrafters.minecraft.primalpottery.forge.*;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;

/** Exercises shared footprints through the block item and survival harvest, and tests hopper-style furnace input. */
final class PlacementGameplay {
    private static final BlockPos SITE = WheelGameplay.BASE.west(2);
    private static final BlockPos OVEN = WheelGameplay.BASE.east(2);
    private static final Pottery FIRST = Pottery.jug().withHeight(10);
    private static final Pottery SECOND = Pottery.jug().withHeight(14);

    static void verify(ServerLevel level, ServerPlayer player) {
        level.removeBlock(SITE, false);
        place(level, player, FIRST, .25F);
        place(level, player, SECOND, .75F);
        PaintedPotEntity pots = (PaintedPotEntity) level.getBlockEntity(SITE);
        check(pots != null && pots.layout().count() == 2, "Two distinct pottery items should share a block");
        var ray = new BlockHitResult(Vec3.atLowerCornerOf(SITE).add(.75, .5, .25), Direction.UP, SITE, false);
        ItemStack picked = level.getBlockState(SITE).getCloneItemStack(ray, level, SITE, player);
        var previousMode = player.gameMode.getGameModeForPlayer();
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        player.moveTo(SITE.getX() + .75, SITE.getY() + 1, SITE.getZ() + .25, 0, 90);
        player.gameMode.destroyBlock(SITE);
        player.setGameMode(previousMode);
        check(ForgeStackProfiles.INSTANCE.read(picked).discs().equals(SECOND.discs()), "Picked neighbor");
        check(pots.layout().count() == 1 && pots.profile().discs().equals(FIRST.discs()), "Targeted harvest removed neighbor");
        check(!level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(SITE).inflate(1),
                drop -> drop.getItem().getItem() == net.minecraft.world.item.Item.byBlock(level.getBlockState(SITE).getBlock())
                        && PaintedPotEntity.fromStack(drop.getItem()).discs().equals(SECOND.discs())).isEmpty(), "Missing harvested pottery drop");
        FurnaceBlockEntity furnace = (FurnaceBlockEntity) level.getBlockEntity(OVEN);
        ItemStack output = shaped(false, FIRST);
        furnace.setItem(2, output);
        furnace.setItem(0, shaped(true, SECOND));
        furnace.setItem(1, new ItemStack(Items.COAL));
        tick(level, furnace);
        check(furnace.getItem(2).getCount() == 1 && !furnace.getItem(0).isEmpty(), "Furnace merged different shapes");
        furnace.setItem(0, shaped(true, FIRST));
        tick(level, furnace);
        check(furnace.getItem(2).getCount() == 2 && furnace.getItem(0).isEmpty(), "Matching pottery failed to stack");
        System.out.println("POTTERY VERIFIED selective survival harvest, pick and occupied furnace output");
    }

    private static void place(ServerLevel level, ServerPlayer player, Pottery shape, float x) {
        ItemStack item = shaped(false, shape);
        player.setItemInHand(InteractionHand.MAIN_HAND, item);
        var hit = new BlockHitResult(Vec3.atLowerCornerOf(SITE).add(x, 0, .25), Direction.UP, SITE.below(), false);
        item.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
    }
    private static ItemStack shaped(boolean raw, Pottery shape) {
        ItemStack stack = raw ? new ItemStack(PrimalPotteryForge.RAW.get()) : new ItemStack(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("primalpottery", "pottery")));
        ForgeStackProfiles.INSTANCE.write(stack, shape);
        return stack;
    }
    private static void tick(ServerLevel level, FurnaceBlockEntity furnace) {
        for (int i = 0; i < 205; i++) AbstractFurnaceBlockEntity.serverTick(level, OVEN, level.getBlockState(OVEN), furnace);
    }
    private static void check(boolean passed, String message) { if (!passed) throw new AssertionError(message); }
    private PlacementGameplay() {}
}
