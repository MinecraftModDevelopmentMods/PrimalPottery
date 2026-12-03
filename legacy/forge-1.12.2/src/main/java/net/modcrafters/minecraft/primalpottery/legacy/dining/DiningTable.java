package net.modcrafters.minecraft.primalpottery.legacy.dining;

import java.util.function.IntFunction;
import java.util.function.ObjIntConsumer;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryLayout;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.item.ItemStack;
import net.modcrafters.minecraft.primalpottery.dining.Diner;
import net.modcrafters.minecraft.primalpottery.dining.ServingInventory;

public final class DiningTable extends ServingInventory<ItemStack> {
    public DiningTable() { super(ItemStack.EMPTY); }
    @Override protected boolean empty(ItemStack stack) { return stack.isEmpty(); }

    public void save(NBTTagCompound data) {
        if (!hasVisuals()) {
            data.removeTag("servings");
            data.removeTag("utensils");
            return;
        }
        saveStacks(data, "servings", this::serving);
        saveStacks(data, "utensils", this::utensil);
    }

    private void saveStacks(NBTTagCompound data, String key, IntFunction<ItemStack> stacks) {
        NBTTagList list = new NBTTagList();
        for (int i = 0; i < PotteryLayout.COUNT; i++) {
            ItemStack stack = stacks.apply(i);
            if (stack.isEmpty()) continue;
            NBTTagCompound entry = stack.writeToNBT(new NBTTagCompound());
            entry.setByte("slot", (byte) i);
            list.appendTag(entry);
        }
        if (list.tagCount() > 0) data.setTag(key, list);
        else data.removeTag(key);
    }
    public void load(NBTTagCompound data) {
        clear();
        loadStacks(data, "servings", (stack, slot) -> serve(slot, stack));
        loadStacks(data, "utensils", (stack, slot) -> placeTool(slot, stack));
        NBTTagList list = data.getTagList("diners", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            int slot = entry.getByte("slot");
            if (slot < 0 || slot >= PotteryLayout.COUNT) continue;
            setDiner(slot, new Diner(entry.getInteger("player"), entry.getLong("start"), entry.getInteger("duration"),
                    entry.getBoolean("cutlery"), entry.getBoolean("from_table"), entry.getBoolean("left")));
        }
    }
    private void loadStacks(NBTTagCompound data, String key, ObjIntConsumer<ItemStack> slots) {
        NBTTagList list = data.getTagList(key, 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            int slot = entry.getByte("slot");
            if (slot < 0 || slot >= PotteryLayout.COUNT) continue;
            ItemStack stack = new ItemStack(entry);
            if (!stack.isEmpty()) {
                stack.setCount(1);
                slots.accept(stack, slot);
            }
        }
    }
    /** A player who starts watching the chunk mid-meal sees its current animation. */
    public void writeDiners(NBTTagCompound data) {
        NBTTagList list = new NBTTagList();
        for (int i = 0; i < PotteryLayout.COUNT; i++) {
            Diner diner = diner(i);
            if (diner == null) continue;
            NBTTagCompound entry = new NBTTagCompound();
            entry.setByte("slot", (byte) i);
            entry.setInteger("player", diner.player);
            entry.setLong("start", diner.start);
            entry.setInteger("duration", diner.duration);
            entry.setBoolean("cutlery", diner.cutlery);
            entry.setBoolean("from_table", diner.fromTable);
            entry.setBoolean("left", diner.left);
            list.appendTag(entry);
        }
        if (list.tagCount() > 0) data.setTag("diners", list);
        else data.removeTag("diners");
    }
}
