package potterycheck;

import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import net.modcrafters.minecraft.primalpottery.forge.ForgeStackProfiles;
import net.modcrafters.minecraft.primalpottery.forge.client.ForgeTemplateScreen;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.template.TemplateKind;
import net.modcrafters.minecraft.primalpottery.template.TemplatePanel;

final class ForgeTemplateCheck extends TemplateEditorCheck {
    private Minecraft client() { return Minecraft.getInstance(); }
    private ForgeTemplateScreen screen() { return (ForgeTemplateScreen) client().screen; }
    private InteractionHand hand(boolean offhand) {
        return offhand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
    }
    private Item item(TemplateKind kind) {
        return ForgeRegistries.ITEMS.getValue(new ResourceLocation("primalpottery", kind.id));
    }
    @Override void give(TemplateKind kind, int count, boolean offhand) {
        var server = client().getSingleplayerServer();
        server.execute(() -> {
            var player = server.getPlayerList().getPlayers().get(0);
            ItemStack clay = kind == TemplateKind.SMALL_RAW ? new ItemStack(Items.CLAY_BALL) : new ItemStack(Items.CLAY);
            ItemStack blank = craft(player, clay, new ItemStack(Items.STICK));
            ItemStack reclaimed = craft(player, new ItemStack(item(kind.blueprint())), ItemStack.EMPTY);
            if (blank.getItem() != item(kind) || reclaimed.getItem() != item(kind) || reclaimed.hasTag()) {
                throw new AssertionError("Raw and reclaim recipes for " + kind);
            }
            blank.setCount(count);
            player.setItemInHand(hand(offhand), blank);
            player.inventoryMenu.broadcastChanges();
        });
    }
    private ItemStack craft(ServerPlayer player, ItemStack first, ItemStack second) {
        var grid = new TransientCraftingContainer(player.inventoryMenu, 2, 2);
        grid.setItem(0, first);
        grid.setItem(1, second);
        var level = player.serverLevel();
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level)
                .orElseThrow().assemble(grid, level.registryAccess());
    }
    @Override int count(TemplateKind kind, boolean offhand) {
        ItemStack held = client().player.getItemInHand(hand(offhand));
        return held.getItem() == item(kind) ? held.getCount() : 0;
    }
    @Override Pottery blueprint(TemplateKind kind, boolean offhand) {
        if (offhand && count(kind, true) == 1) return ForgeStackProfiles.INSTANCE.read(client().player.getOffhandItem());
        if (!offhand) for (ItemStack stack : client().player.getInventory().items) {
            if (stack.getItem() == item(kind)) return ForgeStackProfiles.INSTANCE.read(stack);
        }
        return null;
    }
    @Override void use(boolean offhand) {
        client().gameMode.useItem(client().player, hand(offhand));
    }
    @Override boolean editorOpen() { return client().screen instanceof ForgeTemplateScreen; }
    @Override void stroke(int x, int y, int endX, int endY, int button) throws Exception {
        ForgeTemplateScreen screen = screen();
        int left = (screen.width - TemplatePanel.WIDTH) / 2;
        int top = (screen.height - TemplatePanel.HEIGHT) / 2;
        screen.mouseClicked(left + x, top + y, button);
        screen.mouseDragged(left + endX, top + endY, button, endX - x, endY - y);
        screen.mouseReleased(left + endX, top + endY, button);
    }
    @Override void stamp() throws Exception {
        ForgeTemplateScreen screen = screen();
        screen.mouseClicked((screen.width - TemplatePanel.WIDTH) / 2 + 185, (screen.height - TemplatePanel.HEIGHT) / 2 + 190, 0);
    }
    @Override void screenshot() throws Exception { DisplayCheck.screenshot(client(), "template.png"); }
}
