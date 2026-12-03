package net.modcrafters.minecraft.primalpottery.pottery;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** One cache per atlas bake. Chunk builders and the inventory can share an immutable list of native faces. */
public abstract class BakedVessels<Q> {
    private static final int MAX_QUADS = 32768;
    private final Map<Key, List<Q>> models = new LinkedHashMap<>(16, .75F, true);
    private int quads;

    private static final class Key {
        final List<PotteryDisc> discs;
        final FacePaint paint;
        final int slot, tint;
        final boolean plate;
        final Pottery.Size size;
        Key(Pottery pot, int slot, int tint) { plate = pot.isPlate(); size = pot.size(); this.tint = tint; discs = pot.discs(); paint = pot.paint(); this.slot = slot; }
        @Override public int hashCode() { return (((discs.hashCode() * 31 + paint.hashCode()) * 31 + slot) * 31 + tint) * 31 + size.ordinal() * 2 + (plate ? 1 : 0); }
        @Override public boolean equals(Object obj) {
            if (!(obj instanceof Key)) return false;
            Key other = (Key) obj;
            return size == other.size && plate == other.plate && tint == other.tint && slot == other.slot && discs.equals(other.discs) && paint.equals(other.paint);
        }
    }

    public List<Q> model(Pottery pot) { return model(pot, -1); }

    public List<Q> model(Pottery pot, int tint) { return model(pot, PotteryLayout.CENTER, tint); }

    public List<Q> placed(PotteryLayout layout) {
        int first = layout.first();
        if (first < 0) return Collections.emptyList();
        if (layout.count() == 1) return model(layout.at(first), first, layout.tint(first));
        List<Q> faces = new ArrayList<>();
        for (int i = first; i < PotteryLayout.COUNT; i++) {
            if (layout.at(i) != null) faces.addAll(model(layout.at(i), i, layout.tint(i)));
        }
        return faces;
    }

    public synchronized List<Q> model(Pottery pot, int slot, int tint) {
        // Large vessels are centered just like an inventory model.
        if (pot.size() == Pottery.Size.LARGE) slot = PotteryLayout.CENTER;
        Key key = new Key(pot, slot, tint);
        List<Q> cached = models.get(key);
        if (cached != null) return cached;
        List<Q> faces = new ArrayList<>();
        PaintedVessel.Faces sink = (a, b, c, d, ink) -> faces.add(bake(a, b, c, d, ink, tint));
        if (slot != PotteryLayout.CENTER) {
            double x = PotteryLayout.centerX(slot, pot), z = PotteryLayout.centerZ(slot, pot);
            double scale = PotteryLayout.scale(slot, pot);
            PaintedVessel.Faces centered = sink;
            sink = (a, b, c, d, ink) -> centered.quad(a.placed(x, z, scale), b.placed(x, z, scale),
                    c.placed(x, z, scale), d.placed(x, z, scale), ink);
        }
        new PaintedVessel(pot, sink, paintTile(pot.paint()));
        List<Q> model = Collections.unmodifiableList(faces);
        if (model.size() > MAX_QUADS) return model;
        Iterator<List<Q>> oldest = models.values().iterator();
        int weight = Math.max(1, model.size());
        while (quads + weight > MAX_QUADS && oldest.hasNext()) {
            quads -= Math.max(1, oldest.next().size());
            oldest.remove();
        }
        quads += weight;
        models.put(key, model);
        return model;
    }

    protected PaintedVessel.PaintTile paintTile(FacePaint paint) { return null; }

    protected Q bake(PaintedVessel.Vertex a, PaintedVessel.Vertex b, PaintedVessel.Vertex c,
                     PaintedVessel.Vertex d, int pigment, int tint) { return bake(a, b, c, d, pigment); }

    protected abstract Q bake(PaintedVessel.Vertex a, PaintedVessel.Vertex b, PaintedVessel.Vertex c,
                              PaintedVessel.Vertex d, int pigment);
}
