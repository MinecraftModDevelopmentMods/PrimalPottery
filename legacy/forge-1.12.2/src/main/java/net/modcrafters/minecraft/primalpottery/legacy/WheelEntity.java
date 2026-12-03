package net.modcrafters.minecraft.primalpottery.legacy;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ITickable;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryTemplates;
import net.modcrafters.minecraft.primalpottery.pottery.WheelClay;
import net.modcrafters.minecraft.primalpottery.template.TemplateKind;
import net.modcrafters.minecraft.primalpottery.wheel.WheelInteraction;

public final class WheelEntity extends TileEntity implements ITickable {
    public final WheelClay clay = new WheelClay();
    private ItemStack installed = ItemStack.EMPTY;
    private ItemStack visual = ItemStack.EMPTY;
    private Pottery visualProfile;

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
        ItemStack result = new ItemStack(PrimalPotteryForge.RAW);
        ForgeStackProfiles.INSTANCE.write(result, shape);
        return result;
    }

    ItemStack takeClay() { return raw(clay.take()); }
    ItemStack takeBlueprint() {
        ItemStack previous = installed;
        installed = ItemStack.EMPTY;
        return previous;
    }

    public void update() {
        if (!clay.tick() || world.isRemote) return;
        if (clay.momentum() == 0) synchronize();
        else markDirty();
    }

    boolean use(EntityPlayer player, EnumHand hand, double x, double y, double z) {
        ItemStack held = player.getHeldItem(hand);
        boolean server = !world.isRemote;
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
                return held.getItem() == PrimalPotteryForge.RAW ? ForgeStackProfiles.INSTANCE.read(held) : null;
            }
            public boolean holdsClay(Pottery.Size size) {
                return held.getItem() == (size == Pottery.Size.LARGE ? Item.getItemFromBlock(Blocks.CLAY) : Items.CLAY_BALL);
            }
            public void consumeClay() { if (!player.capabilities.isCreativeMode) held.shrink(1); }
            public void exchangeBlueprint() {
                ItemStack previous = installed;
                installed = held.isEmpty() ? ItemStack.EMPTY : held.splitStack(1);
                give(previous);
            }
            public void giveRaw(Pottery shape) { give(raw(shape)); }
            private void give(ItemStack stack) {
                if (stack.isEmpty()) return;
                if (held.isEmpty()) player.setHeldItem(hand, stack);
                else if (!player.inventory.addItemStackToInventory(stack)) player.dropItem(stack, false);
            }
        };
        boolean used = interaction.use(clay, x, y, z, server);
        if (used && server) synchronize();
        return used;
    }

    private void synchronize() {
        markDirty();
        IBlockState state = world.getBlockState(pos);
        world.notifyBlockUpdate(pos, state, state, 2);
    }

    @Override public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        if (!installed.isEmpty()) tag.setTag("blueprint", installed.writeToNBT(new NBTTagCompound()));
        if (clay.target() != null) tag.setTag("target", ForgePotteryTags.save(clay.target()));
        if (clay.start() != null) tag.setTag("start", ForgePotteryTags.save(clay.start()));
        tag.setInteger("worked", clay.worked());
        tag.setInteger("momentum", clay.momentum());
        tag.setInteger("angle", clay.angle());
        return tag;
    }

    @Override public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        installed = new ItemStack(tag.getCompoundTag("blueprint"));
        clay.restore(ForgePotteryTags.readProfile(tag.getCompoundTag("start")),
                ForgePotteryTags.readProfile(tag.getCompoundTag("target")),
                tag.getInteger("worked"), tag.getInteger("momentum"), tag.getInteger("angle"));
    }

    @Override public NBTTagCompound getUpdateTag() { return writeToNBT(new NBTTagCompound()); }
    @Override public SPacketUpdateTileEntity getUpdatePacket() {
        return new SPacketUpdateTileEntity(pos, 0, getUpdateTag());
    }
    @Override public void onDataPacket(NetworkManager network, SPacketUpdateTileEntity packet) {
        readFromNBT(packet.getNbtCompound());
    }
}
