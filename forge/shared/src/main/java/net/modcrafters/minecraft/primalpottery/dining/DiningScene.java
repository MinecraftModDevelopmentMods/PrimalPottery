package net.modcrafters.minecraft.primalpottery.dining;

import java.util.Map;
import java.util.WeakHashMap;
import net.modcrafters.minecraft.primalpottery.pottery.PlatterSegments;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryLayout;

/** All animation runs off the server start tick. Units are 32nds of a block in the native renderers. */
public abstract class DiningScene<S> {
    private static final Map<Diner, ServingPieces> PIECES = new WeakHashMap<>();
    protected abstract boolean empty(S stack);
    protected abstract boolean soup(S food);
    protected abstract Point mouth(int player);
    protected abstract int[] pixels(S item);
    protected abstract void item(S stack, Point at, double width);
    protected abstract void mesh(DiningMesh mesh, boolean food, Point at, double yaw, double pitch, double roll, double scale);
    protected abstract void arm(int player, boolean right, Point grip);

    public void draw(PotteryLayout layout, ServingInventory<S> table, double time) {
        Pottery large = layout.at(0);
        boolean platter = large != null && large.isPlatter();
        for (int slot = 0; slot < PotteryLayout.COUNT; slot++) {
            Pottery dish = platter && slot < PlatterSegments.COUNT ? large : layout.at(slot);
            if (dish == null || !dish.isPlate()) continue;
            S food = table.serving(slot);
            Diner diner = table.diner(slot);
            if (diner != null && time - diner.start > diner.duration + 3) diner = null;
            boolean stew = !empty(food) && soup(food);
            if (TableSetting.edge(slot) && !empty(table.utensil(slot))) {
                setting(slot, diner != null && diner.fromTable, stew);
            }
            if (empty(food)) continue;
            Point base = new Point(TableSetting.servingX(dish, slot) * 32, dish.height() + .06, TableSetting.servingZ(dish, slot) * 32);
            double width = TableSetting.foodWidth(dish, slot) * 32;
            Point mouth = diner == null ? null : mouth(diner.player);
            if (mouth != null && meal(diner, time, base, mouth, width, food, stew)) continue;
            item(food, base.add(0, width / 32, 0), width);
        }
    }

    private void setting(int slot, boolean inUse, boolean soup) {
        int dx = TableSetting.dx(slot), dz = TableSetting.dz(slot);
        Point fork = new Point(TableSetting.utensilX(slot, true) * 32 - 3.4 * dx, .13, TableSetting.utensilZ(slot, true) * 32 - 3.4 * dz);
        Point right = new Point(TableSetting.utensilX(slot, false) * 32 - 3.4 * dx, .13, TableSetting.utensilZ(slot, false) * 32 - 3.4 * dz);
        double yaw = Math.toDegrees(Math.atan2(dx, dz));
        if (!inUse || soup) {
            mesh(CutleryModels.FORK, false, fork, yaw, 0, 0, .93);
            mesh(CutleryModels.KNIFE, false, right.add(-.68 * dz, 0, .68 * dx), yaw, 0, 0, .93);
        }
        if (!inUse || !soup) mesh(CutleryModels.SPOON, false, right.add(.68 * dz, 0, -.68 * dx), yaw, 0, 0, .93);
    }

    private boolean meal(Diner diner, double time, Point base, Point mouth, double width, S food, boolean soup) {
        double cycle = diner.cycle(time);
        double lift = diner.lift(time);
        if (!diner.cutlery) {
            Point raised = base.lerp(mouth, .35 + .62 * Math.abs(Math.sin(cycle * Math.PI)));
            item(food, raised, width);
            arm(diner.player, !diner.left, raised);
            return true;
        }
        int bite = (int) cycle, next = Math.min(3, bite + 1);
        double phase = bite == 3 ? Math.min(.79, cycle - bite) : cycle - bite;
        double returning = smooth((phase - .81) / .19);
        double yaw = Math.toDegrees(Math.atan2(mouth.x - base.x, mouth.z - base.z));
        double side = diner.left ? -1 : 1;
        ServingPieces pieces = soup ? ServingPieces.EMPTY : PIECES.computeIfAbsent(diner,
                d -> new ServingPieces(pixels(food), mouth.subtract(base), side));
        Point contact = base.add(pieces.centers[bite].scale(width));
        Point fork = contact.lerp(base.add(pieces.centers[next].scale(width)), returning).lerp(mouth, lift)
                .add(0, 2.4 * Math.sin(lift * Math.PI) + 1.2 * (1 - smooth(phase / .17) + smooth((phase - .88) / .12)), 0);
        if (pieces.available) {
            for (int i = bite; i < 4; i++) {
                if (i == bite && bite != 3 && phase >= .79) continue;
                Point shift = i == bite ? fork.subtract(contact).scale(smooth((phase - .32) / .1)) : Point.ZERO;
                mesh(pieces.meshes[i], true, base.add(shift), 0, 0, 0, width);
            }
        }
        held(soup ? CutleryModels.SPOON : CutleryModels.FORK, diner, !diner.left, fork, yaw + side * (22 + 32 * lift), -21 + 25 * lift, 0);
        if (!soup) {
            double stroke = phase / .42;
            double saw = bite < 3 && stroke < 1 ? Math.sin(stroke * Math.PI * 4) * Math.sin(stroke * Math.PI) : 0;
            double radians = Math.toRadians(yaw);
            Point edge = pieces.available ? base.add(pieces.edges[bite].lerp(pieces.edges[next], returning).scale(width))
                    : base.add(side * .55 * Math.cos(radians), 0, -side * .55 * Math.sin(radians));
            Point knife = edge.add(saw * Math.sin(radians), .28 + 1.8 * lift, saw * Math.cos(radians));
            held(CutleryModels.KNIFE, diner, diner.left, knife, yaw - side * 24, -17, 68);
        }
        return pieces.available;
    }

    private void held(DiningMesh tool, Diner diner, boolean right, Point tip, double yaw, double pitch, double roll) {
        mesh(tool, false, tip, yaw, pitch, roll, 2.5);
        // Rotate the grip point with exactly the same Z-X-Y rotations used to submit the mesh.
        double a = Math.toRadians(yaw), b = Math.toRadians(pitch), c = Math.toRadians(roll);
        double x = -.25 * Math.sin(c), y = .25 * Math.cos(c), z = 6.55;
        double gy = y * Math.cos(b) - z * Math.sin(b), gz = z * Math.cos(b) + y * Math.sin(b);
        arm(diner.player, right, tip.add(2.5 * (x * Math.cos(a) + gz * Math.sin(a)),
                2.5 * gy - 1.35, 2.5 * (gz * Math.cos(a) - x * Math.sin(a))));
    }
    private static double smooth(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }
}
