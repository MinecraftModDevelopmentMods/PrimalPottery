package net.modcrafters.minecraft.primalpottery.legacy.dining;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.modcrafters.minecraft.primalpottery.legacy.client.PaintingClient;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import org.lwjgl.opengl.GL11;
import net.modcrafters.minecraft.primalpottery.dining.DiningMesh;
import net.modcrafters.minecraft.primalpottery.dining.DiningScene;
import net.modcrafters.minecraft.primalpottery.dining.Point;
import net.modcrafters.minecraft.primalpottery.legacy.PaintedPotEntity;

@Mod.EventBusSubscriber(modid = "primalpottery", value = Side.CLIENT)
public final class DiningRenderer extends DiningScene<ItemStack> {
    private static final ResourceLocation TOOLS = new ResourceLocation("primalpottery", "textures/block/cutlery.png");
    private static final ResourceLocation PIXEL = new ResourceLocation("primalpottery", "textures/block/serving_pixel.png");
    private final Minecraft mc = Minecraft.getMinecraft();
    private final PaintedPotEntity tile;
    private final float partial;

    private DiningRenderer(PaintedPotEntity tile, float partial) {
        this.tile = tile;
        this.partial = partial;
    }

    @SubscribeEvent public static void register(ModelRegistryEvent event) {
        ModelLoader.setCustomModelResourceLocation(DiningRegistration.cutlery(), 0, new ModelResourceLocation("primalpottery:cutlery", "inventory"));
    }

    @SubscribeEvent public static void hand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.player == null || mc.objectMouseOver == null
                || mc.objectMouseOver.typeOfHit != net.minecraft.util.math.RayTraceResult.Type.BLOCK) return;
        net.minecraft.tileentity.TileEntity tile = mc.world.getTileEntity(mc.objectMouseOver.getBlockPos());
        if (tile instanceof PaintedPotEntity && ((PaintedPotEntity) tile).dining.seated(mc.player.getEntityId())) event.setCanceled(true);
    }

    public static void draw(PaintedPotEntity tile, double x, double y, double z, float partial) {
        if (!tile.dining.hasVisuals()) return;
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.scale(1./32, 1./32, 1./32);
        new DiningRenderer(tile, partial).draw(tile.layout(), tile.dining, tile.getWorld().getTotalWorldTime() + partial);
        GlStateManager.popMatrix();
    }
    @Override protected boolean empty(ItemStack stack) { return stack.isEmpty(); }
    @Override protected boolean soup(ItemStack stack) {
        return stack.getItem() == Items.MUSHROOM_STEW || stack.getItem() == Items.RABBIT_STEW || stack.getItem() == Items.BEETROOT_SOUP;
    }
    @Override protected Point mouth(int id) {
        Entity eater = tile.getWorld().getEntityByID(id);
        if (!(eater instanceof EntityPlayer)) return null;
        Vec3d point = eater.getPositionEyes(partial).add(eater.getLook(partial).scale(.65)).addVector(0, -.11, 0);
        return local(point);
    }
    private Point local(Vec3d point) {
        return new Point(point.x - tile.getPos().getX(), point.y - tile.getPos().getY(),
                point.z - tile.getPos().getZ()).scale(32);
    }
    @Override protected int[] pixels(ItemStack stack) {
        return PaintingClient.iconPixels(mc.player, stack);
    }
    @Override protected void item(ItemStack stack, Point at, double width) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(at.x, at.y, at.z);
        GlStateManager.rotate(-90, 1, 0, 0);
        GlStateManager.scale(width, width, width);
        mc.getRenderItem().renderItem(stack, ItemCameraTransforms.TransformType.FIXED);
        GlStateManager.popMatrix();
    }
    @Override protected void mesh(DiningMesh model, boolean food, Point at, double yaw, double pitch, double roll, double scale) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(at.x, at.y, at.z);
        GlStateManager.rotate((float)yaw, 0, 1, 0);
        GlStateManager.rotate((float)pitch, 1, 0, 0);
        GlStateManager.rotate((float)roll, 0, 0, 1);
        GlStateManager.scale(scale, scale, scale);
        mc.getTextureManager().bindTexture(food ? PIXEL : TOOLS);
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR_NORMAL);
        for (DiningMesh.Face face : model.faces) {
            for (int i = 0; i < 4; i++) {
                Point p = face.vertices[i];
                buffer.pos(p.x, p.y, p.z).tex(face.u[i], face.v[i])
                        .color(face.rgb >> 16 & 255, face.rgb >> 8 & 255, face.rgb & 255, 255)
                        .normal((float)face.normal.x, (float)face.normal.y, (float)face.normal.z).endVertex();
            }
        }
        tessellator.draw();
        GlStateManager.color(1,1,1,1);
        GlStateManager.popMatrix();
    }

    @Override protected void arm(int player, boolean right, Point grip) {
        if (mc.player == null || mc.player.getEntityId() != player || mc.gameSettings.thirdPersonView != 0 || mc.gameSettings.hideGUI
                || mc.player.isInvisible()) return;
        Point eye = local(mc.player.getPositionEyes(partial));
        double turn = Math.toRadians(mc.player.prevRotationYaw + (mc.player.rotationYaw - mc.player.prevRotationYaw) * partial);
        double side = right ? 1 : -1;
        Point elbow = eye.add(-side * 15 * Math.cos(turn) + 4 * Math.sin(turn), -16, -side * 15 * Math.sin(turn) - 4 * Math.cos(turn));
        Point reach = grip.subtract(elbow);
        float yaw = (float) Math.toDegrees(Math.atan2(reach.x, reach.z));
        float pitch = (float) Math.toDegrees(Math.atan2(Math.hypot(reach.x, reach.z), reach.y));
        float length = (float) Math.sqrt(reach.x * reach.x + reach.y * reach.y + reach.z * reach.z);
        GlStateManager.pushMatrix();
        GlStateManager.translate(grip.x, grip.y, grip.z);
        GlStateManager.rotate(yaw, 0, 1, 0);
        GlStateManager.rotate(pitch, 1, 0, 0);
        GlStateManager.scale(20, length * 16 / 12, 20);
        GlStateManager.translate((right ? 6.6 : -6.6) / 16, -11. / 16, 0);
        mc.getTextureManager().bindTexture(mc.player.getLocationSkin());
        RenderPlayer renderer = mc.getRenderManager().getSkinMap().get(mc.player.getSkinType());
        if (right) renderer.renderRightArm(mc.player); else renderer.renderLeftArm(mc.player);
        GlStateManager.popMatrix();
    }
}
