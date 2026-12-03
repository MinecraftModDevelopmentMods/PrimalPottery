package net.modcrafters.minecraft.primalpottery.legacy;

import net.modcrafters.minecraft.primalpottery.legacy.dining.DiningTable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.modcrafters.minecraft.primalpottery.pottery.PaintedVessel;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryLayout;

/** Each slot keeps the complete native stack so pickup preserves finishes, contents and planter data. */
public final class PaintedPotEntity extends TileEntity {
    public final DiningTable dining = new DiningTable();
    private ItemStack[] snapshot;
    private int emission;
    int emission() { return emission; }
    private final ItemStack[] pots = new ItemStack[PotteryLayout.COUNT];
    private PotteryLayout layout = new PotteryLayout();

    public PaintedPotEntity() {
        Arrays.fill(pots, ItemStack.EMPTY);
        put(PotteryLayout.CENTER, new ItemStack(PrimalPotteryForge.POT));
    }

    public ItemStack[] snapshot() {
        if (snapshot == null) snapshot = Arrays.stream(pots).map(ItemStack::copy).toArray(ItemStack[]::new);
        return snapshot;
    }
    public int hit(double x, double z) { return layout.hit(x, z); }
    public PotteryLayout layout() { return layout; }
    public Pottery profile() { return layout.at(layout.first()); }
    public ItemStack stack(int slot) { return layout.at(slot) == null ? ItemStack.EMPTY : pots[slot]; }
    public static Pottery fromStack(ItemStack stack) {
        Pottery profile = ForgeStackProfiles.INSTANCE.read(stack);
        return profile == null ? PaintedVessel.SAMPLE : profile;
    }

    private void put(int slot, ItemStack stack) {
        snapshot = null;
        pots[slot] = stack;
        layout = layout.with(slot, stack.isEmpty() ? null : fromStack(stack), PaintingRegistration.tint(stack));
    }
    void install(ItemStack stack) { installAt(PotteryLayout.CENTER, stack); }
    void installAt(int slot, ItemStack stack) {
        ItemStack single = stack.copy();
        single.setCount(1);
        ForgeStackProfiles.INSTANCE.write(single, fromStack(stack));
        put(slot, single);
        sync();
    }
    void moveInitial(int slot) {
        if (slot != PotteryLayout.CENTER && layout.count() == 1 && !pots[PotteryLayout.CENTER].isEmpty()) {
            ItemStack first = pots[PotteryLayout.CENTER];
            put(PotteryLayout.CENTER, ItemStack.EMPTY);
            put(slot, first);
            sync();
        }
    }

    public ItemStack take(int slot) {
        ItemStack stack = stack(slot);
        if (!stack.isEmpty()) {
            put(slot, ItemStack.EMPTY);
            sync();
        }
        return stack;
    }
    public void sync() {
        int previous = emission;
        emission = VesselInteractions.light(this);
        snapshot = null;
        markDirty();
        if (world == null) return;
        if (emission != previous) world.checkLight(pos);
        IBlockState state = world.getBlockState(pos);
        world.notifyBlockUpdate(pos, state, state, 3);
    }
    ItemStack pickup() { return stack(layout.first()).copy(); }
    List<ItemStack> drops() {
        List<ItemStack> result = new ArrayList<>();
        for (ItemStack pot : pots) {
            if (pot.isEmpty()) continue;
            ItemStack drop = pot.copy();
            result.addAll(VesselInteractions.dropPlanting(drop));
            result.add(drop);
        }
        result.addAll(dining.drops());
        return result;
    }

    @Override public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        dining.save(tag);
        NBTTagList slots = new NBTTagList();
        for (int i = 0; i < pots.length; i++) {
            if (pots[i].isEmpty()) continue;
            NBTTagCompound entry = pots[i].writeToNBT(new NBTTagCompound());
            entry.setByte("slot", (byte) i);
            slots.appendTag(entry);
        }
        tag.setTag("pots", slots);
        if (profile() != null) tag.setTag("pottery", ForgePotteryTags.save(profile()));
        return tag;
    }
    @Override public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        dining.load(tag);
        snapshot = null;
        Arrays.fill(pots, ItemStack.EMPTY);
        layout = new PotteryLayout();
        if (tag.hasKey("pots", 9)) {
            NBTTagList slots = tag.getTagList("pots", 10);
            for (int i = 0; i < slots.tagCount(); i++) {
                NBTTagCompound entry = slots.getCompoundTagAt(i);
                int slot = entry.getByte("slot");
                ItemStack stack = new ItemStack(entry);
                if (slot >= 0 && slot < pots.length && stack.getItem() == net.minecraft.item.Item.getItemFromBlock(PrimalPotteryForge.POT)) {
                    stack.setCount(1);
                    put(slot, stack);
                }
            }
        } else {
            ItemStack single = new ItemStack(PrimalPotteryForge.POT);
            ForgeStackProfiles.INSTANCE.write(single, ForgePotteryTags.load(tag.getCompoundTag("pottery")));
            put(PotteryLayout.CENTER, single);
        }
        emission = VesselInteractions.light(this);
    }

    @Override public NBTTagCompound getUpdateTag() {
        NBTTagCompound tag = writeToNBT(new NBTTagCompound());
        dining.writeDiners(tag);
        return tag;
    }
    @Override public SPacketUpdateTileEntity getUpdatePacket() {
        return new SPacketUpdateTileEntity(pos, 0, getUpdateTag());
    }
    @Override public void onDataPacket(NetworkManager network, SPacketUpdateTileEntity packet) {
        readFromNBT(packet.getNbtCompound());
        world.markBlockRangeForRenderUpdate(pos, pos);
    }
}
