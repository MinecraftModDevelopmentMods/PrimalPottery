package net.modcrafters.minecraft.primalpottery.forge.dining;

import java.util.function.IntFunction;
import java.util.function.ObjIntConsumer;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryLayout;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;
import net.modcrafters.minecraft.primalpottery.dining.Diner;
import net.modcrafters.minecraft.primalpottery.dining.ServingInventory;

public final class DiningTable extends ServingInventory<ItemStack> {
    public DiningTable() { super(ItemStack.EMPTY); }
    @Override protected boolean empty(ItemStack stack) { return stack.isEmpty(); }

    public void save(CompoundTag data) {
        if (!hasVisuals()) {
            data.remove("servings");
            data.remove("utensils");
            return;
        }
        saveStacks(data, "servings", this::serving);
        saveStacks(data, "utensils", this::utensil);
    }

    private void saveStacks(CompoundTag data, String key, IntFunction<ItemStack> stacks) {
        ListTag list = new ListTag();
        for (int i = 0; i < PotteryLayout.COUNT; i++) {
            ItemStack stack = stacks.apply(i);
            if (stack.isEmpty()) continue;
            CompoundTag entry = stack.save(new CompoundTag());
            entry.putByte("slot", (byte) i);
            list.add(entry);
        }
        if (list.size() > 0) data.put(key, list);
        else data.remove(key);
    }
    public void load(CompoundTag data) {
        clear();
        loadStacks(data, "servings", (stack, slot) -> serve(slot, stack));
        loadStacks(data, "utensils", (stack, slot) -> placeTool(slot, stack));
        ListTag list = data.getList("diners", 10);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            int slot = entry.getByte("slot");
            if (slot < 0 || slot >= PotteryLayout.COUNT) continue;
            setDiner(slot, new Diner(entry.getInt("player"), entry.getLong("start"), entry.getInt("duration"),
                    entry.getBoolean("cutlery"), entry.getBoolean("from_table"), entry.getBoolean("left")));
        }
    }
    private void loadStacks(CompoundTag data, String key, ObjIntConsumer<ItemStack> slots) {
        ListTag list = data.getList(key, 10);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            int slot = entry.getByte("slot");
            if (slot < 0 || slot >= PotteryLayout.COUNT) continue;
            ItemStack stack = ItemStack.of(entry);
            if (!stack.isEmpty()) {
                stack.setCount(1);
                slots.accept(stack, slot);
            }
        }
    }
    /** A player who starts watching the chunk mid-meal sees its current animation. */
    public void writeDiners(CompoundTag data) {
        ListTag list = new ListTag();
        for (int i = 0; i < PotteryLayout.COUNT; i++) {
            Diner diner = diner(i);
            if (diner == null) continue;
            CompoundTag entry = new CompoundTag();
            entry.putByte("slot", (byte) i);
            entry.putInt("player", diner.player);
            entry.putLong("start", diner.start);
            entry.putInt("duration", diner.duration);
            entry.putBoolean("cutlery", diner.cutlery);
            entry.putBoolean("from_table", diner.fromTable);
            entry.putBoolean("left", diner.left);
            list.add(entry);
        }
        if (list.size() > 0) data.put("diners", list);
        else data.remove("diners");
    }
}
