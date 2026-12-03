package potterycheck;

import java.util.Collections;
import java.util.concurrent.Future;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
import net.minecraftforge.registries.ForgeRegistries;
import net.modcrafters.minecraft.primalpottery.forge.ForgeStackProfiles;
import net.modcrafters.minecraft.primalpottery.forge.PaintedPotEntity;
import net.modcrafters.minecraft.primalpottery.forge.dining.*;
import net.modcrafters.minecraft.primalpottery.dining.Diner;
import net.modcrafters.minecraft.primalpottery.dining.TableSetting;
import net.modcrafters.minecraft.primalpottery.pottery.*;

/** One integrated-server player cooks no special test items: vanilla stew supplies the real bowl remainder. */
final class DiningClientCheck {
    private static final BlockPos PLATE = new BlockPos(55, 80, 4), PLATTER = PLATE.east();
    private static final int EDGE = 4;
    private static Future<?> pending;
    private static boolean photographed;
    private enum Step { STEW, AIM_AT_BREAD, RELEASE, CHECK_RELEASE, DONE }
    private static volatile Step step = Step.STEW;
    private static int ticks;
    private static DiningClientCheck scenario;
    private final ServerLevel level;
    private final ServerPlayer player;
    private final GameType previousMode;
    private final int previousFood;
    private long started;

    private DiningClientCheck(ServerLevel level, ServerPlayer player) {
        this.level = level;
        this.player = player;
        previousMode = player.gameMode.getGameModeForPlayer();
        previousFood = player.getFoodData().getFoodLevel();
    }

    static boolean tick(Minecraft client) throws Exception {
        if (pending != null && !pending.isDone()) return false;
        if (pending != null) pending.get();
        if (step == Step.DONE) {
            check(photographed, "client never received a live dining animation");
            return true;
        }
        if (++ticks > 1200) throw new AssertionError("Dining timed out at " + step);
        PaintedPotEntity plate = client.level.getBlockEntity(PLATE) instanceof PaintedPotEntity
                ? (PaintedPotEntity) client.level.getBlockEntity(PLATE) : null;
        if (step == Step.AIM_AT_BREAD) {
            if (plate == null || plate.dining.serving(EDGE).getItem() != Items.BREAD ||
                    client.player.getMainHandItem().getItem() != DiningRegistration.cutlery()) return false;
            client.options.keyUse.setDown(true);
            var hit = new BlockHitResult(Vec3.atLowerCornerOf(PLATE).add(.5, .04, 1./6), Direction.UP, PLATE, false);
            client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, hit);
            step = Step.RELEASE;
            return false;
        }
        if (step == Step.RELEASE) {
            if (plate == null || plate.dining.diner(EDGE) == null) return false;
            Diner bite = plate.dining.diner(EDGE);
            if (client.level.getGameTime() - bite.start < 32) return false;
            DisplayCheck.screenshot(client, "dining-cut.png");
            client.options.keyUse.setDown(false);
            step = Step.CHECK_RELEASE;
            return false;
        }
        if (!photographed && plate != null) {
            Diner eating = plate.dining.diner(EDGE);
            if (eating != null && client.level.getGameTime() - eating.start >= 30) {
                DisplayCheck.screenshot(client, "dining.png");
                photographed = true;
            }
        }
        var server = client.getSingleplayerServer();
        pending = server.submit(() -> {
            if (scenario == null) {
                scenario = new DiningClientCheck(server.overworld(), server.getPlayerList().getPlayers().get(0));
                scenario.start();
            } else scenario.advance();
        });
        return false;
    }

    private void start() {
        player.setGameMode(GameType.SURVIVAL);
        player.getFoodData().setFoodLevel(6);
        for (int x = -1; x <= 2; x++) for (int z = -3; z <= 1; z++)
            level.setBlockAndUpdate(PLATE.offset(x, -1, z), Blocks.STONE.defaultBlockState());
        // Aim the real player at the small plate, so server reach and ray checks run on every bite.
        player.connection.teleport(55.5, 80, 2.5, 0, 43.5F);
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        Pottery small = new Pottery(Pottery.Size.SMALL, Collections.singletonList(new PotteryDisc(2, 8)));
        Pottery platter = new Pottery(Pottery.Size.LARGE, Collections.singletonList(new PotteryDisc(3, 16)));
        place(PLATE, small);
        place(PLATTER, platter);
        PaintedPotEntity tray = pots(PLATTER);
        check(tray.layout().at(0).isPlatter() && pots(PLATE).layout().at(EDGE).isPlate(), "plate placement slots");

        Item[] foods = {Items.APPLE, Items.BREAD, Items.CARROT, Items.POTATO, Items.BOWL, Items.STICK};
        for (int i = 0; i < foods.length; i++) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(foods[i], 2));
            click(PLATTER, TableSetting.servingX(platter, i), .094, TableSetting.servingZ(platter, i));
            check(player.getMainHandItem().getCount() == 1 && tray.dining.serving(i).getItem() == foods[i], "platter sector " + i);
        }
        click(PLATTER, TableSetting.servingX(platter, 0), .094, TableSetting.servingZ(platter, 0));
        check(player.getMainHandItem().getCount() == 1 && tray.dining.serving(0).getItem() == Items.APPLE, "occupied sector");
        DiningTable restored = new DiningTable();
        restored.load(tray.saveWithoutMetadata());
        check(restored.hasVisuals() && restored.drops().size() == 6, "six saved servings");
        DiningTable empty = new DiningTable();
        check(!empty.hasVisuals(), "unused tile scheduled a renderer");
        empty.load(tray.getUpdateTag());
        empty.remove(0, platter);
        check(!empty.hasVisuals(), "empty platter left renderer scheduled");
        for (int i = 0; i < foods.length; i++) check(restored.serving(i).getItem() == foods[i], "saved sector " + i);
        player.setShiftKeyDown(true);
        click(PLATTER, TableSetting.servingX(platter, 3), .094, TableSetting.servingZ(platter, 3));
        player.setShiftKeyDown(false);
        check(tray.dining.serving(3).isEmpty() && tray.dining.drops().size() == 5, "isolated prop removal");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(DiningRegistration.cutlery()));
        click(PLATE, TableSetting.utensilX(EDGE, true), .015, TableSetting.utensilZ(EDGE, true));
        check(player.getMainHandItem().isEmpty() && !pots(PLATE).dining.utensil(EDGE).isEmpty(), "placed cutlery");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.MUSHROOM_STEW));
        click(PLATE, .5, .04, 1./6);
        click(PLATE, .5, .04, 1./6);
        check(pots(PLATE).dining.diner(EDGE).fromTable, "meal did not use table setting");
        // A second player must not be able to take the serving during any of the four bites.
        net.minecraftforge.common.util.FakePlayer other = net.minecraftforge.common.util.FakePlayerFactory.getMinecraft(level);
        other.setShiftKeyDown(true);
        check(Dining.use(pots(PLATE), other, InteractionHand.MAIN_HAND, .5, .04, 1./6), "second player action passed through");
        other.setShiftKeyDown(false);
        check(pots(PLATE).dining.serving(EDGE).getItem() == Items.MUSHROOM_STEW
                && pots(PLATE).dining.diner(EDGE).player == player.getId(), "second player took the diner's serving");
        PlateMeal.release(player);
        check(pots(PLATE).dining.diner(EDGE) == null && pots(PLATE).dining.serving(EDGE).getItem() == Items.MUSHROOM_STEW,
                "canceling ate the meal");
        click(PLATE, .5, .04, 1./6);
        DiningTable spectator = new DiningTable();
        spectator.load(pots(PLATE).getUpdateTag());
        check(spectator.diner(EDGE).player == player.getId(), "late spectator meal sync");
        restored.load(pots(PLATE).saveWithoutMetadata());
        check(restored.diner(EDGE) == null && !restored.utensil(EDGE).isEmpty(), "meal persisted as active after restart");
        started = level.getGameTime();
    }

    private void advance() {
        PaintedPotEntity plate = pots(PLATE);
        if (step == Step.CHECK_RELEASE) {
            if (plate.dining.diner(EDGE) != null) return;
            check(plate.dining.serving(EDGE).getItem() == Items.BREAD, "network release consumed the bread");
            player.setGameMode(previousMode);
            player.getFoodData().setFoodLevel(previousFood);
            step = Step.DONE;
            System.out.println("POTTERY VERIFIED dining: six platter sectors, props, cutlery, spectator sync, four bites, hunger, bowl and network release");
            return;
        }
        if (plate.dining.diner(EDGE) != null) {
            check(level.getGameTime() - started < 150, "meal never finished");
            return;
        }
        check(plate.dining.serving(EDGE).getItem() == Items.BOWL && player.getFoodData().getFoodLevel() >= 12,
                "stew did not nourish the player and leave its bowl");
        check(plate.dining.utensil(EDGE).getItem() == DiningRegistration.cutlery(), "cutlery consumed");
        PlateMeal.release(player);
        click(PLATE, .5, .04, 1./6);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD));
        click(PLATE, .5, .04, 1./6);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(DiningRegistration.cutlery()));
        player.getFoodData().setFoodLevel(6);
        player.inventoryMenu.broadcastChanges();
        step = Step.AIM_AT_BREAD;
    }

    private PaintedPotEntity pots(BlockPos pos) { return (PaintedPotEntity) level.getBlockEntity(pos); }

    private void place(BlockPos pos, Pottery shape) {
        level.removeBlock(pos, false);
        ItemStack stack = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("primalpottery", "pottery")));
        ForgeStackProfiles.INSTANCE.write(stack, shape);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var hit = new BlockHitResult(Vec3.atLowerCornerOf(pos).add(.5, 0, .16), Direction.UP, pos.below(), false);
        stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
    }
    private void click(BlockPos pos, double x, double y, double z) {
        var hit = new BlockHitResult(Vec3.atLowerCornerOf(pos).add(x, y, z), Direction.UP, pos, false);
        check(level.getBlockState(pos).use(level, player, InteractionHand.MAIN_HAND, hit).consumesAction(), "dining use at " + pos);
    }
    private static void check(boolean ok, String detail) { if (!ok) throw new AssertionError(detail); }
}
