package net.modcrafters.minecraft.primalpottery.legacy;

import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.modcrafters.minecraft.primalpottery.pottery.*;
import net.modcrafters.minecraft.primalpottery.painting.PigmentTanks;

public final class PaintingTableBlock extends Block {
    private static final AxisAlignedBB[] SHAPE = {
            box(0, 12, 0, 16, 16, 16), box(1, 0, 1, 4, 12, 4), box(12, 0, 1, 15, 12, 4),
            box(1, 0, 12, 4, 12, 15), box(12, 0, 12, 15, 12, 15)
    };

    private static AxisAlignedBB box(int x, int y, int z, int endX, int endY, int endZ) {
        return new AxisAlignedBB(x / 16d, y / 16d, z / 16d, endX / 16d, endY / 16d, endZ / 16d);
    }

    PaintingTableBlock() {
        super(Material.WOOD);
        setHardness(2);
        setUnlocalizedName("primalpottery.painting_table");
        setCreativeTab(CreativeTabs.DECORATIONS);
    }
    @Override public boolean hasTileEntity(IBlockState state) { return true; }
    @Override public TileEntity createTileEntity(World level, IBlockState state) { return new PaintingTableEntity(); }
    @Override public boolean isOpaqueCube(IBlockState state) { return false; }
    @Override public boolean isFullCube(IBlockState state) { return false; }
    @Override public void addCollisionBoxToList(IBlockState state, World level, BlockPos pos, AxisAlignedBB entityBox,
            List<AxisAlignedBB> collisions, Entity entity, boolean actualState) {
        for (AxisAlignedBB part : SHAPE) addCollisionBoxToList(pos, entityBox, collisions, part);
    }

    @Override public RayTraceResult collisionRayTrace(IBlockState state, World level, BlockPos pos, Vec3d from, Vec3d to) {
        RayTraceResult nearest = null;
        for (AxisAlignedBB part : SHAPE) {
            RayTraceResult hit = rayTrace(pos, from, to, part);
            if (hit != null && (nearest == null || from.squareDistanceTo(hit.hitVec) < from.squareDistanceTo(nearest.hitVec))) nearest = hit;
        }
        return nearest;
    }

    @Override public boolean onBlockActivated(World level, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand,
            EnumFacing face, float x, float y, float z) {
        if (player.openContainer != player.inventoryContainer) return true;
        if (canStamp(player)) {
            if (level.isRemote) net.modcrafters.minecraft.primalpottery.legacy.client.PaintingClient.sendStamp(player, pos);
        } else if (!level.isRemote) open(player, pos);
        return true;
    }
    private static void open(EntityPlayer player, BlockPos pos) {
        player.openGui(PaintingRegistration.mod, 23, player.world, pos.getX(), pos.getY(), pos.getZ());
        if (!(player.openContainer instanceof PaintingMenu)) return;
        PaintingMenu menu = (PaintingMenu) player.openContainer;
        ItemStack main = player.getHeldItemMainhand();
        menu.accept(PaintingRegistration.isPot(main) ? main : player.getHeldItemOffhand());
    }
    private static boolean canStamp(EntityPlayer player) {
        ItemStack held = player.getHeldItemMainhand(), icon = player.getHeldItemOffhand();
        return PaintingRegistration.isPot(held) && !icon.isEmpty() && !(icon.getItem() instanceof ItemBlock)
                && !PaintedPotEntity.fromStack(held).isPlate();
    }
    static void stamp(EntityPlayer player, BlockPos pos, int itemId, String pixels) {
        World level = player.world;
        ItemStack icon = player.getHeldItemOffhand();
        if (player.isSpectator() || !canStamp(player) || player.openContainer != player.inventoryContainer
                || !level.isBlockLoaded(pos) || !level.isBlockModifiable(player, pos)
                || player.getDistanceSqToCenter(pos) > 36
                || net.minecraft.item.Item.getIdFromItem(icon.getItem()) != itemId
                || !(level.getTileEntity(pos) instanceof PaintingTableEntity)) return;
        if (pixels.isEmpty()) { open(player, pos); return; }
        if (pixels.length() != FacePaint.CELLS || !pixels.chars().allMatch(c -> c == '.' || c >= 'A' && c < 'A' + 16)) return;
        FacePaint pattern = FacePaint.read(pixels);
        ItemStack held = player.getHeldItemMainhand();
        Pottery pot = PaintedPotEntity.fromStack(held);
        if (pattern.equals(FacePaint.EMPTY) || pattern.equals(pot.paint())) return;
        PaintingTableEntity table = (PaintingTableEntity) level.getTileEntity(pos);
        TextComponentString missing = new TextComponentString("");
        PigmentTanks.Shortage report = (color, amount) -> {
            if (!missing.getSiblings().isEmpty()) missing.appendText(", ");
            missing.appendSibling(new TextComponentTranslation("message.primalpottery.paint.amount", PaintingRegistration.dye(color).getTextComponent(), amount));
        };
        if (table.tanks.stamp(pot.paint(), pattern, new PaintSupply(player.inventory, icon), report) >= 0) {
            player.sendMessage(new TextComponentTranslation("message.primalpottery.paint.missing", missing, icon.getTextComponent()));
            return;
        }
        ItemStack result = held.splitStack(1);
        ForgeStackProfiles.INSTANCE.write(result, pot.withPaint(pattern));
        if (held.isEmpty()) player.setHeldItem(EnumHand.MAIN_HAND, result);
        else if (!player.inventory.addItemStackToInventory(result)) player.dropItem(result, false);
        table.markDirty();
        player.sendStatusMessage(new TextComponentTranslation("message.primalpottery.paint.stamped", icon.getTextComponent()), true);
    }
}
