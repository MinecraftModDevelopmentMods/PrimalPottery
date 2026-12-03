package potterycheck;

import java.util.concurrent.Future;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
import net.modcrafters.minecraft.primalpottery.forge.*;
import net.modcrafters.minecraft.primalpottery.forge.client.PaintingClient;
import net.modcrafters.minecraft.primalpottery.forge.client.PaintingScreen;
import net.modcrafters.minecraft.primalpottery.painting.*;
import net.modcrafters.minecraft.primalpottery.pottery.*;

/** Uses native crafting, menu synchronization, brush packets and the offhand icon stamp in a real client. */
final class PaintingClientCheck {
    private static final BlockPos TABLE = new BlockPos(72,80,40);
    private enum Step { SETUP, OPEN, STROKE, UNDO, REPAINT, SNAPSHOT, FIND_POT, STAMP, VERIFY, DONE }
    private Step step = Step.SETUP;
    private Future<?> task;
    private int ticks, ready;
    private FacePaint stamped;

    public boolean tick(Minecraft client) throws Exception {
        if (task != null && !task.isDone()) return false;
        if (task != null) { task.get(); task = null; }
        if (step == Step.DONE) return true;
        if (++ticks > 1200) throw new AssertionError("Painting timed out at " + step);
        net.minecraft.client.server.IntegratedServer server = client.getSingleplayerServer();
        switch (step) {
            case SETUP:
                task = server.submit(() -> prepare(server.overworld(),server.getPlayerList().getPlayers().get(0)));
                break;
            case OPEN:
                if (!PaintingRegistration.dyed(client.player.getItemInHand(InteractionHand.MAIN_HAND))
                        || !(client.level.getBlockEntity(TABLE) instanceof PaintingTableEntity)) return false;
                checkModel(client, client.player.getMainHandItem(), false);
                useTable(client);
                break;
            case STROKE:
                if (!(client.screen instanceof PaintingScreen) || menu(client).profile() == null) return false;
                click(client,13+14*14+3,130);
                click(client,12,28);
                break;
            case UNDO:
                if (menu(client).profile().paint().color(0) != 14 || menu(client).volume(14) != 99 || !menu(client).canUndo()) return false;
                click(client,164,162);
                break;
            case REPAINT:
                if (!(client.screen instanceof PaintingScreen)) throw new AssertionError("Painting window closed while undoing brush");
                if (menu(client).profile().paint().color(0) != FacePaint.ERASE) return false;
                click(client,12,28);
                break;
            case SNAPSHOT:
                if (menu(client).profile().paint().color(0) != 14 || menu(client).volume(14) != 98 || ++ready < 4) return false;
                checkModel(client, menu(client).potStack(), true);
                DisplayCheck.screenshot(client, "painting.png");
                client.player.closeContainer();
                break;
            case FIND_POT:
                boolean returned = false;
                for (int i = 0; i < 36; i++) {
                    ItemStack stack = client.player.getInventory().getItem(i);
                    if (PaintingRegistration.isPot(stack) && PaintingRegistration.dyed(stack)
                            && PaintedPotEntity.fromStack(stack).paint().color(0) == 14) returned = true;
                }
                if (!returned) return false;
                task = server.submit(() -> equipStamp(server.getPlayerList().getPlayers().get(0)));
                break;
            case STAMP:
                ItemStack icon = client.player.getItemInHand(InteractionHand.OFF_HAND);
                if (icon.getItem() != Items.FEATHER || !PaintingRegistration.isPot(client.player.getItemInHand(InteractionHand.MAIN_HAND))) return false;
                stamped = FacePaint.read(PaintingClient.pattern(client.player, icon));
                if (stamped.equals(FacePaint.EMPTY)) throw new AssertionError("Could not read the vanilla feather icon");
                useTable(client);
                break;
            case VERIFY:
                Pottery result = ForgeStackProfiles.INSTANCE.read(client.player.getItemInHand(InteractionHand.MAIN_HAND));
                if (result == null || !result.paint().equals(stamped)) return false;
                if (!PaintingRegistration.dyed(client.player.getItemInHand(InteractionHand.MAIN_HAND))) throw new AssertionError("Paint lost base dye");
                System.out.println("POTTERY VERIFIED painting: raw dye, furnace, screen stroke, undo, costs and feather stamp");
                break;
            default: throw new AssertionError(step);
        }
        System.out.println("POTTERY painting " + step + " complete");
        step = Step.values()[step.ordinal()+1];
        return false;
    }

    private static void checkModel(Minecraft client, ItemStack stack, boolean painted) {
        int rgb = Pigments.clayTint("blue");
        int expectedColor = 0xff000000 | (rgb & 255) << 16 | rgb & 0xff00 | rgb >>> 16;
        boolean dyed = false, ink = false;
        var model = client.getItemRenderer().getModel(stack, client.level, client.player, 42);
        for (var quad : model.getQuads(null, null, net.minecraft.util.RandomSource.create(42))) {
            String texture = quad.getSprite().contents().name().toString();
            if (texture.equals("primalpottery:block/dyed_clay") && quad.getVertices()[3] == expectedColor) dyed = true;
            if (texture.equals("primalpottery:block/paint_sheet") || texture.equals("primalpottery:block/pottery_inks")) ink = true;
        }
        if (!dyed || ink != painted) throw new AssertionError("Dyed vessel mesh has incorrect clay or paint at preview stage " + painted);
    }

    private static PaintingMenu menu(Minecraft client) { return (PaintingMenu) client.player.containerMenu; }
    private static void click(Minecraft client,int x,int y) throws Exception {
        PaintingScreen screen = (PaintingScreen) client.screen;
        x += (screen.width - PaintPanel.WIDTH)/2;
        y += (screen.height - PaintPanel.HEIGHT)/2;
        screen.mouseClicked(x,y,0);
        screen.mouseReleased(x,y,0);
    }
    private static void useTable(Minecraft client) {
        var hit = new BlockHitResult(Vec3.atCenterOf(TABLE),Direction.NORTH,TABLE,false);
        client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, hit);
    }
    private static void prepare(ServerLevel level, ServerPlayer player) {
        level.setBlockAndUpdate(TABLE.below(),Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(TABLE.offset(0,-1,-2),Blocks.STONE.defaultBlockState());
        level.removeBlock(TABLE, false);
        level.setBlockAndUpdate(TABLE,PaintingRegistration.TABLE.get().defaultBlockState());
        player.connection.teleport(72.5,80,38.5,0,10);
        ItemStack raw = new ItemStack(PrimalPotteryForge.RAW.get());
        ForgeStackProfiles.INSTANCE.write(raw,Pottery.jug());
        var grid = new TransientCraftingContainer(player.inventoryMenu,2,2);
        grid.setItem(0,raw);
        grid.setItem(1,new ItemStack(Items.BLUE_DYE));
        ItemStack dyed = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING,grid,level).orElseThrow().assemble(grid,level.registryAccess());
        var oven = new net.minecraft.world.SimpleContainer(dyed);
        ItemStack fired = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING,oven,level).orElseThrow().assemble(oven,level.registryAccess());
        if (!PaintingRegistration.isPot(fired) || PaintingRegistration.tint(fired) != Pigments.clayTint("blue"))
            throw new AssertionError("Crafting/firing did not preserve blue glaze");
        player.setItemInHand(InteractionHand.MAIN_HAND,fired);
        player.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);
        for (int i = 0; i < 16; i++) player.getInventory().setItem(9+i,
                new ItemStack(DyeItem.byColor(DyeColor.byId(i)),3));
        player.inventoryMenu.broadcastChanges();
    }

    private static void equipStamp(ServerPlayer player) {
        for (int i = 0; i < 36; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!PaintingRegistration.isPot(stack) || !PaintingRegistration.dyed(stack)) continue;
            if (PaintedPotEntity.fromStack(stack).paint().color(0) != 14) continue;
            player.getInventory().setItem(i,ItemStack.EMPTY);
            player.setItemInHand(InteractionHand.MAIN_HAND,stack);
            player.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(Items.FEATHER));
            player.inventoryMenu.broadcastChanges();
            return;
        }
        throw new AssertionError("Closing the painting menu lost the decorated vessel");
    }
}
