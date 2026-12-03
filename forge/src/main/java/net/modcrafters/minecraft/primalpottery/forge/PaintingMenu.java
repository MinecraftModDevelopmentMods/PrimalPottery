package net.modcrafters.minecraft.primalpottery.forge;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.modcrafters.minecraft.primalpottery.painting.*;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;

public final class PaintingMenu extends AbstractContainerMenu implements PaintPanel.View {
    private final SimpleContainer work = new SimpleContainer(1);
    private final PaintingTableEntity table;
    private final PaintSupply supply;
    private ItemStack cachedStack = ItemStack.EMPTY;
    private Pottery cachedProfile;
    private final PaintBrush brush = new PaintBrush();
    private final int[] levels = new int[33];

    public PaintingMenu(int id, Inventory inventory, PaintingTableEntity table) {
        super(PaintingRegistration.MENU.get(), id);
        this.table = table;
        this.supply = new PaintSupply(inventory, ItemStack.EMPTY);
        addSlot(new Slot(work, 0, 9, 6) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
            @Override public boolean mayPickup(Player player) { return false; }
        });
        addDataSlots(new ContainerData() {
            public int getCount() { return levels.length; }
            public int get(int i) { return table == null ? levels[i] : field(i); }
            public void set(int i, int value) { levels[i] = value; }
        });
    }

    private int field(int index) {
        if (index < 16) return table.tanks.get(index);
        if (index < 32) return supply.count(index - 16);
        return brush.undoCost();
    }

    public ItemStack potStack() { return work.getItem(0); }
    public void accept(ItemStack held) {
        if (PaintingRegistration.isPot(held)) work.setItem(0, held.split(1));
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
    @Override public boolean stillValid(Player player) {
        return table == null || !table.isRemoved() && table.getLevel() == player.level()
                && player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(table.getBlockPos())) <= 64;
    }
    void apply(Player player, int action) {
        if (table == null || player.isSpectator() || !stillValid(player) || potStack().getCount() != 1) return;
        Pottery result = brush.apply(profile(), action, table.tanks, supply);
        if (result == null) return;
        ForgeStackProfiles.INSTANCE.write(potStack(), result);
        cachedProfile = result;
        table.setChanged();
        broadcastChanges();
    }
    @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
    @Override public void removed(Player player) {
        super.removed(player);
        if (!player.level().isClientSide) clearContainer(player, work);
    }
}
