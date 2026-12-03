package potterycheck;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.modcrafters.minecraft.primalpottery.legacy.ForgeStackProfiles;
import net.modcrafters.minecraft.primalpottery.legacy.client.ForgeTemplateScreen;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.template.TemplateKind;
import net.modcrafters.minecraft.primalpottery.template.TemplatePanel;

final class ForgeTemplateCheck extends TemplateEditorCheck {
    private Minecraft client() { return Minecraft.getMinecraft(); }
    private ForgeTemplateScreen screen() { return (ForgeTemplateScreen) client().currentScreen; }
    private EnumHand hand(boolean offhand) {
        return offhand ? EnumHand.OFF_HAND : EnumHand.MAIN_HAND;
    }
    private Item item(TemplateKind kind) {
        return Item.getByNameOrId("primalpottery:" + kind.id);
    }
    @Override void give(TemplateKind kind, int count, boolean offhand) {
        net.minecraft.server.MinecraftServer server = client().getIntegratedServer();
        server.addScheduledTask(() -> {
            EntityPlayerMP player = server.getPlayerList().getPlayers().get(0);
            ItemStack clay = kind == TemplateKind.SMALL_RAW ? new ItemStack(Items.CLAY_BALL) : new ItemStack(Blocks.CLAY);
            ItemStack blank = craft(player, clay, new ItemStack(Items.STICK));
            ItemStack reclaimed = craft(player, new ItemStack(item(kind.blueprint())), ItemStack.EMPTY);
            if (blank.getItem() != item(kind) || reclaimed.getItem() != item(kind) || reclaimed.hasTagCompound()) {
                throw new AssertionError("Raw and reclaim recipes for " + kind);
            }
            blank.setCount(count);
            player.setHeldItem(hand(offhand), blank);
            player.inventoryContainer.detectAndSendChanges();
        });
    }
    private ItemStack craft(EntityPlayerMP player, ItemStack first, ItemStack second) {
        InventoryCrafting grid = new InventoryCrafting(player.inventoryContainer, 2, 2);
        grid.setInventorySlotContents(0, first);
        grid.setInventorySlotContents(1, second);
        return CraftingManager.findMatchingResult(grid, player.world);
    }
    @Override int count(TemplateKind kind, boolean offhand) {
        ItemStack held = client().player.getHeldItem(hand(offhand));
        return held.getItem() == item(kind) ? held.getCount() : 0;
    }
    @Override Pottery blueprint(TemplateKind kind, boolean offhand) {
        if (offhand && count(kind, true) == 1) return ForgeStackProfiles.INSTANCE.read(client().player.getHeldItemOffhand());
        if (!offhand) for (ItemStack stack : client().player.inventory.mainInventory) {
            if (stack.getItem() == item(kind)) return ForgeStackProfiles.INSTANCE.read(stack);
        }
        return null;
    }
    @Override void use(boolean offhand) {
        client().playerController.processRightClick(client().player, client().world, hand(offhand));
    }
    @Override boolean editorOpen() { return client().currentScreen instanceof ForgeTemplateScreen; }
    @Override void stroke(int x, int y, int endX, int endY, int button) throws Exception {
        ForgeTemplateScreen screen = screen();
        int left = (screen.width - TemplatePanel.WIDTH) / 2;
        int top = (screen.height - TemplatePanel.HEIGHT) / 2;
        screen.mouseClicked(left + x, top + y, button);
        screen.mouseClickMove(left + endX, top + endY, button, 20L);
        screen.mouseReleased(left + endX, top + endY, button);
    }
    @Override void stamp() throws Exception {
        ForgeTemplateScreen screen = screen();
        screen.mouseClicked((screen.width - TemplatePanel.WIDTH) / 2 + 185, (screen.height - TemplatePanel.HEIGHT) / 2 + 190, 0);
    }
    @Override void screenshot() throws Exception { DisplayCheck.screenshot(client(), "template.png"); }
}
