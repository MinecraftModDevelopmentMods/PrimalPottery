package net.modcrafters.minecraft.primalpottery.legacy;

import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryTemplates;
import java.util.List;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.translation.I18n;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;
import net.modcrafters.minecraft.primalpottery.template.TemplateKind;

final class ForgeTemplateItem extends Item {
    private final TemplateKind kind;

    ForgeTemplateItem(TemplateKind kind) {
        this.kind = kind;
        setRegistryName("primalpottery", kind.id);
        setUnlocalizedName("primalpottery." + kind.id);
        setMaxStackSize(kind == kind.blueprint() ? 1 : 64);
        setCreativeTab(CreativeTabs.MISC);
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        if (player instanceof EntityPlayerMP) TemplateChannel.EDITS.open((EntityPlayerMP) player, hand, kind);
        return new ActionResult<>(EnumActionResult.SUCCESS, player.getHeldItem(hand));
    }

    @Override public EnumActionResult onItemUse(EntityPlayer player, World level, BlockPos pos, EnumHand hand,
                                               EnumFacing face, float x, float y, float z) {
        return onItemRightClick(level, player, hand).getType();
    }

    @Override public void addInformation(ItemStack stack, World level, List<String> lines, ITooltipFlag flag) {
        if (kind != kind.blueprint()) return;
        Pottery profile = ForgeStackProfiles.INSTANCE.read(stack);
        if (profile == null || profile.size() != kind.size) profile = PotteryTemplates.fresh(kind.size);
        Pottery.Info info = profile.classify();
        lines.add(I18n.translateToLocalFormatted("tooltip.primalpottery.type", I18n.translateToLocalFormatted(info.type().tooltipKey())));
        lines.add(I18n.translateToLocalFormatted(kind.size == Pottery.Size.LARGE ? "tooltip.primalpottery.wheel_clay_block" : "tooltip.primalpottery.wheel_clay_ball"));
        if (info.volume() > 0) lines.add(I18n.translateToLocalFormatted("tooltip.primalpottery.capacity", info.volume()));
    }
}
