package net.modcrafters.minecraft.primalpottery.forge;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Inventory;
import net.modcrafters.minecraft.primalpottery.painting.PigmentTanks;

/** Optionally reserve the offhand icon when the player uses a dye itself as a stamp. */
final class PaintSupply implements PigmentTanks.Stock {
    private final Inventory inventory;
    private final ItemStack icon;

    PaintSupply(Inventory inventory, ItemStack icon) {
        this.inventory = inventory;
        this.icon = icon;
    }

    private int available(ItemStack stack, int color) {
        if (PaintingRegistration.color(stack) != color) return 0;
        return stack.getCount() - (stack == icon ? 1 : 0);
    }
    public int count(int color) {
        int n = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) n += available(inventory.getItem(i), color);
        return n;
    }
    public void consume(int color, int count) {
        for (int i = 0; i < inventory.getContainerSize() && count > 0; i++) {
            ItemStack stack = inventory.getItem(i);
            int take = Math.min(count, available(stack, color));
            if (take == 0) continue;
            stack.shrink(take);
            count -= take;
        }
        inventory.setChanged();
    }
}
