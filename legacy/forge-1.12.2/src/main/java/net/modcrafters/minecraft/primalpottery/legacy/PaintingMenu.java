package net.modcrafters.minecraft.primalpottery.legacy;

import net.minecraft.entity.player.*;
import net.minecraft.inventory.*;
import net.minecraft.item.ItemStack;
import net.modcrafters.minecraft.primalpottery.painting.*;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;

public final class PaintingMenu extends Container implements PaintPanel.View {
    private final InventoryBasic work = new InventoryBasic("Pottery", false, 1);
    private final PaintingTableEntity table;
    private final PaintSupply supply;
    private ItemStack cachedStack = ItemStack.EMPTY;
    private Pottery cachedProfile;
    private final PaintBrush brush = new PaintBrush();
    private final int[] levels = new int[33];

    public PaintingMenu(EntityPlayer owner, PaintingTableEntity table) {
        InventoryPlayer inventory = owner.inventory;
        this.table = table;
        this.supply = new PaintSupply(inventory, ItemStack.EMPTY);
        addSlotToContainer(new Slot(work, 0, 9, 6) {
            @Override public boolean isItemValid(ItemStack stack) { return false; }
            @Override public boolean canTakeStack(EntityPlayer player) { return false; }
        });

    }

    private int field(int index) {
        if (index < 16) return table.tanks.get(index);
        if (index < 32) return supply.count(index - 16);
        return brush.undoCost();
    }

    @Override public void addListener(IContainerListener listener) {
        super.addListener(listener);
        if (table != null) for (int i = 0; i < levels.length; i++) listener.sendWindowProperty(this, i, field(i));
    }
    @Override public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (table == null) return;
        for (int i = 0; i < levels.length; i++) {
            int value = field(i);
            if (levels[i] == value) continue;
            levels[i] = value;
            for (IContainerListener listener : listeners) listener.sendWindowProperty(this, i, value);
        }
    }
    @Override public void updateProgressBar(int id, int value) {
        if (id >= 0 && id < levels.length) levels[id] = value;
    }

    public ItemStack potStack() { return work.getStackInSlot(0); }
    public void accept(ItemStack held) {
        if (PaintingRegistration.isPot(held)) work.setInventorySlotContents(0, held.splitStack(1));
    }
    public Pottery profile() {
        ItemStack current = potStack();
        if (cachedStack != current) {
            cachedStack = current;
            cachedProfile = current.isEmpty() ? null : PaintedPotEntity.fromStack(current);
        }
        return cachedProfile;
    }
    public int tint() { return PaintingRegistration.tint(potStack()); }
    public int volume(int i) { return table == null ? levels[i] : field(i); }
    public int count(int i) { return table == null ? levels[16+i] : field(16+i); }
    public boolean canUndo() {
        int cost = table == null ? levels[32] : brush.undoCost();
        return cost == 1 || cost >= 2 && (volume(cost-2) > 0 || count(cost-2) > 0);
    }
    @Override public boolean canInteractWith(EntityPlayer player) {
        return table == null || !table.isInvalid() && table.getWorld() == player.world
                && player.getDistanceSqToCenter(table.getPos()) <= 64;
    }
    void apply(EntityPlayer player, int action) {
        if (table == null || player.isSpectator() || !canInteractWith(player) || potStack().getCount() != 1) return;
        Pottery result = brush.apply(profile(), action, table.tanks, supply);
        if (result == null) return;
        ForgeStackProfiles.INSTANCE.write(potStack(), result);
        cachedProfile = result;
        table.markDirty();
        detectAndSendChanges();
    }
    @Override public ItemStack transferStackInSlot(EntityPlayer player, int index) { return ItemStack.EMPTY; }
    @Override public void onContainerClosed(EntityPlayer player) {
        super.onContainerClosed(player);
        if (!player.world.isRemote) clearContainer(player, player.world, work);
    }
}
