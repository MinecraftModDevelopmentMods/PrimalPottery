package net.modcrafters.minecraft.primalpottery.pottery;

import java.util.ArrayList;
import java.util.List;

/** The pottery payload inside an item or block entity. Each game supplies its native tag operations. */
public abstract class PotteryCodec<T, L> {
    protected abstract T compound();
    protected abstract L list();
    protected abstract L discs(T tag);
    protected abstract int size(L list);
    protected abstract T at(L list, int index);
    protected abstract void append(L list, T tag);
    protected abstract void writeDiscs(T tag, L discs);
    protected abstract void number(T tag, String key, double value);
    protected abstract double number(T tag, String key);
    protected abstract void flag(T tag, String key);
    protected abstract boolean flagged(T tag, String key);
    protected abstract void text(T tag, String key, String value);
    protected abstract String text(T tag, String key);

    public final T encode(Pottery pot) {
        T tag = compound();
        L rings = list();
        for (PotteryDisc ring : pot.discs()) {
            T disc = compound();
            number(disc, "height", ring.height());
            number(disc, "radius", ring.radius());
            number(disc, "inner", ring.innerRadius());
            append(rings, disc);
        }
        writeDiscs(tag, rings);
        if (!FacePaint.EMPTY.equals(pot.paint())) text(tag, "paint", pot.paint().pixels());
        if (pot.size() == Pottery.Size.LARGE) flag(tag, "large");
        if (pot.isPlatter()) flag(tag, "platter");
        return tag;
    }

    /** Returns null for a malformed or absent profile so each caller can choose its fallback. */
    public final Pottery decode(T tag) {
        Pottery.Size size = flagged(tag, "large") ? Pottery.Size.LARGE : Pottery.Size.SMALL;
        L rings = discs(tag);
        int count = size(rings);
        if (count > Pottery.MAX_DISCS) return null;
        List<PotteryDisc> result = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            T disc = at(rings, i);
            double radius = number(disc, "radius");
            double inner = number(disc, "inner");
            // Early editors could save a zero-width wall with crossed brushes.
            if (inner > radius && inner <= size.radius()) inner = radius;
            result.add(new PotteryDisc(number(disc, "height"), radius, inner));
        }
        if (!Pottery.validProfile(size, result)) return null;
        return new Pottery(size, result, FacePaint.read(text(tag, "paint")), flagged(tag, "platter"));
    }
}
