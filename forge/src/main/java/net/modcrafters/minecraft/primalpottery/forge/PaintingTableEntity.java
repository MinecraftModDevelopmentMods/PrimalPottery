package net.modcrafters.minecraft.primalpottery.forge;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.modcrafters.minecraft.primalpottery.painting.PigmentTanks;
import net.modcrafters.minecraft.primalpottery.painting.Pigments;

public final class PaintingTableEntity extends BlockEntity {
    public final PigmentTanks tanks = new PigmentTanks();

    PaintingTableEntity(BlockPos pos, BlockState state) { super(PaintingRegistration.ENTITY.get(), pos, state); }

    @Override public void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        CompoundTag paint = new CompoundTag();
        for (int i = 0; i < Pigments.NAMES.length; i++) paint.putInt(Pigments.NAMES[i], tanks.get(i));
        tag.put("tanks", paint);
    }
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        CompoundTag paint = tag.getCompound("tanks");
        for (int i = 0; i < Pigments.NAMES.length; i++) tanks.set(i, paint.getInt(Pigments.NAMES[i]));
    }
}
