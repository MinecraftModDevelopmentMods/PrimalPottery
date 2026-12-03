package net.modcrafters.minecraft.primalpottery.pottery;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

public final class PotteryTags extends PotteryCodec<CompoundTag, ListTag> {
    private static final PotteryTags CODEC = new PotteryTags();

    public static CompoundTag save(Pottery pot) { return CODEC.encode(pot); }
    public static Pottery readProfile(CompoundTag tag) { return CODEC.decode(tag); }

    public static Pottery load(CompoundTag tag) {
        Pottery profile = readProfile(tag);
        return profile == null ? Pottery.display() : profile;
    }

    protected CompoundTag compound() { return new CompoundTag(); }
    protected ListTag list() { return new ListTag(); }
    protected ListTag discs(CompoundTag tag) { return Nbt.list(tag, "discs"); }
    protected int size(ListTag list) { return list.size(); }
    protected CompoundTag at(ListTag list, int i) { return Nbt.compoundAt(list, i); }
    protected void append(ListTag list, CompoundTag disc) { list.add(disc); }
    protected void writeDiscs(CompoundTag tag, ListTag discs) { tag.put("discs", discs); }
    protected void number(CompoundTag tag, String key, double value) { tag.putDouble(key, value); }
    protected double number(CompoundTag tag, String key) { return Nbt.getDouble(tag, key); }
    protected void flag(CompoundTag tag, String key) { tag.putBoolean(key, true); }
    protected boolean flagged(CompoundTag tag, String key) { return Nbt.getBoolean(tag, key); }
    protected void text(CompoundTag tag, String key, String value) { tag.putString(key, value); }
    protected String text(CompoundTag tag, String key) { return Nbt.getString(tag, key); }
}
