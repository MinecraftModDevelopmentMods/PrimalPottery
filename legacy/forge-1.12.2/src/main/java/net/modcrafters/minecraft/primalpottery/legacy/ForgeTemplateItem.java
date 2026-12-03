package net.modcrafters.minecraft.primalpottery.legacy;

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
}
