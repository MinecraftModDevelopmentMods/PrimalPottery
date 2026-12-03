package net.modcrafters.minecraft.primalpottery.legacy;

import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryLayout;

public final class PotBounds {
    private PotBounds() {}
    public static AxisAlignedBB box(int slot, Pottery pot) {
        double x = PotteryLayout.centerX(slot, pot), z = PotteryLayout.centerZ(slot, pot);
        double radius = pot.size() == Pottery.Size.LARGE ? .5 : .25;
        double height = pot.size() == Pottery.Size.LARGE ? 1 : .5;
        if (pot.isPlate()) {
            radius = pot.isPlatter() ? pot.widestRadius() / 32 : 1./6;
            height = pot.isPlatter() ? pot.height() / 32 : 3./32;
        }
        return new AxisAlignedBB(x - radius, 0, z - radius, x + radius, height, z + radius);
    }

    static int nearest(PotteryLayout layout, BlockPos pos, Vec3d from, Vec3d to) {
        int nearest = -1;
        double distance = Double.POSITIVE_INFINITY;
        for (int i = 0; i < PotteryLayout.COUNT; i++) {
            Pottery pot = layout.at(i);
            if (pot == null) continue;
            RayTraceResult hit = box(i, pot).offset(pos).calculateIntercept(from, to);
            if (hit == null) continue;
            double candidate = from.squareDistanceTo(hit.hitVec);
            if (candidate < distance) {
                distance = candidate;
                nearest = i;
            }
        }
        return nearest;
    }
}
