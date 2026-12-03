package net.modcrafters.minecraft.primalpottery.forge;

import net.modcrafters.minecraft.primalpottery.forge.dining.DiningTable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;
import net.modcrafters.minecraft.primalpottery.pottery.PaintedVessel;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryLayout;

/** Each slot keeps the complete native stack so pickup preserves finishes, contents and planter data. */
public final class PaintedPotEntity extends BlockEntity {
    public static final ModelProperty<Pottery> PROFILE = new ModelProperty<>();
    public static final ModelProperty<ItemStack[]> STACKS = new ModelProperty<>();
    public static final ModelProperty<PotteryLayout> LAYOUT = new ModelProperty<>();
    public final DiningTable dining = new DiningTable();
    private ItemStack[] snapshot;
    private int emission;
    int emission() { return emission; }
    private final ItemStack[] pots = new ItemStack[PotteryLayout.COUNT];
    private PotteryLayout layout = new PotteryLayout();

    public PaintedPotEntity(BlockPos pos, BlockState state) {
        super(PrimalPotteryForge.ENTITY.get(), pos, state);
        Arrays.fill(pots, ItemStack.EMPTY);
        put(PotteryLayout.CENTER, new ItemStack(PrimalPotteryForge.ITEM.get()));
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
        setChanged();
        if (level == null) return;
        if (emission != previous) level.getChunkSource().getLightEngine().checkBlock(worldPosition);
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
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

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        dining.save(tag);
        ListTag slots = new ListTag();
        for (int i = 0; i < pots.length; i++) {
            if (pots[i].isEmpty()) continue;
            CompoundTag entry = pots[i].save(new CompoundTag());
            entry.putByte("slot", (byte) i);
            slots.add(entry);
        }
        tag.put("pots", slots);
        if (profile() != null) tag.put("pottery", ForgePotteryTags.save(profile()));
    }
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        dining.load(tag);
        snapshot = null;
        Arrays.fill(pots, ItemStack.EMPTY);
        layout = new PotteryLayout();
        if (tag.contains("pots", 9)) {
            ListTag slots = tag.getList("pots", 10);
            for (int i = 0; i < slots.size(); i++) {
                CompoundTag entry = slots.getCompound(i);
                int slot = entry.getByte("slot");
                ItemStack stack = ItemStack.of(entry);
                if (slot >= 0 && slot < pots.length && stack.getItem() == PrimalPotteryForge.ITEM.get()) {
                    stack.setCount(1);
                    put(slot, stack);
                }
            }
        } else {
            ItemStack single = new ItemStack(PrimalPotteryForge.ITEM.get());
            ForgeStackProfiles.INSTANCE.write(single, ForgePotteryTags.load(tag.getCompound("pottery")));
            put(PotteryLayout.CENTER, single);
        }
        emission = VesselInteractions.light(this);
        if (level != null && level.isClientSide) {
            requestModelDataUpdate();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 8);
        }
    }

    @Override public ModelData getModelData() {
        return ModelData.builder().with(PROFILE, profile()).with(LAYOUT, layout).with(STACKS, snapshot()).build();
    }
    @Override public CompoundTag getUpdateTag() {
        CompoundTag tag = saveWithoutMetadata();
        dining.writeDiners(tag);
        return tag;
    }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
