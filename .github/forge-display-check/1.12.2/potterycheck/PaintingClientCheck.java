package potterycheck;

import java.util.concurrent.Future;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.*;
import net.minecraft.item.crafting.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.WorldServer;
import net.modcrafters.minecraft.primalpottery.legacy.*;
import net.modcrafters.minecraft.primalpottery.legacy.client.PaintingClient;
import net.modcrafters.minecraft.primalpottery.legacy.client.PaintingScreen;
import net.modcrafters.minecraft.primalpottery.painting.*;
import net.modcrafters.minecraft.primalpottery.pottery.*;

/** Uses native crafting, menu synchronization, brush packets and the offhand icon stamp in a real client. */
final class PaintingClientCheck {
    // Keep the table and the player's footing in the already-loaded wheel test chunk.
    private static final BlockPos TABLE = WheelGameplay.BASE.east();
    private static final BlockPos STAND = TABLE.north(2);
    private enum Step { SETUP, OPEN, STROKE, UNDO, REPAINT, SNAPSHOT, FIND_POT, STAMP, VERIFY, DONE }
    private Step step = Step.SETUP;
    private Future<?> task;
    private int ticks, ready;
    private FacePaint stamped;

    public boolean tick(Minecraft client) throws Exception {
        if (task != null && !task.isDone()) return false;
        if (task != null) { task.get(); task = null; }
        if (step == Step.DONE) return true;
        if (++ticks > 1200) throw new AssertionError("Painting timed out at " + step
                + ", screen=" + client.currentScreen + ", player=" + client.player.getPositionVector()
                + ", held=" + client.player.getHeldItemMainhand() + ", menu=" + client.player.openContainer);
        net.minecraft.server.MinecraftServer server = client.getIntegratedServer();
        switch (step) {
            case SETUP:
                task = server.addScheduledTask(() -> prepare(server.getWorld(0),server.getPlayerList().getPlayers().get(0)));
                break;
            case OPEN:
                if (client.player.getDistanceSq(STAND.getX() + .5, STAND.getY(), STAND.getZ() + .5) > .25
                        || !PaintingRegistration.dyed(client.player.getHeldItem(EnumHand.MAIN_HAND))
                        || !(client.world.getTileEntity(TABLE) instanceof PaintingTableEntity)) return false;
                checkModel(client, client.player.getHeldItem(EnumHand.MAIN_HAND), false);
                useTable(client);
                break;
            case STROKE:
                if (!(client.currentScreen instanceof PaintingScreen) || menu(client).profile() == null) return false;
                click(client,13+14*14+3,130);
                click(client,12,28);
                break;
            case UNDO:
                if (menu(client).profile().paint().color(0) != 14 || menu(client).volume(14) != 99 || !menu(client).canUndo()) return false;
                click(client,164,162);
                break;
            case REPAINT:
                if (!(client.currentScreen instanceof PaintingScreen)) throw new AssertionError("Painting window closed while undoing brush");
                if (menu(client).profile().paint().color(0) != FacePaint.ERASE) return false;
                click(client,12,28);
                break;
            case SNAPSHOT:
                if (menu(client).profile().paint().color(0) != 14 || menu(client).volume(14) != 98 || ++ready < 4) return false;
                checkModel(client, menu(client).potStack(), true);
                DisplayCheck.screenshot(client, "painting.png");
                client.player.closeScreen();
                break;
            case FIND_POT:
                boolean returned = false;
                for (int i = 0; i < 36; i++) {
                    ItemStack stack = client.player.inventory.getStackInSlot(i);
                    if (PaintingRegistration.isPot(stack) && PaintingRegistration.dyed(stack)
                            && PaintedPotEntity.fromStack(stack).paint().color(0) == 14) returned = true;
                }
                if (!returned) return false;
                task = server.addScheduledTask(() -> equipStamp(server.getPlayerList().getPlayers().get(0)));
                break;
            case STAMP:
                ItemStack icon = client.player.getHeldItem(EnumHand.OFF_HAND);
                if (icon.getItem() != Items.FEATHER || !PaintingRegistration.isPot(client.player.getHeldItem(EnumHand.MAIN_HAND))) return false;
                stamped = FacePaint.read(PaintingClient.pattern(client.player, icon));
                if (stamped.equals(FacePaint.EMPTY)) throw new AssertionError("Could not read the vanilla feather icon");
                useTable(client);
                break;
            case VERIFY:
                Pottery result = ForgeStackProfiles.INSTANCE.read(client.player.getHeldItem(EnumHand.MAIN_HAND));
                if (result == null || !result.paint().equals(stamped)) return false;
                if (!PaintingRegistration.dyed(client.player.getHeldItem(EnumHand.MAIN_HAND))) throw new AssertionError("Paint lost base dye");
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
        net.minecraft.client.renderer.block.model.IBakedModel model = client.getRenderItem().getItemModelWithOverrides(stack, client.world, client.player);
        for (net.minecraft.client.renderer.block.model.BakedQuad quad : model.getQuads(null, null, 42)) {
            String texture = quad.getSprite().getIconName();
            if (texture.equals("primalpottery:block/dyed_clay") && quad.getVertexData()[3] == expectedColor) dyed = true;
            if (texture.equals("primalpottery:block/paint_sheet") || texture.equals("primalpottery:block/pottery_inks")) ink = true;
        }
        if (!dyed || ink != painted) throw new AssertionError("Dyed vessel mesh has incorrect clay or paint at preview stage " + painted);
    }

    private static PaintingMenu menu(Minecraft client) { return (PaintingMenu) client.player.openContainer; }
    private static void click(Minecraft client,int x,int y) throws Exception {
        PaintingScreen screen = (PaintingScreen) client.currentScreen;
        x += (screen.width - PaintPanel.WIDTH)/2;
        y += (screen.height - PaintPanel.HEIGHT)/2;
        screen.mouseClicked(x,y,0);
        screen.mouseReleased(x,y,0);
    }
    private static void useTable(Minecraft client) {
        client.playerController.processRightClickBlock(client.player,client.world,TABLE,EnumFacing.NORTH,
                new Vec3d(TABLE.getX()+.5,TABLE.getY()+.8,TABLE.getZ()), EnumHand.MAIN_HAND);
    }
    private static void prepare(WorldServer level, EntityPlayerMP player) {
        level.setBlockState(TABLE.down(),Blocks.STONE.getDefaultState());
        level.setBlockState(STAND.down(), Blocks.STONE.getDefaultState());
        level.setBlockToAir(TABLE);
        level.setBlockState(TABLE,PaintingRegistration.TABLE.getDefaultState());
        player.connection.setPlayerLocation(STAND.getX() + .5, STAND.getY(), STAND.getZ() + .5, 0, 10);
        ItemStack raw = new ItemStack(PrimalPotteryForge.RAW);
        ForgeStackProfiles.INSTANCE.write(raw,Pottery.jug());
        InventoryCrafting grid = new InventoryCrafting(player.inventoryContainer,2,2);
        grid.setInventorySlotContents(0,raw);
        grid.setInventorySlotContents(1,new ItemStack(Items.DYE,1,4));
        ItemStack dyed = CraftingManager.findMatchingResult(grid,level);
        ItemStack fired = FurnaceRecipes.instance().getSmeltingResult(dyed).copy();
        if (!PaintingRegistration.isPot(fired) || PaintingRegistration.tint(fired) != Pigments.clayTint("blue"))
            throw new AssertionError("Crafting/firing did not preserve blue glaze");
        player.setHeldItem(EnumHand.MAIN_HAND,fired);
        player.setHeldItem(EnumHand.OFF_HAND,ItemStack.EMPTY);
        for (int i = 0; i < 16; i++) player.inventory.setInventorySlotContents(9+i,
                new ItemStack(Items.DYE,3,15-i));
        player.inventoryContainer.detectAndSendChanges();
    }

    private static void equipStamp(EntityPlayerMP player) {
        for (int i = 0; i < 36; i++) {
            ItemStack stack = player.inventory.getStackInSlot(i);
            if (!PaintingRegistration.isPot(stack) || !PaintingRegistration.dyed(stack)) continue;
            if (PaintedPotEntity.fromStack(stack).paint().color(0) != 14) continue;
            player.inventory.setInventorySlotContents(i,ItemStack.EMPTY);
            player.setHeldItem(EnumHand.MAIN_HAND,stack);
            player.setHeldItem(EnumHand.OFF_HAND,new ItemStack(Items.FEATHER));
            player.inventoryContainer.detectAndSendChanges();
            return;
        }
        throw new AssertionError("Closing the painting menu lost the decorated vessel");
    }
}
