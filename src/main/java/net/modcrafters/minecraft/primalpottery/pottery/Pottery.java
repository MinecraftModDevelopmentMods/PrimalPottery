package net.modcrafters.minecraft.primalpottery.pottery;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import org.jspecify.annotations.Nullable;

public final class Pottery {
    public static final int TEMPLATE_WALL = 2;
    public static final int MAX_DISCS = 64;
    private static final double MIN_PLATE_RADIUS = Size.SMALL.radius() * 0.8;
    public enum Size {
        SMALL(16, 1000, 16), LARGE(32, 4000, 4);

        public final int units;

        public final int maxVolume;
        public final int emptyStackLimit;

        Size(int units, int maxVolume, int emptyStackLimit) {
            this.maxVolume = maxVolume;
            this.units = units;
            this.emptyStackLimit = emptyStackLimit;
        }

        int capacity(double hollow) {
            double largestHollow = cavityArea(this.radius() - TEMPLATE_WALL) * (this.units - 1);
            if (hollow >= largestHollow - 8 * Math.ulp(largestHollow)) {
                return this.maxVolume;
            }
            return (int) Math.clamp(Math.round(this.maxVolume * hollow / largestHollow), 1, this.maxVolume - 1);
        }

        public int radius() {
            return this.units / 2;
        }
    }

    private final Size size;
    /** Radius of the clay blank a wheel shapes from when no profile is put back on. */
    public static final double BLANK_RADIUS = 4;
    // The clay mesh uses regular octagons whose vertices lie on the disc radius.
    private static final double CAVITY_AREA_FACTOR = 2 * Math.sqrt(2);
    private final List<PotteryDisc> discs;
    private final FacePaint paint;
    private final boolean plate;
    private final double height;
    private final double widestRadius;

    public Pottery(List<PotteryDisc> discs) {
        this(Size.SMALL, discs);
    }

    public Pottery(Size size, List<PotteryDisc> discs) {
        this(size, discs, FacePaint.EMPTY);
    }

    public Pottery(Size size, List<PotteryDisc> discs, FacePaint paint) {
        this(size, discs, paint, true);
    }

    public Pottery(Size size, List<PotteryDisc> discs, FacePaint paint, boolean allowPlatter) {
        this.size = size;
        this.discs = List.copyOf(discs);
        this.paint = paint;
        this.height = this.discs.stream().mapToDouble(PotteryDisc::height).sum();
        this.widestRadius = this.discs.stream().mapToDouble(PotteryDisc::radius).max().orElse(0);
        this.plate = (size == Size.SMALL || allowPlatter) && hasPlateShape() && widestRadius() >= size.radius() * 0.8;
    }

    public Pottery withPaint(FacePaint paint) {
        return new Pottery(size, discs, paint, isPlatter());
    }

    public FacePaint paint() {
        return this.paint;
    }

    public Size size() {
        return this.size;
    }

    public static boolean validProfile(List<PotteryDisc> discs) {
        return validProfile(Size.SMALL, discs);
    }

    public static boolean validProfile(Size size, List<PotteryDisc> discs) {
        if (discs.isEmpty() || discs.size() > MAX_DISCS) {
            return false;
        }
        double height = 0;
        for (PotteryDisc disc : discs) {
            if (!(disc.height() > 0 && disc.radius() >= 0 && disc.radius() <= size.radius()
                    && disc.innerRadius() >= 0 && disc.innerRadius() <= disc.radius())) {
                return false;
            }
            height += disc.height();
        }
        return height <= size.units;
    }

    /** Keep two template units of side wall and a unit of overlap past a narrow shoulder. */
    public static void sealTemplate(List<PotteryDisc> rings) {
        for (int i = 0; i < rings.size(); i++) {
            PotteryDisc disc = rings.get(i);
            double outer = Math.max(1, disc.radius());
            double limit = i == rings.size() - 1 ? 0 : outer - TEMPLATE_WALL;
            for (int direction : new int[] {-1, 1}) {
                double distance = 0;
                for (int j = i + direction; j >= 0 && j < rings.size() && distance < 2; j += direction) {
                    PotteryDisc neighbor = rings.get(j);
                    limit = Math.min(limit, Math.max(1, neighbor.radius()) - 1);
                    distance += neighbor.height();
                }
            }
            double inner = Math.max(0, Math.min(disc.innerRadius(), limit));
            if (outer != disc.radius() || inner != disc.innerRadius()) {
                rings.set(i, new PotteryDisc(disc.height(), outer, inner));
            }
        }
    }

    public List<PotteryDisc> discs() {
        return this.discs;
    }

    public String cacheKey() {
        StringBuilder key = new StringBuilder("pot");
        for (PotteryDisc disc : this.discs) {
            key.append("::").append(disc.radius()).append(':').append(disc.height());
        }
        return key.toString();
    }

    /** Includes both single-serving plates and large serving platters. */
    public boolean isPlate() {
        return plate;
    }

    public boolean isPlatter() {
        return plate && size == Size.LARGE;
    }

    public double widestRadius() {
        return widestRadius;
    }

    private boolean hasPlateShape() {
        if (height() > size.units * 3.0 / 16 || !validProfile(size, discs)) return false;
        for (PotteryDisc disc : discs) {
            if (disc.radius() - disc.innerRadius() < 0.5) return false;
        }
        return discs.getLast().innerRadius() == 0;
    }

    /** Edge slots identify plates in saves from before the minimum radius. */
    public Pottery fitSavedPlate() {
        if (size != Size.SMALL || !hasPlateShape() || widestRadius() >= MIN_PLATE_RADIUS) return this;
        double width = widestRadius();
        return new Pottery(size, discs.stream().map(d -> new PotteryDisc(d.height(),
                d.radius() / width * MIN_PLATE_RADIUS, d.innerRadius() / width * MIN_PLATE_RADIUS)).toList(), paint);
    }

    public int paintColumns() {
        return isPlate() ? 4 : FacePaint.SIDE;
    }

    public Info classify() {
        int rim = -1;
        double maxRadius = 0;
        for (int index = 0; index < this.discs.size(); index++) {
            PotteryDisc disc = this.discs.get(index);
            if (!Double.isFinite(disc.height()) || !Double.isFinite(disc.radius()) || !Double.isFinite(disc.innerRadius())
                    || disc.height() <= 0 || disc.radius() < 0 || disc.innerRadius() < 0) {
                return new Info(PotteryType.LUMP, 0);
            }
            if (disc.radius() == 0 && disc.innerRadius() == 0) {
                continue;
            }
            if (disc.radius() - disc.innerRadius() < 0.5) {
                return new Info(PotteryType.LUMP_THIN, 0);
            }
            if (rim < 0) {
                rim = index;
            }
            maxRadius = Math.max(maxRadius, disc.radius());
        }
        if (isPlate()) return new Info(isPlatter() ? PotteryType.PLATTER : PotteryType.PLATE, 0);
        if (rim < 0 || this.discs.get(rim).innerRadius() == 0) {
            return new Info(PotteryType.LUMP, 0);
        }

        double openingRadius = this.discs.get(rim).innerRadius();
        for (int index = rim; index < this.discs.size(); index++) {
            PotteryDisc disc = this.discs.get(index);
            double inner = disc.innerRadius();
            if (inner == 0) {
                if (disc.radius() == 0) {
                    break;
                }
                PotteryType type = vesselType(openingRadius, maxRadius);
                double hollow = PotteryProfile.volume(PotteryProfile.cavity(this.discs));
                return new Info(type, this.size.capacity(hollow));
            }
        }
        return new Info(PotteryType.LUMP_NO_BOTTOM, 0);
    }

    public static double cavityArea(double innerRadius) {
        return CAVITY_AREA_FACTOR * innerRadius * innerRadius;
    }

    /** One block pixel in the placed mesh, which uses 32 units per block. */
    public static final double PIXEL = 2;

    /**
     * Where a lid is drawn. {@code top} is the pot's top, {@code layer} is the top disc's height,
     * and {@code radius} is the fitted plate radius. The lid is not stored on the profile.
     */
    public record Cover(double top, double layer, double radius) {
    }

    /** The rim a lid can cover, or null when the profile has no open mouth. */
    public @Nullable Cover cover() {
        if (isPlate()) return null;
        int rim = this.rimIndex();
        if (rim < 0) {
            return null;
        }
        double top = 0;
        for (PotteryDisc disc : this.discs) {
            top += disc.height();
        }
        PotteryDisc disc = this.discs.get(rim);
        double radius = this.size == Size.LARGE ? disc.radius() : disc.innerRadius() + PIXEL / 2.0;
        return new Cover(top, disc.height(), radius);
    }

    /**
     * The lid plate: one pixel thick, and fitted to the rim. Null when {@link #cover()} is null.
     */
    public @Nullable PotteryDisc lidDisc() {
        Cover cover = this.cover();
        if (cover == null) {
            return null;
        }
        return new PotteryDisc(PIXEL, cover.radius(), 0);
    }

    /** The saved discs. A lid is drawn from {@link #cover()} and is not another profile disc. */
    public List<PotteryDisc> drawDiscs(boolean closed) {
        return this.discs();
    }

    private int rimIndex() {
        for (int index = 0; index < this.discs.size(); index++) {
            PotteryDisc disc = this.discs.get(index);
            if (!Double.isFinite(disc.height()) || !Double.isFinite(disc.radius()) || !Double.isFinite(disc.innerRadius())
                    || disc.height() <= 0 || disc.radius() < 0 || disc.innerRadius() < 0) {
                return -1;
            }
            if (disc.radius() == 0 && disc.innerRadius() == 0) {
                continue;
            }
            if (disc.radius() - disc.innerRadius() < 0.5 || disc.innerRadius() <= 0) {
                return -1;
            }
            return index;
        }
        return -1;
    }

    private static PotteryType vesselType(double openingRadius, double maxRadius) {
        if (openingRadius > 0.9 * maxRadius) {
            return PotteryType.POT;
        }
        if (openingRadius < 0.5 * maxRadius) {
            return PotteryType.JUG;
        }
        return PotteryType.JAR;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        for (PotteryDisc disc : this.discs) {
            CompoundTag discTag = new CompoundTag();
            discTag.putDouble("height", disc.height());
            discTag.putDouble("radius", disc.radius());
            discTag.putDouble("inner", disc.innerRadius());
            list.add(discTag);
        }
        tag.put("discs", list);
        if (!FacePaint.EMPTY.equals(this.paint)) {
            tag.putString("paint", this.paint.pixels());
        }
        if (this.size == Size.LARGE) {
            tag.putBoolean("large", true);
            if (isPlatter()) tag.putBoolean("platter", true);
        }
        return tag;
    }

    public static Pottery load(CompoundTag tag) {
        Pottery loaded = readProfile(tag);
        return loaded == null ? display() : loaded;
    }

    public static @Nullable Pottery readProfile(CompoundTag tag) {
        Size size = Nbt.getBoolean(tag, "large") ? Size.LARGE : Size.SMALL;
        List<PotteryDisc> discs = new ArrayList<>();
        ListTag list = Nbt.list(tag, "discs");
        if (list.size() > MAX_DISCS) {
            return null;
        }
        for (int index = 0; index < list.size(); index++) {
            CompoundTag discTag = Nbt.compoundAt(list, index);
            double radius = Nbt.getDouble(discTag, "radius");
            double inner = Nbt.getDouble(discTag, "inner");
            // Older editors allowed the inner brush to cross the outer edge, producing a zero-width wall.
            if (inner > radius && inner <= size.radius()) {
                inner = radius;
            }
            discs.add(new PotteryDisc(Nbt.getDouble(discTag, "height"), radius, inner));
        }
        String paint = Nbt.getString(tag, "paint");
        // Wide, shallow large vessels made before platters retain their capacity and fitted lid.
        return validProfile(size, discs) ? new Pottery(size, discs, FacePaint.read(paint),
                Nbt.getBoolean(tag, "platter")) : null;
    }

    /** The pot a wheel forms: the installed template, or the plain vase when none is installed. */
    public static Pottery formed(Pottery template) {
        return template == null ? wheelShape() : template;
    }

    /**
     * The only lerp from a blank or a returned profile toward {@code target}.
     * Progress at least 1 returns {@code target}. Below 0 is 0.
     * The result keeps the target's disc count and heights.
     */
    public static Pottery shaped(@Nullable Pottery start, Pottery target, double progress) {
        if (progress >= 1) {
            return target;
        }
        if (progress < 0) {
            progress = 0;
        }
        double targetHeight = target.height();
        double startHeight = start == null ? 0 : start.height();
        List<PotteryDisc> formed = new ArrayList<>();
        double above = 0;
        for (PotteryDisc disc : target.discs) {
            double sampleRadius = BLANK_RADIUS;
            double sampleInner = 0;
            if (start != null) {
                double fraction = targetHeight == 0 ? 0 : (above + disc.height() / 2.0) / targetHeight;
                PotteryDisc sample = sample(start, fraction * startHeight, startHeight);
                sampleRadius = sample.radius();
                sampleInner = sample.innerRadius();
            }
            double radius = sampleRadius + (disc.radius() - sampleRadius) * progress;
            double inner = sampleInner + (disc.innerRadius() - sampleInner) * progress;
            radius = Math.min(target.size.radius(), Math.max(0, radius));
            inner = Math.min(radius, Math.max(0, inner));
            formed.add(new PotteryDisc(disc.height(), radius, inner));
            above += disc.height();
        }
        return new Pottery(target.size, formed);
    }

    public double height() {
        return height;
    }

    /** Resample the silhouette into editable unit rings, keeping the lip and foot at the ends. */
    public Pottery withHeight(int height) {
        int rows = Math.clamp(height, 1, this.size.units);
        double originalHeight = this.height();
        List<PotteryDisc> rings = new ArrayList<>(rows);
        for (int i = 0; i < rows; i++) {
            double y = rows == 1 ? originalHeight : originalHeight * i / (rows - 1);
            PotteryDisc source = sample(this, y, originalHeight);
            rings.add(new PotteryDisc(1, source.radius(), source.innerRadius()));
        }
        sealTemplate(rings);
        return new Pottery(this.size, rings);
    }

    /** Walks from the top. A point on a disc's end is the next disc. The total height keeps the last disc. */
    private static PotteryDisc sample(Pottery start, double point, double total) {
        List<PotteryDisc> discs = start.discs;
        if (point >= total) {
            return discs.get(discs.size() - 1);
        }
        double walked = 0;
        for (int index = 0; index < discs.size(); index++) {
            PotteryDisc disc = discs.get(index);
            double end = walked + disc.height();
            if (point < end || index == discs.size() - 1) {
                return disc;
            }
            walked = end;
        }
        return discs.get(discs.size() - 1);
    }

    /**
     * The small jug from the template: a foot, a round belly, a neck, and an open lip.
     * Discs run from the lip down to the foot.
     */
    public static Pottery jug() {
        return new Pottery(List.of(
                new PotteryDisc(1.0, 3.4, 2.2),
                new PotteryDisc(1.5, 2.6, 1.6),
                new PotteryDisc(2.0, 4.2, 3.0),
                new PotteryDisc(2.5, 5.5, 4.0),
                new PotteryDisc(2.5, 4.6, 3.4),
                new PotteryDisc(1.5, 2.8, 0)
        ));
    }

    public static Pottery wheelShape() {
        return jug();
    }

    public static Pottery display() {
        return jug();
    }

    public record Info(PotteryType type, int volume) {
    }
}
