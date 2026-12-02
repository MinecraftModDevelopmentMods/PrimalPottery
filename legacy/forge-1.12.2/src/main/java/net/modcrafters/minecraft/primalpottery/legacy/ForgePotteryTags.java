package net.modcrafters.minecraft.primalpottery.legacy;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryCodec;
import net.modcrafters.minecraft.primalpottery.pottery.PaintedVessel;

public final class ForgePotteryTags extends PotteryCodec<NBTTagCompound, NBTTagList> {
    private static final ForgePotteryTags CODEC = new ForgePotteryTags();

    public static NBTTagCompound save(Pottery pot) { return CODEC.encode(pot); }
    public static Pottery readProfile(NBTTagCompound tag) { return CODEC.decode(tag); }

    public static Pottery load(NBTTagCompound tag) {
        Pottery profile = readProfile(tag);
        return profile == null ? PaintedVessel.SAMPLE : profile;
    }

    protected NBTTagCompound compound() { return new NBTTagCompound(); }
    protected NBTTagList list() { return new NBTTagList(); }
    protected NBTTagList discs(NBTTagCompound tag) { return tag.getTagList("discs", 10); }
    protected int size(NBTTagList list) { return list.tagCount(); }
    protected NBTTagCompound at(NBTTagList list, int i) { return list.getCompoundTagAt(i); }
    protected void append(NBTTagList list, NBTTagCompound disc) { list.appendTag(disc); }
    protected void writeDiscs(NBTTagCompound tag, NBTTagList discs) { tag.setTag("discs", discs); }
    protected void number(NBTTagCompound tag, String key, double value) { tag.setDouble(key, value); }
    protected double number(NBTTagCompound tag, String key) { return tag.getDouble(key); }
    protected void flag(NBTTagCompound tag, String key) { tag.setBoolean(key, true); }
    protected boolean flagged(NBTTagCompound tag, String key) { return tag.getBoolean(key); }
    protected void text(NBTTagCompound tag, String key, String value) { tag.setString(key, value); }
    protected String text(NBTTagCompound tag, String key) { return tag.getString(key); }
}
