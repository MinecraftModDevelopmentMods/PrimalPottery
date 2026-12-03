package net.modcrafters.minecraft.primalpottery.menu;

import net.modcrafters.minecraft.primalpottery.pottery.PotteryTags;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.modcrafters.minecraft.primalpottery.block.PaintingTableEntity;
import net.modcrafters.minecraft.primalpottery.item.ModItems;
import net.modcrafters.minecraft.primalpottery.item.PotteryItem;
import net.modcrafters.minecraft.primalpottery.pottery.FacePaint;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import org.jspecify.annotations.Nullable;

public final class PaintingMenu extends AbstractContainerMenu {
    public static MenuType<PaintingMenu> TYPE;
    public static final int UNDO = (FacePaint.COLORS + 1) * FacePaint.CELLS;
    private record Edit(int cell, int previous) {}
    private final java.util.ArrayDeque<Edit> history = new java.util.ArrayDeque<>();
    private final DataSlot undoInk = DataSlot.standalone(); // 0 = no edit, 1 = erase, 2+ = dye ID + 2.
    private ItemStack edited = ItemStack.EMPTY;
    private final SimpleContainer work = new SimpleContainer(1);
    private final ContainerData tanks;
    private final ContainerData reserves = new SimpleContainerData(FacePaint.COLORS);
    private final @Nullable PaintingTableEntity table;
    private final Inventory inventory;

    public PaintingMenu(int id, Inventory inventory) {
        this(id, inventory, null);
    }

    public PaintingMenu(int id, Inventory inventory, @Nullable PaintingTableEntity table) {
        super(TYPE, id);
        this.table = table;
        this.inventory = inventory;
        this.tanks = table == null ? new SimpleContainerData(FacePaint.COLORS) : table;
        addDataSlots(tanks);
        addDataSlots(reserves);
        addDataSlot(undoInk);
        addSlot(new Slot(work, 0, 9, 6) {
            @Override
            public int getMaxStackSize() { return 1; }

            @Override
            public boolean mayPlace(ItemStack stack) { return stack.is(ModItems.POTTERY); }
            @Override
            public boolean mayPickup(Player player) { return false; }
        });
        updateReserves();
    }

    public int dyeCount(int color) {
        return reserves.get(color);
    }

    private void updateReserves() {
        if (table != null) {
            for (int color = 0; color < FacePaint.COLORS; color++) {
                reserves.set(color, inventory.countItem(dye(color)));
            }
        }
    }

    public boolean canUndo() {
        int next = undoInk.get();
        return next == 1 || next >= 2 && available(next - 2);
    }

    @Override
    public void broadcastChanges() {
        updateReserves();
        if (table != null && edited != work.getItem(0)) {
            history.clear();
            undoInk.set(0);
            edited = work.getItem(0);
        }
        super.broadcastChanges();
    }

    @Override
    public boolean stillValid(Player player) {
        return table == null || !table.isRemoved() && table.getLevel() == player.level()
                && player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(table.getBlockPos())) <= 64;
    }

    public int volume(int color) {
        return tanks.get(color);
    }

    public static Item dye(int color) {
        //? if >=26.1 {
        return net.minecraft.world.item.Items.DYE.pick(DyeColor.byId(color));
        //?} else
        //return net.minecraft.world.item.DyeItem.byColor(DyeColor.byId(color));
    }

    private ItemStack refillDye(int color) {
        Item dye = dye(color);
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.is(dye)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    public boolean available(int color) {
        return volume(color) > 0 || dyeCount(color) > 0;
    }

    public static int stroke(int cell, int color) {
        return (color + 1) * FacePaint.CELLS + cell;
    }

    @Override
    public boolean clickMenuButton(Player player, int action) {
        if (table == null || player.isSpectator() || !stillValid(player) || action < 0 || action > UNDO) {
            return false;
        }
        ItemStack stack = work.getItem(0);
        if (!stack.is(ModItems.POTTERY) || stack.getCount() != 1) {
            return false;
        }
        Pottery before = PotteryItem.read(stack);
        if (edited != stack) {
            history.clear();
            edited = stack;
        }
        if (action == UNDO) {
            Edit last = history.peekLast();
            if (last == null || !spend(inkFor(last.previous()))) {
                return false;
            }
            history.removeLast();
            writeCell(stack, before, last.cell(), last.previous());
            return true;
        }
        int cell = action % FacePaint.CELLS;
        if (cell >= before.paintColumns() * FacePaint.SIDE) return false;
        int color = action / FacePaint.CELLS - 1;
        int previous = before.paint().color(cell);
        if (previous == color || !spend(color)) {
            return false;
        }
        if (history.size() == FacePaint.CELLS) {
            history.removeFirst();
        }
        history.addLast(new Edit(cell, previous));
        writeCell(stack, before, cell, color);
        return true;
    }

    private boolean spend(int color) {
        if (color == FacePaint.ERASE) return true;
        int amount = volume(color);
        if (amount == 0) {
            ItemStack dye = refillDye(color);
            if (dye.isEmpty()) return false;
            dye.shrink(1);
            inventory.setChanged();
            amount = PaintingTableEntity.DYE_VOLUME;
        }
        tanks.set(color, amount - 1);
        return true;
    }

    // The original flower sprite has several shades of each pigment.
    private static int inkFor(int color) {
        return switch (color) {
            case 16, 17 -> DyeColor.WHITE.getId();
            case 18, 19 -> DyeColor.YELLOW.getId();
            case 20, 21, 22 -> DyeColor.GREEN.getId();
            default -> color;
        };
    }

    private void writeCell(ItemStack stack, Pottery before, int cell, int color) {
        Pottery painted = before.withPaint(before.paint().with(cell, color));
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.put("pottery", PotteryTags.save(painted)));
        work.setChanged();
        undoInk.set(history.isEmpty() ? 0 : inkFor(history.getLast().previous()) + 2);
        broadcastChanges();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (!player.level().isClientSide()) {
            clearContainer(player, work);
        }
    }
}
