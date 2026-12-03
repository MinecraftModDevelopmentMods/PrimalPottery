package net.modcrafters.minecraft.primalpottery.forge;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryLayout;

public final class PotBounds {
    private PotBounds() {}
    public static AABB box(int slot, Pottery pot) {
        double x = PotteryLayout.centerX(slot, pot), z = PotteryLayout.centerZ(slot, pot);
        double radius = pot.size() == Pottery.Size.LARGE ? .5 : .25;
        double height = pot.size() == Pottery.Size.LARGE ? 1 : .5;
        if (pot.isPlate()) {
            radius = pot.isPlatter() ? pot.widestRadius() / 32 : 1./6;
            height = pot.isPlatter() ? pot.height() / 32 : 3./32;
        }
        return new AABB(x - radius, 0, z - radius, x + radius, height, z + radius);
    }

    static int nearest(PotteryLayout layout, BlockPos pos, Vec3 from, Vec3 to) {
        int nearest = -1;
        double distance = Double.POSITIVE_INFINITY;
        for (int i = 0; i < PotteryLayout.COUNT; i++) {
            Pottery pot = layout.at(i);
            if (pot == null) continue;
            var hit = box(i, pot).move(pos).clip(from, to);
            if (hit.isEmpty()) continue;
            double candidate = from.distanceToSqr(hit.get());
            if (candidate < distance) {
                distance = candidate;
                nearest = i;
            }
        }
        return nearest;
    }
}
