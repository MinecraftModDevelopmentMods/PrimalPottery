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
        Key(Pottery pot) { discs = pot.discs(); paint = pot.paint(); }
        @Override public int hashCode() { return discs.hashCode() * 31 + paint.hashCode(); }
        @Override public boolean equals(Object obj) {
            if (!(obj instanceof Key)) return false;
            Key other = (Key) obj;
            return discs.equals(other.discs) && paint.equals(other.paint);
        }
    }

    public synchronized List<Q> model(Pottery pot) {
        Key key = new Key(pot);
        List<Q> cached = models.get(key);
        if (cached != null) return cached;
        List<Q> faces = new ArrayList<>();
        new PaintedVessel(pot, (a, b, c, d, ink) -> faces.add(bake(a, b, c, d, ink)), paintTile(pot.paint()));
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

    protected abstract Q bake(PaintedVessel.Vertex a, PaintedVessel.Vertex b, PaintedVessel.Vertex c,
                              PaintedVessel.Vertex d, int pigment);
}
