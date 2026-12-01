package net.modcrafters.minecraft.primalpottery.block;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.modcrafters.minecraft.primalpottery.pottery.FacePaint;
import net.modcrafters.minecraft.primalpottery.pottery.Nbt;

public final class PaintingTableEntity extends BlockEntity implements ContainerData {
    public static final int DYE_VOLUME = 100;
    private final int[] tanks = new int[FacePaint.COLORS];

    public PaintingTableEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PAINTING_TABLE, pos, state);
    }

    @Override
    public int getCount() {
        return tanks.length;
    }

    @Override
    public int get(int color) {
        return tanks[color];
    }

    @Override
    public void set(int color, int volume) {
        tanks[color] = Math.clamp(volume, 0, DYE_VOLUME);
        setChanged();
    }

    private CompoundTag saveTanks() {
        CompoundTag tag = new CompoundTag();
        for (DyeColor color : DyeColor.values()) {
            tag.putInt(color.getName(), get(color.getId()));
        }
        return tag;
    }

    private void loadTanks(CompoundTag tag) {
        for (DyeColor color : DyeColor.values()) {
            tanks[color.getId()] = Math.clamp(Nbt.getInt(tag, color.getName()), 0, DYE_VOLUME);
        }
    }

    //? if >=26.1 {
    @Override
    protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput output) {
        super.saveAdditional(output);
        output.store("tanks", CompoundTag.CODEC, saveTanks());
    }

    @Override
    protected void loadAdditional(net.minecraft.world.level.storage.ValueInput input) {
        super.loadAdditional(input);
        loadTanks(input.read("tanks", CompoundTag.CODEC).orElseGet(CompoundTag::new));
    }
    //?} else {
    /*@Override
    protected void saveAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("tanks", saveTanks());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        loadTanks(Nbt.compound(tag, "tanks"));
    }
    *///?}
}
