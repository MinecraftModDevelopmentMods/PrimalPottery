package net.modcrafters.minecraft.primalpottery.legacy;

import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.UUID;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;
import net.modcrafters.minecraft.primalpottery.legacy.client.ForgeTemplateScreen;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryDisc;
import net.modcrafters.minecraft.primalpottery.template.TemplateEdits;
import net.modcrafters.minecraft.primalpottery.template.TemplateKind;
import net.modcrafters.minecraft.primalpottery.template.TemplateWire;

public final class TemplateChannel {
    private static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel("pottery_templates");

    static final TemplateEdits<EntityPlayerMP, EnumHand, ItemStack> EDITS =
            new TemplateEdits<EntityPlayerMP, EnumHand, ItemStack>(ForgeStackProfiles.INSTANCE) {
        protected ItemStack held(EntityPlayerMP player, EnumHand hand) { return player.getHeldItem(hand); }

        protected void show(EntityPlayerMP player, UUID token, Pottery shape) {
            CHANNEL.sendTo(new Open(token, shape), player);
        }

        protected void giveBlueprint(EntityPlayerMP player, EnumHand hand, ItemStack raw, TemplateKind kind, Pottery shape) {
            ItemStack blueprint = new ItemStack(PrimalPotteryForge.template(kind));
            if (raw.hasTagCompound()) blueprint.setTagCompound(raw.getTagCompound().copy());
            ForgeStackProfiles.INSTANCE.write(blueprint, shape);
            raw.shrink(1);
            if (raw.isEmpty()) player.setHeldItem(hand, blueprint);
            else if (!player.inventory.addItemStackToInventory(blueprint)) player.dropItem(blueprint, false);
        }
    };

    static void register() {
        CHANNEL.registerMessage((Open message, net.minecraftforge.fml.common.network.simpleimpl.MessageContext ctx) -> {
            ForgeTemplateScreen.openOnClientThread(message.token, message.shape);
            return null;
        }, Open.class, 0, Side.CLIENT);
        CHANNEL.registerMessage((Stamp message, net.minecraftforge.fml.common.network.simpleimpl.MessageContext ctx) -> {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> EDITS.finish(player, message.token, message.rings));
            return null;
        }, Stamp.class, 1, Side.SERVER);
    }

    public static void finish(UUID token, List<PotteryDisc> rings) {
        CHANNEL.sendToServer(new Stamp(token, rings));
    }

    public static final class Open implements IMessage {
        private UUID token;
        private Pottery shape;
        public Open() {}
        Open(UUID token, Pottery shape) { this.token = token; this.shape = shape; }
        public void toBytes(ByteBuf buf) { TemplateWire.writeToken(buf, token); TemplateWire.writeShape(buf, shape); }
        public void fromBytes(ByteBuf buf) { token = TemplateWire.readToken(buf); shape = TemplateWire.readShape(buf); }
    }

    public static final class Stamp implements IMessage {
        private UUID token;
        private List<PotteryDisc> rings;
        public Stamp() {}
        Stamp(UUID token, List<PotteryDisc> rings) { this.token = token; this.rings = rings; }
        public void toBytes(ByteBuf buf) { TemplateWire.writeToken(buf, token); TemplateWire.writeRings(buf, rings); }
        public void fromBytes(ByteBuf buf) { token = TemplateWire.readToken(buf); rings = TemplateWire.readRings(buf); }
    }

    private TemplateChannel() {}
}
