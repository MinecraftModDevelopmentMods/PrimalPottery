package net.modcrafters.minecraft.primalpottery.legacy.client;

import net.modcrafters.minecraft.primalpottery.legacy.PaintedPotEntity;
import net.modcrafters.minecraft.primalpottery.legacy.PaintingRegistration;
import net.modcrafters.minecraft.primalpottery.legacy.PotBounds;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryLayout;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.*;
import net.minecraftforge.client.event.DrawBlockHighlightEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

@Mod.EventBusSubscriber(modid = "primalpottery", value = Side.CLIENT)
public final class PlacementOutline {
    @SubscribeEvent public static void draw(DrawBlockHighlightEvent event) {
        EntityPlayer player = event.getPlayer();
        ItemStack held = player.getHeldItemMainhand().isEmpty() ? player.getHeldItemOffhand() : player.getHeldItemMainhand();
        RayTraceResult hit = event.getTarget();
        if (!PaintingRegistration.isPot(held) || hit.typeOfHit != RayTraceResult.Type.BLOCK) return;
        BlockPos pos = hit.getBlockPos();
        EnumFacing face = hit.sideHit;
        TileEntity entity = player.world.getTileEntity(pos);
        if (!(entity instanceof PaintedPotEntity)) {
            if (face != EnumFacing.UP) return;
            pos = pos.up();
            entity = player.world.getTileEntity(pos);
        }
        double x = hit.hitVec.x - pos.getX() - face.getDirectionVec().getX() * 1e-6;
        double z = hit.hitVec.z - pos.getZ() - face.getDirectionVec().getZ() * 1e-6;
        Pottery shape = PaintedPotEntity.fromStack(held);
        int slot = entity instanceof PaintedPotEntity
                ? ((PaintedPotEntity) entity).layout().destination(shape, x, z, player.isSneaking(), face.getDirectionVec().getX(), face.getDirectionVec().getZ())
                : PotteryLayout.preferred(shape, x, z);
        if (slot < 0) return;
        float partial = event.getPartialTicks();
        Vec3d camera = player.getPositionEyes(partial).subtract(0, player.getEyeHeight(), 0);
        AxisAlignedBB box = PotBounds.box(slot, shape).offset(pos).offset(-camera.x, -camera.y, -camera.z);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.disableTexture2D();
        GlStateManager.depthMask(false);
        GlStateManager.glLineWidth(2);
        RenderGlobal.drawSelectionBoundingBox(box.grow(.002), 0, 0, 0, .42F);
        GlStateManager.depthMask(true);
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
        event.setCanceled(true);
    }
    private PlacementOutline() {}
}
