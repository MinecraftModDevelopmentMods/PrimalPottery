package net.modcrafters.minecraft.primalpottery.forge;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryTemplates;
import net.modcrafters.minecraft.primalpottery.pottery.WheelClay;
import net.modcrafters.minecraft.primalpottery.template.TemplateKind;
import net.modcrafters.minecraft.primalpottery.wheel.WheelInteraction;

public final class WheelEntity extends BlockEntity {
    public final WheelClay clay = new WheelClay();
    private ItemStack installed = ItemStack.EMPTY;
    private ItemStack visual = ItemStack.EMPTY;
    private Pottery visualProfile;

    WheelEntity(BlockPos pos, BlockState state) {
        super(PrimalPotteryForge.WHEEL_ENTITY.get(), pos, state);
    }

    public ItemStack blueprintStack() { return installed; }

    public ItemStack visibleClay() {
        Pottery shape = clay.shape();
        if (shape != visualProfile) {
            visual = raw(shape);
            visualProfile = shape;
        }
        return visual;
    }

    private static ItemStack raw(Pottery shape) {
        if (shape == null) return ItemStack.EMPTY;
        ItemStack result = new ItemStack(PrimalPotteryForge.RAW.get());
        ForgeStackProfiles.INSTANCE.write(result, shape);
        return result;
    }

    ItemStack takeClay() { return raw(clay.take()); }
    ItemStack takeBlueprint() {
        ItemStack previous = installed;
        installed = ItemStack.EMPTY;
        return previous;
    }

    public void tick() {
        if (!clay.tick() || level.isClientSide) return;
        if (clay.momentum() == 0) synchronize();
        else setChanged();
    }

    boolean use(Player player, InteractionHand hand, double x, double y, double z) {
        ItemStack held = player.getItemInHand(hand);
        boolean server = !level.isClientSide;
        WheelInteraction interaction = new WheelInteraction() {
            public boolean holdingBlueprint() {
                return held.getItem() == PrimalPotteryForge.template(TemplateKind.SMALL_BLUEPRINT)
                        || held.getItem() == PrimalPotteryForge.template(TemplateKind.LARGE_BLUEPRINT);
            }
            public boolean emptyHand() { return held.isEmpty(); }
            public boolean hasBlueprint() { return !installed.isEmpty(); }
            public Pottery blueprint() {
                if (installed.isEmpty()) return null;
                Pottery saved = ForgeStackProfiles.INSTANCE.read(installed);
                Pottery.Size size = installed.getItem() == PrimalPotteryForge.template(TemplateKind.LARGE_BLUEPRINT)
                        ? Pottery.Size.LARGE : Pottery.Size.SMALL;
                return saved != null && saved.size() == size ? saved : PotteryTemplates.fresh(size);
            }
            public Pottery rawShape() {
                return held.getItem() == PrimalPotteryForge.RAW.get() ? ForgeStackProfiles.INSTANCE.read(held) : null;
            }
            public boolean holdsClay(Pottery.Size size) {
                return held.getItem() == (size == Pottery.Size.LARGE ? Items.CLAY : Items.CLAY_BALL);
            }
            public void consumeClay() { if (!player.getAbilities().instabuild) held.shrink(1); }
            public void exchangeBlueprint() {
                ItemStack previous = installed;
                installed = held.isEmpty() ? ItemStack.EMPTY : held.split(1);
                give(previous);
            }
            public void giveRaw(Pottery shape) { give(raw(shape)); }
            private void give(ItemStack stack) {
                if (stack.isEmpty()) return;
                if (held.isEmpty()) player.setItemInHand(hand, stack);
                else if (!player.getInventory().add(stack)) player.drop(stack, false);
            }
        };
        boolean used = interaction.use(clay, x, y, z, server);
        if (used && server) synchronize();
        return used;
    }

    private void synchronize() {
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (!installed.isEmpty()) tag.put("blueprint", installed.save(new CompoundTag()));
        if (clay.target() != null) tag.put("target", ForgePotteryTags.save(clay.target()));
        if (clay.start() != null) tag.put("start", ForgePotteryTags.save(clay.start()));
        tag.putInt("worked", clay.worked());
        tag.putInt("momentum", clay.momentum());
        tag.putInt("angle", clay.angle());
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        installed = ItemStack.of(tag.getCompound("blueprint"));
        clay.restore(ForgePotteryTags.readProfile(tag.getCompound("start")),
                ForgePotteryTags.readProfile(tag.getCompound("target")),
                tag.getInt("worked"), tag.getInt("momentum"), tag.getInt("angle"));
    }

    @Override public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
