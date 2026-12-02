package net.modcrafters.minecraft.primalpottery.forge;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryCodec;
import net.modcrafters.minecraft.primalpottery.pottery.PaintedVessel;

public final class ForgePotteryTags extends PotteryCodec<CompoundTag, ListTag> {
    private static final ForgePotteryTags CODEC = new ForgePotteryTags();

    public static CompoundTag save(Pottery pot) { return CODEC.encode(pot); }
    public static Pottery readProfile(CompoundTag tag) { return CODEC.decode(tag); }

    public static Pottery load(CompoundTag tag) {
        Pottery profile = readProfile(tag);
        return profile == null ? PaintedVessel.SAMPLE : profile;
    }

    protected CompoundTag compound() { return new CompoundTag(); }
    protected ListTag list() { return new ListTag(); }
    protected ListTag discs(CompoundTag tag) { return tag.getList("discs", 10); }
    protected int size(ListTag list) { return list.size(); }
    protected CompoundTag at(ListTag list, int i) { return list.getCompound(i); }
    protected void append(ListTag list, CompoundTag disc) { list.add(disc); }
    protected void writeDiscs(CompoundTag tag, ListTag discs) { tag.put("discs", discs); }
    protected void number(CompoundTag tag, String key, double value) { tag.putDouble(key, value); }
    protected double number(CompoundTag tag, String key) { return tag.getDouble(key); }
    protected void flag(CompoundTag tag, String key) { tag.putBoolean(key, true); }
    protected boolean flagged(CompoundTag tag, String key) { return tag.getBoolean(key); }
    protected void text(CompoundTag tag, String key, String value) { tag.putString(key, value); }
    protected String text(CompoundTag tag, String key) { return tag.getString(key); }
}
