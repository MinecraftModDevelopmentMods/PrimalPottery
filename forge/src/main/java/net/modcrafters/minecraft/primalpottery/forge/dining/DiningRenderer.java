package net.modcrafters.minecraft.primalpottery.forge.dining;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.modcrafters.minecraft.primalpottery.forge.client.PaintingClient;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.modcrafters.minecraft.primalpottery.dining.DiningMesh;
import net.modcrafters.minecraft.primalpottery.dining.DiningScene;
import net.modcrafters.minecraft.primalpottery.dining.Point;
import net.modcrafters.minecraft.primalpottery.forge.PaintedPotEntity;

@Mod.EventBusSubscriber(modid = "primalpottery", value = Dist.CLIENT)
public final class DiningRenderer extends DiningScene<ItemStack> {
    private static final ResourceLocation TOOLS = new ResourceLocation("primalpottery", "textures/block/cutlery.png");
    private static final ResourceLocation PIXEL = new ResourceLocation("primalpottery", "textures/block/serving_pixel.png");
    private final Minecraft mc = Minecraft.getInstance();
    private final PaintedPotEntity tile;
    private final float partial;
    private final PoseStack pose;
    private final MultiBufferSource buffers;
    private final int light, overlay;
    private DiningRenderer(PaintedPotEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        this.tile = tile;
        this.partial = partial;
        this.pose = pose;
        this.buffers = buffers;
        this.light = light;
        this.overlay = overlay;
    }

    @SubscribeEvent public static void hand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !(mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit)) return;
        if (mc.level.getBlockEntity(hit.getBlockPos()) instanceof PaintedPotEntity tile
                && tile.dining.seated(mc.player.getId())) event.setCanceled(true);
    }

    public static void draw(PaintedPotEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!tile.dining.hasVisuals()) return;
        pose.pushPose();
        pose.scale(1F / 32, 1F / 32, 1F / 32);
        new DiningRenderer(tile, partial, pose, buffers, light, overlay).draw(tile.layout(), tile.dining, tile.getLevel().getGameTime() + partial);
        pose.popPose();
    }
    @Override protected boolean empty(ItemStack stack) { return stack.isEmpty(); }
    @Override protected boolean soup(ItemStack stack) {
        return stack.getItem() == Items.MUSHROOM_STEW || stack.getItem() == Items.RABBIT_STEW || stack.getItem() == Items.BEETROOT_SOUP || stack.getItem() == Items.SUSPICIOUS_STEW;
    }
    @Override protected Point mouth(int id) {
        Entity eater = tile.getLevel().getEntity(id);
        if (!(eater instanceof Player)) return null;
        Vec3 point = eater.getEyePosition(partial).add(eater.getViewVector(partial).scale(.65)).add(0, -.11, 0);
        return local(point);
    }
    private Point local(Vec3 point) {
        return new Point(point.x - tile.getBlockPos().getX(), point.y - tile.getBlockPos().getY(),
                point.z - tile.getBlockPos().getZ()).scale(32);
    }
    @Override protected int[] pixels(ItemStack stack) {
        return PaintingClient.iconPixels(mc.player, stack);
    }
    @Override protected void item(ItemStack stack, Point at, double width) {
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(Axis.XP.rotationDegrees(-90));
        pose.scale((float) width, (float) width, (float) width);
        mc.getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, light, overlay, pose, buffers, tile.getLevel(), 0);
        pose.popPose();
    }
    @Override protected void mesh(DiningMesh model, boolean food, Point at, double yaw, double pitch, double roll, double scale) {
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        pose.mulPose(Axis.YP.rotationDegrees((float) yaw));
        pose.mulPose(Axis.XP.rotationDegrees((float) pitch));
        pose.mulPose(Axis.ZP.rotationDegrees((float) roll));
        pose.scale((float) scale, (float) scale, (float) scale);
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(food ? PIXEL : TOOLS));
        for (DiningMesh.Face face : model.faces) {
            for (int i = 0; i < 4; i++) {
                Point p = face.vertices[i];
                buffer.vertex(pose.last().pose(), (float) p.x, (float) p.y, (float) p.z)
                        .color(face.rgb >> 16 & 255, face.rgb >> 8 & 255, face.rgb & 255, 255)
                        .uv(face.u[i], face.v[i]).overlayCoords(overlay).uv2(light)
                        .normal(pose.last().normal(), (float)face.normal.x, (float)face.normal.y, (float)face.normal.z).endVertex();
            }
        }
        pose.popPose();
    }

    @Override protected void arm(int player, boolean right, Point grip) {
        if (mc.player == null || mc.player.getId() != player || !mc.options.getCameraType().isFirstPerson() || mc.options.hideGui
                || mc.player.isInvisible()) return;
        Point eye = local(mc.player.getEyePosition(partial));
        double turn = Math.toRadians(mc.player.getViewYRot(partial));
        double side = right ? 1 : -1;
        Point elbow = eye.add(-side * 15 * Math.cos(turn) + 4 * Math.sin(turn), -16, -side * 15 * Math.sin(turn) - 4 * Math.cos(turn));
        Point reach = grip.subtract(elbow);
        float yaw = (float) Math.toDegrees(Math.atan2(reach.x, reach.z));
        float pitch = (float) Math.toDegrees(Math.atan2(Math.hypot(reach.x, reach.z), reach.y));
        float length = (float) Math.sqrt(reach.x * reach.x + reach.y * reach.y + reach.z * reach.z);
        pose.pushPose();
        pose.translate(grip.x, grip.y, grip.z);
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        pose.mulPose(Axis.XP.rotationDegrees(pitch));
        pose.scale(20, length * 16 / 12, 20);
        pose.translate((right ? 6.6 : -6.6) / 16, -11. / 16, 0);
        PlayerRenderer renderer = (PlayerRenderer) mc.getEntityRenderDispatcher().getRenderer((AbstractClientPlayer) mc.player);
        if (right) renderer.renderRightHand(pose, buffers, light, mc.player); else renderer.renderLeftHand(pose, buffers, light, mc.player);
        pose.popPose();
    }
}
