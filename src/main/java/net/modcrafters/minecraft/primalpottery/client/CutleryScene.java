package net.modcrafters.minecraft.primalpottery.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.modcrafters.minecraft.primalpottery.block.PotteryBlockEntity;
import net.modcrafters.minecraft.primalpottery.block.PotteryBlockEntity.Diner;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;

/** World-space poses are shared by the diner and spectators. Coordinates use the pottery mesh's 32 units per block. */
public final class CutleryScene {
    private static final float IN_HAND_SCALE = 2.5f;
    private static final CutleryScene EMPTY = new CutleryScene();
    private static final Map<PotteryBlockEntity.Diner, Pieces> MEALS = new WeakHashMap<>();

    record Part(Mesh mesh, Vec3 point, float yaw, float pitch, float scale, float roll, int lightOverride) {
        Part(Mesh mesh, Vec3 point, float yaw, float pitch, float scale, float roll) {
            this(mesh, point, yaw, pitch, scale, roll, -1);
        }

        int light(int plateLight) {
            return lightOverride >= 0 ? lightOverride : plateLight;
        }

        Part(Mesh mesh, Vec3 point, float yaw, float pitch, float scale) {
            this(mesh, point, yaw, pitch, scale, 0);
        }

        void position(PoseStack pose) {
            pose.translate(point.x, point.y, point.z);
            //? if >=26.1 {
            pose.rotateDegrees(Axis.YP, yaw);
            pose.rotateDegrees(Axis.XP, pitch);
            if (roll != 0) pose.rotateDegrees(Axis.ZP, roll);
            //?} else {
            /*pose.mulPose(Axis.YP.rotationDegrees(yaw));
            pose.mulPose(Axis.XP.rotationDegrees(pitch));
            if (roll != 0) pose.mulPose(Axis.ZP.rotationDegrees(roll));
            *///?}
            pose.scale(scale, scale, scale);
        }
    }

    final List<Part> parts = new ArrayList<>();
    final List<DiningArm> arms = new ArrayList<>(2);
    private int sliced;

    boolean replacesFood(int slot) {
        return (sliced & (1 << slot)) != 0;
    }

    static CutleryScene extract(PotteryBlockEntity plate, float partialTick) {
        CutleryScene scene = null;
        for (int slot = 0; slot < PotteryBlockEntity.SLOTS; slot++) {
            var diner = plate.diner(slot);
            boolean placed = slot >= PotteryBlockEntity.CORNERS && !plate.cutlery(slot).isEmpty();
            if (!placed && diner == null) continue;
            if (scene == null) scene = new CutleryScene();
            Player eater = diner != null && plate.getLevel().getEntity(diner.playerId()) instanceof Player p ? p : null;
            boolean eating = eater != null && !plate.displayed(slot).isEmpty();
            boolean soup = isSoup(plate.displayed(slot));
            if (placed) {
                scene.setting(slot, eating && diner.fromTable(), soup);
            }
            if (eating) scene.meal(plate, slot, diner, eater, partialTick, soup);
        }
        return scene == null ? EMPTY : scene;
    }

    private void setting(int slot, boolean inUse, boolean soup) {
        var setting = PotteryBlockEntity.setting(slot);
        Vec3 outward = setting.outward();
        Vec3 right = new Vec3(outward.z, 0, -outward.x);
        float yaw = (float) Math.toDegrees(Math.atan2(outward.x, outward.z));
        // Mesh origins are the tips. The handles extend along local +Z, toward the diner.
        Vec3 tipOffset = outward.scale(-3.4);
        Vec3 leftTips = setting.fork().getCenter().scale(32).add(tipOffset);
        Vec3 rightTips = setting.knifeAndSpoon().getCenter().scale(32).add(tipOffset);
        if (!inUse || soup) {
            rest(CutleryModels.FORK, leftTips, yaw);
            rest(CutleryModels.KNIFE, rightTips.add(right.scale(-0.68)), yaw);
        }
        if (!inUse || !soup) rest(CutleryModels.SPOON, rightTips.add(right.scale(0.68)), yaw);
    }

    private void rest(Mesh tool, Vec3 tip, float yaw) {
        parts.add(new Part(tool, new Vec3(tip.x, 0.13, tip.z), yaw, 0, 0.93f));
    }

    public static boolean isSoup(ItemStack food) {
        return food.is(Items.MUSHROOM_STEW) || food.is(Items.RABBIT_STEW) || food.is(Items.BEETROOT_SOUP) || food.is(Items.SUSPICIOUS_STEW);
    }

    private void meal(PotteryBlockEntity plate, int slot, PotteryBlockEntity.Diner diner, Player eater, float partial, boolean soup) {
        Vec3 origin = Vec3.atLowerCornerOf(plate.getBlockPos());
        Vec3 base = plate.servingPosition(slot).subtract(origin).scale(32).add(0, PotteryRenderer.SERVING_CLEARANCE, 0);
        Vec3 mouth = eater.getEyePosition(partial).add(eater.getViewVector(partial).scale(0.65)).add(0, -0.11, 0)
                .subtract(origin).scale(32);
        double yaw = Math.toDegrees(Math.atan2(mouth.x - base.x, mouth.z - base.z));
        double side = diner.left() ? -1 : 1;
        double cycle = diner.cycleAt(plate.getLevel().getGameTime(), partial);
        int bite = (int) cycle;
        int nextBite = Math.min(bite + 1, Diner.BITES - 1);
        boolean lastBite = bite == Diner.BITES - 1;
        // Keep the last piece on the fork at the mouth until the server updates the serving.
        double phase = lastBite ? Math.min(cycle - bite, Diner.SWALLOW_PHASE) : cycle - bite;
        double lift = lift(phase);
        double returning = smooth((phase - 0.81) / 0.19);
        Pieces pieces = soup ? Pieces.EMPTY : MEALS.computeIfAbsent(diner,
                ignored -> new Pieces(plate.displayed(slot), eater, mouth.subtract(base), side));
        Pottery dish = plate.hasLargePot() ? plate.get(0) : plate.get(slot);
        float width = PotteryRenderer.displayWidth(slot, dish);
        Vec3 contact = base.add(pieces.centers[bite].scale(width));
        Vec3 next = base.add(pieces.centers[nextBite].scale(width));
        Vec3 fork = contact.lerp(next, returning).lerp(mouth, lift)
                .add(0, 2.4 * Math.sin(lift * Math.PI) + 1.2 * (1 - smooth(phase / 0.17) + smooth((phase - 0.88) / 0.12)), 0);
        if (!soup && pieces.available) {
            sliced |= 1 << slot;
            for (int i = bite; i < Diner.BITES; i++) {
                if (i == bite && !lastBite && phase >= Diner.SWALLOW_PHASE) continue;
                Vec3 shift = i == bite ? fork.subtract(contact).scale(smooth((phase - 0.32) / 0.1)) : Vec3.ZERO;
                int light = -1;
                if (i == bite && lift > 0) {
                    BlockPos pos = BlockPos.containing(origin.add(contact.add(shift).scale(1.0 / 32)));
                    //? if >=26.1 {
                    light = net.minecraft.util.LightCoordsUtil.getLightCoords(plate.getLevel(), pos);
                    //?} else
                    //light = net.minecraft.client.renderer.LevelRenderer.getLightColor(plate.getLevel(), pos);
                }
                parts.add(new Part(pieces.meshes[i], base.add(shift), 0, 0, width, 0, light));
            }
        }
        held(new Part(soup ? CutleryModels.SPOON : CutleryModels.FORK, fork,
                (float) (yaw + side * (22 + 32 * lift)), (float) (-21 + 25 * lift), IN_HAND_SCALE),
                eater, !diner.left(), origin, partial);
        if (!soup) {
            double sawing = saw(cycle);
            double angle = Math.toRadians(yaw);
            // The fourth portion is already loose after three cuts. Rest the blade beside it.
            Vec3 edge = pieces.available
                    ? base.add(pieces.edges[bite].lerp(pieces.edges[nextBite], returning).scale(width))
                    : base.add(side * 0.55 * Math.cos(angle), 0, -side * 0.55 * Math.sin(angle));
            Vec3 knife = edge.add(sawing * Math.sin(angle), 0.28 + 1.8 * lift,
                    sawing * Math.cos(angle));
            held(new Part(CutleryModels.KNIFE, knife, (float) (yaw - side * 24), -17, IN_HAND_SCALE, 68),
                    eater, diner.left(), origin, partial);
        }
    }

    private void held(Part tool, Player eater, boolean right, Vec3 origin, float partial) {
        parts.add(tool);
        Minecraft client = Minecraft.getInstance();
        if (eater != client.player || client.getCameraEntity() != eater || !client.options.getCameraType().isFirstPerson()
                || eater.isInvisible()) return;
        //? if >=26.1 {
        if (client.gameRenderer.gameRenderState().guiRenderState.isHudHidden) return;
        //?} else
        //if (client.options.hideGui) return;

        // The hand closes just below the handle, leaving the wood visible above the knuckles.
        var gripPose = new PoseStack();
        tool.position(gripPose);
        var grip = gripPose.last().pose().transformPosition(0, 0.25f, 6.55f, new org.joml.Vector3f());
        Vec3 eye = eater.getEyePosition(partial).subtract(origin).scale(32);
        double yaw = Math.toRadians(eater.getViewYRot(partial));
        double side = right ? 1 : -1;
        Vec3 elbow = eye.add(-side * 15 * Math.cos(yaw) + 4 * Math.sin(yaw), -16,
                -side * 15 * Math.sin(yaw) - 4 * Math.cos(yaw));
        arms.add(DiningArm.of(client.player, right, new Vec3(grip.x, grip.y - 1.35, grip.z), elbow));
    }

    private static double lift(double phase) {
        return smooth((phase - 0.42) / 0.31) * (1 - smooth((phase - 0.81) / 0.19));
    }

    private static double saw(double cycle) {
        double stroke = (cycle % 1) / 0.42;
        if (cycle >= Diner.BITES - 1 || stroke >= 1) return 0;
        return Math.sin(stroke * Math.PI * 4) * Math.sin(stroke * Math.PI);
    }

    private static double smooth(double t) {
        t = Math.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** Parallel cuts across the serving, starting on the fork side. Each piece contains a quarter
     * of the visible sprite area, including on narrow, diagonal or partially transparent icons. */
    private static final class Pieces {
        static final Pieces EMPTY = new Pieces();
        final Mesh[] meshes = new Mesh[Diner.BITES];
        final Vec3[] centers = new Vec3[Diner.BITES];
        final Vec3[] edges = new Vec3[Diner.BITES];
        boolean available;

        private Pieces() {
            Arrays.fill(centers, Vec3.ZERO);
            Arrays.fill(edges, Vec3.ZERO);
        }

        Pieces(ItemStack food, Player eater, Vec3 towardDiner, double handSide) {
            this();
            int[] pixels = new int[256];
            if (!ItemIconStamp.readLayers(Minecraft.getInstance(), eater, food, pixels)) return;
            boolean acrossX = Math.abs(towardDiner.z) >= Math.abs(towardDiner.x);
            boolean reverse = handSide * (acrossX ? towardDiner.z : -towardDiner.x) > 0;
            int[] counts = new int[16];
            int total = 0;
            for (int i = 0; i < pixels.length; i++) {
                if ((pixels[i] >>> 24) < 32) continue;
                int axis = acrossX ? 15 - i % 16 : i / 16;
                counts[reverse ? 15 - axis : axis]++;
                total++;
            }
            if (total == 0) return;
            double[] cuts = cutPositions(counts, total);
            for (int bite = 0; bite < Diner.BITES; bite++) {
                meshes[bite] = new Mesh();
                double lo = reverse ? 16 - cuts[bite + 1] : cuts[bite];
                double hi = reverse ? 16 - cuts[bite] : cuts[bite + 1];
                Vec3 sum = Vec3.ZERO;
                double area = 0;
                for (int i = 0; i < pixels.length; i++) {
                    if ((pixels[i] >>> 24) < 32) continue;
                    // FIXED displays a generated item from its back, mirrored across X.
                    int x = 15 - i % 16, z = i / 16;
                    int axis = acrossX ? x : z;
                    double start = Math.max(lo, axis), end = Math.min(hi, axis + 1);
                    if (end <= start) continue;
                    double x0 = unit(acrossX ? start : x), x1 = unit(acrossX ? end : x + 1);
                    double z0 = unit(acrossX ? z : start), z1 = unit(acrossX ? z + 1 : end);
                    box(meshes[bite], x0, 0, z0, x1, 1.0 / 16, z1, pixels[i] & 0xffffff);
                    double weight = end - start;
                    sum = sum.add((x0 + x1) * 0.5 * weight, 0, (z0 + z1) * 0.5 * weight);
                    area += weight;
                }
                Vec3 center = sum.scale(1 / area);
                centers[bite] = center;
                double edge = unit(reverse ? lo : hi);
                edges[bite] = acrossX ? new Vec3(edge, 0, center.z) : new Vec3(center.x, 0, edge);
            }
            available = true;
        }

        private static double unit(double pixel) {
            return pixel / 16 - 0.5;
        }

        private static double[] cutPositions(int[] counts, int total) {
            double[] cuts = new double[Diner.BITES + 1];
            cuts[Diner.BITES] = counts.length;
            int column = 0, before = 0;
            for (int bite = 1; bite < Diner.BITES; bite++) {
                double target = (double) total * bite / Diner.BITES;
                while (before + counts[column] < target) before += counts[column++];
                cuts[bite] = column + (target - before) / counts[column];
            }
            return cuts;
        }
    }

    private static void box(Mesh mesh, double x, double y, double z, double right, double top, double front, int color) {
        int first = mesh.quads().size();
        mesh.box(x, y, z, right, top, front, Mesh.Texture.PIGMENT);
        for (int i = first; i < mesh.quads().size(); i++) {
            Mesh.Quad face = mesh.quads().get(i);
            face.pigment = color;
            // Each texel already carries its sampled color. Keep all four UVs inside the white sprite.
            Arrays.fill(face.u, 8);
            Arrays.fill(face.v, 8);
        }
    }
}
