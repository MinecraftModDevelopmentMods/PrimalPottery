package net.modcrafters.minecraft.primalpottery.block;

import net.modcrafters.minecraft.primalpottery.pottery.PotteryTags;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.core.component.DataComponents;
import net.modcrafters.minecraft.primalpottery.item.PotteryItem;
import net.modcrafters.minecraft.primalpottery.menu.PaintingMenu;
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

    void stamp(ServerPlayer player, FacePaint pattern) {
        ItemStack held = player.getMainHandItem(), icon = player.getOffhandItem();
        var pot = PotteryItem.read(held);
        if (pot.paint().equals(pattern)) return;
        int[] cost = new int[FacePaint.COLORS];
        for (int i = 0; i < FacePaint.CELLS; i++) {
            int color = pattern.color(i);
            if (color != FacePaint.ERASE && color != pot.paint().color(i)) cost[color]++;
        }

        var inventory = player.getInventory();
        int[] spend = new int[inventory.getContainerSize()];
        int[] remaining = tanks.clone();
        var missing = Component.empty();
        boolean shortOfPaint = false;
        for (int color = 0; color < cost.length; color++) {
            if (cost[color] == 0) continue;
            remaining[color] -= cost[color];
            var dye = PaintingMenu.dye(color);
            for (int slot = 0; remaining[color] < 0 && slot < spend.length; slot++) {
                ItemStack stack = inventory.getItem(slot);
                if (!stack.is(dye)) continue;
                int available = stack.getCount() - (stack == icon ? 1 : 0);
                spend[slot] = Math.min(available, Math.ceilDiv(-remaining[color], DYE_VOLUME));
                remaining[color] += spend[slot] * DYE_VOLUME;
            }
            if (remaining[color] < 0) {
                if (shortOfPaint) missing.append(", ");
                missing.append(Component.translatable("message.primalpottery.paint.amount", new ItemStack(dye).getHoverName(), -remaining[color]));
                shortOfPaint = true;
            }
        }
        if (shortOfPaint) {
            player.sendSystemMessage(Component.translatable("message.primalpottery.paint.missing", missing, icon.getHoverName()));
            return;
        }

        for (int slot = 0; slot < spend.length; slot++) {
            if (spend[slot] > 0) inventory.getItem(slot).shrink(spend[slot]);
        }
        System.arraycopy(remaining, 0, tanks, 0, tanks.length);
        setChanged();
        PotteryItem.editOne(player, net.minecraft.world.InteractionHand.MAIN_HAND, painted ->
                CustomData.update(DataComponents.CUSTOM_DATA, painted, tag -> tag.put("pottery", PotteryTags.save(pot.withPaint(pattern)))));
        inventory.setChanged();
        player.sendSystemMessage(Component.translatable("message.primalpottery.paint.stamped", icon.getHoverName()), true);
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
