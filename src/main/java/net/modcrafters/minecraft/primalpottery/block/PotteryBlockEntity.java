package net.modcrafters.minecraft.primalpottery.block;

import net.modcrafters.minecraft.primalpottery.pottery.PotteryTags;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.modcrafters.minecraft.primalpottery.pottery.Planter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.modcrafters.minecraft.primalpottery.pottery.PartHits;
import net.modcrafters.minecraft.primalpottery.pottery.PlatterSegments;
import net.modcrafters.minecraft.primalpottery.item.PotteryItem;
import net.modcrafters.minecraft.primalpottery.pottery.Nbt;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.VesselContents;
import org.jspecify.annotations.Nullable;

public class PotteryBlockEntity extends BlockEntity {
    public static final int CORNERS = 4;
    public static final int SLOTS = 8;
    public static final double PLATE_SCALE = 2.0 / 3;
    public static final AABB FULL_BLOCK = new AABB(0, 0, 0, 1, 1, 1);
    public static final List<AABB> BOXES = List.of(box(0), box(1), box(2), box(3));

    private final Pottery[] slots = new Pottery[SLOTS];
    private final VesselContents[] contents = blank();
    private final Planter[] planters = new Planter[SLOTS];
    private final boolean[] lids = new boolean[SLOTS];
    private final net.minecraft.core.NonNullList<ItemStack> displayed =
            net.minecraft.core.NonNullList.withSize(SLOTS * 2, ItemStack.EMPTY);
    // The first eight inventory indices are the historic serving slots. Their partners hold utensils.
    private final Diner[] diners = new Diner[SLOTS];

    public record Diner(int playerId, int startTick, int duration, boolean fromTable, boolean left) {
        public static final int BITES = 4;
        public static final double SWALLOW_PHASE = 0.79;
        private static final int TICKS_PER_BITE = 24;

        public static int mealDuration(int foodTicks) {
            return Math.max(foodTicks, BITES * TICKS_PER_BITE);
        }

        public double cycle(double elapsed) {
            return Math.clamp(elapsed / Math.max(1, duration), 0, Math.nextDown(1.0)) * BITES;
        }

        public double cycleAt(long gameTime, float partialTick) {
            return cycle((int) gameTime - startTick + partialTick);
        }

        boolean atBeat(int remaining, double fraction) {
            int elapsed = duration - remaining;
            int bite = (int) cycle(elapsed);
            return elapsed == beatTick(bite, fraction);
        }

        boolean reachedFinalSwallow(int remaining) {
            return duration - remaining >= beatTick(BITES - 1, SWALLOW_PHASE);
        }

        private int beatTick(int bite, double fraction) {
            return (int) Math.ceil((bite + fraction) * duration / BITES);
        }
    }

    public @Nullable Diner diner(int slot) {
        Diner diner = diners[slot];
        if (diner == null || level == null) return null;
        return (int) level.getGameTime() - diner.startTick() <= diner.duration() + 2 ? diner : null;
    }

    void setDiner(int slot, @Nullable Diner diner) {
        diners[slot] = diner;
        sync();
    }

    public ItemStack cutlery(int slot) {
        return displayed.get(SLOTS + slot);
    }

    void setCutlery(int slot, ItemStack stack) {
        displayed.set(SLOTS + slot, stack);
        sync();
    }

    public record PlaceSetting(Vec3 outward, AABB fork, AABB knifeAndSpoon) {
        private static PlaceSetting atEdge(int dx, int dz) {
            Vec3 outward = new Vec3(dx, 0, dz);
            Vec3 right = new Vec3(dz, 0, -dx);
            // Leave room at the corners for both settings when adjacent edges have plates.
            Vec3 center = new Vec3(0.5, 0.02, 0.5).add(outward.scale(0.3825));
            return new PlaceSetting(outward,
                    strip(center.add(right.scale(-0.205)), outward, 0.028),
                    strip(center.add(right.scale(0.217)), outward, 0.047));
        }

        private static AABB strip(Vec3 center, Vec3 outward, double halfWidth) {
            double x = outward.x == 0 ? halfWidth : 0.1125;
            double z = outward.z == 0 ? halfWidth : 0.1125;
            return new AABB(center.x - x, 0, center.z - z, center.x + x, 0.04, center.z + z);
        }
    }

    private static final List<PlaceSetting> SETTINGS = List.of(PlaceSetting.atEdge(0, -1), PlaceSetting.atEdge(1, 0),
            PlaceSetting.atEdge(0, 1), PlaceSetting.atEdge(-1, 0));

    public static PlaceSetting setting(int slot) {
        return SETTINGS.get(slot - CORNERS);
    }

    public int hitSetting(BlockHitResult hit) {
        Vec3 local = hit.getLocation().subtract(Vec3.atLowerCornerOf(worldPosition));
        for (int i = CORNERS; i < SLOTS; i++) {
            if (slots[i] == null) continue;
            PlaceSetting setting = setting(i);
            if (setting.fork().inflate(1.0e-6).contains(local) || setting.knifeAndSpoon().inflate(1.0e-6).contains(local)) return i;
        }
        return -1;
    }
    private final String[] dyes = new String[SLOTS];

    public PotteryBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.POTTERY, pos, state);
    }

    public static AABB box(int index) {
        if (index >= CORNERS) {
            double x = index == 5 ? 2.0/3 : index == 7 ? 0 : 1.0/3;
            double z = index == 6 ? 2.0/3 : index == 4 ? 0 : 1.0/3;
            return new AABB(x, 0, z, x+1.0/3, 3.0/32, z+1.0/3);
        }
        boolean positiveX = index == 1 || index == 2;
        boolean positiveZ = index == 2 || index == 3;
        double x = positiveX ? 0.5 : 0;
        double z = positiveZ ? 0.5 : 0;
        return new AABB(x, 0, z, x + 0.5, 0.5, z + 0.5);
    }

    public static AABB box(int index, Pottery.Size size) {
        return size == Pottery.Size.LARGE ? FULL_BLOCK : box(index);
    }

    public static AABB footprint(int slot, Pottery pot) {
        if (!pot.isPlatter()) return box(slot, pot.size());
        double radius = pot.widestRadius() / 32;
        return new AABB(0.5 - radius, 0, 0.5 - radius, 0.5 + radius, pot.height() / 32, 0.5 + radius);
    }

    public boolean hasLargePot() {
        return this.slots[0] != null && this.slots[0].size() == Pottery.Size.LARGE;
    }

    public boolean canPlace(int index, Pottery profile) {
        if (index < 0 || index >= SLOTS || slots[index] != null || hasLargePot()) return false;
        if (profile.size() == Pottery.Size.LARGE) return index == 0 && isEmpty();
        if (profile.isPlate() != (index >= CORNERS)) return false;
        for (int i = 0; i < SLOTS; i++) {
            if (slots[i] == null) continue;
            if ((index < CORNERS) != (i < CORNERS) && box(index).intersects(box(i))) return false;
        }
        return true;
    }

    public int hitSlot(net.minecraft.world.phys.BlockHitResult hit) {
        if (hasLargePot()) return 0;
        var point = hit.getLocation().subtract(net.minecraft.world.phys.Vec3.atLowerCornerOf(worldPosition));
        for (int i = CORNERS; i < SLOTS; i++) {
            if (slots[i] != null && box(i).inflate(1.0e-6).contains(point)) return i;
        }
        return PartHits.quadrant(worldPosition, hit.getLocation(), hit.getDirection());
    }

    // A platter occupies the block alone and uses displayed slots 0 through 5.
    public int hitServing(BlockHitResult hit) {
        if (slots[0] == null || !slots[0].isPlatter()) return hitSlot(hit);
        Vec3 point = hit.getLocation();
        return PlatterSegments.at(point.x - worldPosition.getX() - 0.5, point.z - worldPosition.getZ() - 0.5);
    }

    public static @Nullable Pottery servingDish(Pottery[] pots, int serving) {
        return serving < PlatterSegments.COUNT && pots[0] != null && pots[0].isPlatter() ? pots[0] : pots[serving];
    }

    public static Vec3 servingPosition(Pottery dish, int serving) {
        double y = dish.height() / 32;
        if (!dish.isPlatter()) {
            Vec3 center = box(serving).getCenter();
            return new Vec3(center.x, y, center.z);
        }
        double angle = PlatterSegments.centerAngle(serving);
        double distance = dish.widestRadius() * 0.60 / 32;
        return new Vec3(0.5 + Math.cos(angle) * distance, y, 0.5 + Math.sin(angle) * distance);
    }

    public Vec3 servingPosition(int serving) {
        return servingPosition(servingDish(slots, serving), serving).add(Vec3.atLowerCornerOf(worldPosition));
    }

    public boolean hasServings(int dish) {
        if (!slots[dish].isPlatter()) return !displayed(dish).isEmpty();
        for (int i = 0; i < PlatterSegments.COUNT; i++) {
            if (!displayed(i).isEmpty()) return true;
        }
        return false;
    }

    public ItemStack displayed(int index) {
        return displayed.get(index);
    }

    public void setDisplayed(int index, ItemStack stack) {
        displayed.set(index, stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1));
        sync();
    }

    public boolean isEmpty() {
        for (Pottery slot : this.slots) {
            if (slot != null) {
                return false;
            }
        }
        return true;
    }

    public @Nullable Pottery get(int index) {
        return this.slots[index];
    }

    public Pottery[] slots() {
        return Arrays.copyOf(this.slots, this.slots.length);
    }

    public VesselContents contents(int index) {
        return this.contents[index];
    }

    public VesselContents[] contents() {
        return Arrays.copyOf(this.contents, this.contents.length);
    }

    public @Nullable Planter planter(int index) {
        return this.planters[index];
    }

    public Planter[] planters() {
        return this.planters.clone();
    }

    public void setPlanter(int index, @Nullable Planter planter) {
        this.planters[index] = planter;
        this.sync();
    }

    public void dropPlanting(int index) {
        Planter planter = this.planters[index];
        if (this.level != null && !this.level.isClientSide() && planter != null) {
            Block.popResource(this.level, this.worldPosition, new ItemStack(planter.soil()));
            if (planter.plant() != null) {
                Block.popResource(this.level, this.worldPosition, new ItemStack(planter.plant()));
            }
        }
    }

    public boolean lid(int index) {
        return this.lids[index];
    }

    public boolean[] lids() {
        return Arrays.copyOf(this.lids, this.lids.length);
    }

    public @Nullable String dye(int index) {
        return this.dyes[index];
    }

    public String[] dyes() {
        return Arrays.copyOf(this.dyes, this.dyes.length);
    }

    /** Brightest open fluid. A lid, an empty slot, and a dark fluid contribute nothing. */
    public int light() {
        int light = 0;
        for (int index = 0; index < SLOTS; index++) {
            if (this.slots[index] == null || this.lids[index]) {
                continue;
            }
            light = Math.max(light, this.contents[index].emission());
        }
        return light;
    }

    public void setContents(int index, VesselContents contents) {
        if (index < 0 || index >= SLOTS || this.slots[index] == null) {
            return;
        }
        if (this.planters[index] != null) {
            return;
        }
        this.contents[index] = contents == null || contents.isEmpty() ? VesselContents.EMPTY : contents.limitedTo(this.slots[index]);
        this.sync();
    }

    public void setLid(int index, boolean lid) {
        if (index < 0 || index >= SLOTS || this.slots[index] == null) {
            return;
        }
        if (lid && (this.slots[index].isPlate() || this.planters[index] != null || !displayed(index).isEmpty())) {
            return;
        }
        this.lids[index] = lid;
        this.sync();
    }

    public boolean put(int index, Pottery pottery, VesselContents contents, boolean lid) {
        return this.put(index, pottery, contents, lid, null);
    }

    public boolean put(int index, Pottery pottery, VesselContents contents, boolean lid, @Nullable String dye) {
        return this.put(index, pottery, contents, lid, dye, null);
    }

    public boolean put(int index, Pottery pottery, VesselContents contents, boolean lid, @Nullable String dye, @Nullable Planter planter) {
        if (pottery.size() == Pottery.Size.LARGE) {
            if (!this.isEmpty()) {
                return false;
            }
            index = 0;
        }
        if (!canPlace(index, pottery)) {
            return false;
        }
        Pottery[] next = Arrays.copyOf(this.slots, this.slots.length);
        VesselContents[] nextContents = Arrays.copyOf(this.contents, this.contents.length);
        boolean[] nextLids = Arrays.copyOf(this.lids, this.lids.length);
        String[] nextDyes = Arrays.copyOf(this.dyes, this.dyes.length);
        next[index] = pottery;
        nextContents[index] = contents == null || contents.isEmpty() ? VesselContents.EMPTY : contents.limitedTo(pottery);
        nextLids[index] = lid && !pottery.isPlate();
        nextDyes[index] = dye == null || dye.isEmpty() ? null : dye;
        this.planters[index] = planter;
        this.replace(next, nextContents, nextLids, nextDyes);
        return true;
    }

    public @Nullable Pottery take(int index) {
        if (this.slots[index] == null) {
            return null;
        }
        Pottery taken = this.slots[index];
        dropServings(index);
        this.planters[index] = null;
        Pottery[] next = Arrays.copyOf(this.slots, this.slots.length);
        VesselContents[] nextContents = Arrays.copyOf(this.contents, this.contents.length);
        boolean[] nextLids = Arrays.copyOf(this.lids, this.lids.length);
        String[] nextDyes = Arrays.copyOf(this.dyes, this.dyes.length);
        next[index] = null;
        nextContents[index] = VesselContents.EMPTY;
        nextLids[index] = false;
        nextDyes[index] = null;
        this.replace(next, nextContents, nextLids, nextDyes);
        return taken;
    }

    //? if >=26.1 {
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        dropDisplayedItems();
        super.preRemoveSideEffects(pos, state);
    }
    //?}

    void dropDisplayedItems() {
        for (int i = 0; i < displayed.size(); i++) dropDisplayed(i);
    }

    private void dropServings(int dish) {
        dropDisplayed(SLOTS + dish);
        if (slots[dish].isPlatter()) {
            for (int i = 0; i < PlatterSegments.COUNT; i++) dropDisplayed(i);
        } else {
            dropDisplayed(dish);
        }
    }

    private void dropDisplayed(int index) {
        ItemStack stack = displayed.set(index, ItemStack.EMPTY);
        if (!stack.isEmpty() && level != null && !level.isClientSide()) Block.popResource(level, worldPosition, stack);
    }

    public void dropAll() {
        if (this.level == null || this.level.isClientSide()) {
            return;
        }
        for (int index = 0; index < this.slots.length; index++) {
            Pottery pottery = this.slots[index];
            if (pottery == null) {
                continue;
            }
            dropServings(index);
            this.dropPlanting(index);
            this.level.addFreshEntity(new ItemEntity(
                    this.level,
                    this.worldPosition.getX() + 0.5,
                    this.worldPosition.getY() + 0.5,
                    this.worldPosition.getZ() + 0.5,
                    PotteryItem.stack(pottery, this.contents[index], this.lids[index], this.dyes[index])
            ));
        }
    }

    private void replace(Pottery[] next, VesselContents[] nextContents, boolean[] nextLids, String[] nextDyes) {
        boolean any = false;
        for (int index = 0; index < next.length; index++) {
            this.slots[index] = next[index];
            this.contents[index] = nextContents[index] == null ? VesselContents.EMPTY : nextContents[index];
            this.lids[index] = next[index] != null && nextLids[index];
            this.dyes[index] = next[index] == null ? null : nextDyes[index];
            any |= next[index] != null;
        }
        if (!any && this.level != null) {
            this.level.removeBlock(this.worldPosition, false);
            return;
        }
        this.sync();
    }

    //? if >=26.1 {
    @Override
    protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput output) {
        super.saveAdditional(output);
        output.store("pottery", CompoundTag.CODEC, this.saveSlots());
        net.minecraft.world.ContainerHelper.saveAllItems(output, displayed);
    }

    @Override
    protected void loadAdditional(net.minecraft.world.level.storage.ValueInput input) {
        super.loadAdditional(input);
        input.read("pottery", CompoundTag.CODEC).ifPresent(this::loadSlots);
        displayed.clear();
        net.minecraft.world.ContainerHelper.loadAllItems(input, displayed);
    }
    //?} else {
    /*@Override
    protected void saveAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("pottery", this.saveSlots());
        net.minecraft.world.ContainerHelper.saveAllItems(tag, displayed, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.loadSlots(Nbt.compound(tag, "pottery"));
        displayed.clear();
        net.minecraft.world.ContainerHelper.loadAllItems(tag, displayed, registries);
    }
    *///?}

    private static VesselContents[] blank() {
        VesselContents[] contents = new VesselContents[SLOTS];
        Arrays.fill(contents, VesselContents.EMPTY);
        return contents;
    }

    // Ctrl-pick already carries the selected pot. Omit the other slots from vanilla's extra block data.
    //? if >=26.1 {
    @Override
    public void removeComponentsFromTag(net.minecraft.world.level.storage.ValueOutput output) {
        super.removeComponentsFromTag(output);
        output.discard("pottery");
        output.discard("Items");
    }
    //?} else {
    /*@Override
    public void removeComponentsFromTag(CompoundTag tag) {
        super.removeComponentsFromTag(tag);
        tag.remove("pottery");
        tag.remove("Items");
    }
    *///?}

    private CompoundTag saveSlots() {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        for (int index = 0; index < this.slots.length; index++) {
            Pottery slot = this.slots[index];
            CompoundTag entry = new CompoundTag();
            if (slot != null) {
                entry.put("pottery", PotteryTags.save(slot));
                this.contents[index].write(entry);
                if (this.planters[index] != null) {
                    this.planters[index].save(entry);
                }
                if (this.lids[index]) {
                    entry.putBoolean("lid", true);
                }
                if (this.dyes[index] != null && !this.dyes[index].isEmpty()) {
                    entry.putString("dye", this.dyes[index]);
                }
            }
            list.add(entry);
        }
        tag.put("slots", list);
        return tag;
    }

    private void loadSlots(CompoundTag tag) {
        ListTag list = Nbt.list(tag, "slots");
        for (int index = 0; index < this.slots.length; index++) {
            this.slots[index] = null;
            this.contents[index] = VesselContents.EMPTY;
            this.lids[index] = false;
            this.dyes[index] = null;
            this.planters[index] = null;
            if (index >= list.size()) {
                continue;
            }
            CompoundTag entry = Nbt.compoundAt(list, index);
            if (level != null && level.isClientSide()) {
                diners[index] = entry.contains("diner") ? new Diner(Nbt.getInt(entry, "diner"), Nbt.getInt(entry, "start"),
                        Nbt.getInt(entry, "duration"), Nbt.getBoolean(entry, "from_table"), Nbt.getBoolean(entry, "left")) : null;
            }
            CompoundTag pottery = Nbt.compound(entry, "pottery");
            if (!pottery.isEmpty()) {
                this.slots[index] = PotteryTags.load(pottery);
                if (this.slots[index] == null) continue;
                if (index >= CORNERS) this.slots[index] = this.slots[index].fitSavedPlate();
                this.contents[index] = VesselContents.read(entry).limitedTo(this.slots[index]);
                this.lids[index] = Nbt.getBoolean(entry, "lid") && !this.slots[index].isPlate();
                if (entry.contains("soil") && this.contents[index].isEmpty() && !this.lids[index] && Planter.fits(this.slots[index])) {
                    this.planters[index] = Planter.load(entry, this.slots[index].size());
                }
                String dye = Nbt.getString(entry, "dye");
                this.dyes[index] = dye.isEmpty() ? null : dye;
            }
        }
        if (list.size() == CORNERS) migrateCornerPlates();
    }

    private void migrateCornerPlates() {
        for (int corner = 0; corner < CORNERS; corner++) {
            Pottery plate = slots[corner];
            if (plate == null || !plate.isPlate() || plate.isPlatter()) continue;
            slots[corner] = null;
            boolean moved = false;
            for (int offset = 0; offset < CORNERS; offset++) {
                int edge = CORNERS + (corner + offset) % CORNERS;
                if (!canPlace(edge, plate)) continue;
                slots[edge] = plate;
                contents[edge] = contents[corner];
                contents[corner] = VesselContents.EMPTY;
                lids[edge] = lids[corner];
                lids[corner] = false;
                dyes[edge] = dyes[corner];
                dyes[corner] = null;
                planters[edge] = planters[corner];
                planters[corner] = null;
                moved = true;
                break;
            }
            if (!moved) slots[corner] = plate;
        }
    }

    private void sync() {
        this.setChanged();
        if (this.level == null || this.level.isClientSide()) {
            return;
        }
        BlockState state = this.getBlockState();
        int light = this.light();
        if (state.is(ModBlocks.POTTERY) && state.getValue(PotteryBlock.LIGHT) != light) {
            this.level.setBlock(this.worldPosition, state.setValue(PotteryBlock.LIGHT, light), Block.UPDATE_ALL);
            state = this.getBlockState();
        }
        this.level.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_CLIENTS);
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
        CompoundTag tag = this.saveCustomOnly(registries);
        ListTag entries = Nbt.list(Nbt.compound(tag, "pottery"), "slots");
        for (int i = 0; i < entries.size(); i++) {
            Diner diner = diner(i);
            if (diner == null) continue;
            CompoundTag entry = Nbt.compoundAt(entries, i);
            entry.putInt("diner", diner.playerId());
            entry.putInt("start", diner.startTick());
            entry.putInt("duration", diner.duration());
            entry.putBoolean("from_table", diner.fromTable());
            entry.putBoolean("left", diner.left());
        }
        return tag;
    }
}
