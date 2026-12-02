package net.modcrafters.minecraft.primalpottery.forge;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;
import net.modcrafters.minecraft.primalpottery.pottery.PaintedVessel;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;

public final class PaintedPotEntity extends BlockEntity {
    public static final ModelProperty<Pottery> PROFILE = new ModelProperty<>();
    private Pottery pot = PaintedVessel.SAMPLE;

    PaintedPotEntity(BlockPos pos, BlockState state) {
        super(PrimalPotteryForge.ENTITY.get(), pos, state);
    }

    public static Pottery fromStack(ItemStack stack) {
        CompoundTag tag = stack.getTagElement("pottery");
        return tag == null ? PaintedVessel.SAMPLE : ForgePotteryTags.load(tag);
    }

    void install(ItemStack stack) {
        pot = fromStack(stack);
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    ItemStack pickup() {
        ItemStack result = new ItemStack(PrimalPotteryForge.ITEM.get());
        result.addTagElement("pottery", ForgePotteryTags.save(pot));
        return result;
    }

    @Override public ModelData getModelData() { return ModelData.builder().with(PROFILE, pot).build(); }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("pottery", ForgePotteryTags.save(pot));
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        pot = ForgePotteryTags.load(tag.getCompound("pottery"));
        if (level != null && level.isClientSide) {
            requestModelDataUpdate();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 8);
        }
    }

    @Override public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
