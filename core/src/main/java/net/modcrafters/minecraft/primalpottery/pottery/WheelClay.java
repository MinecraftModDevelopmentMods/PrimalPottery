package net.modcrafters.minecraft.primalpottery.pottery;

/** Formation on a kick wheel. A kick supplies 24 ticks and a finished vessel takes 100. */
public final class WheelClay {
    private Pottery start, target;
    private int worked, momentum, angle;
    private Pottery cached;

    public void start(Pottery startingShape, Pottery blueprint) {
        start = startingShape;
        target = Pottery.formed(blueprint);
        worked = 0;
        cached = null;
    }

    public void retarget(Pottery blueprint) {
        Pottery next = Pottery.formed(blueprint);
        if (target != null && target.size() == next.size()) {
            target = next;
            cached = null;
        }
    }

    public void kick() {
        if (worked < 100) momentum = Math.min(momentum, Integer.MAX_VALUE - 24) + 24;
    }

    public boolean tick() {
        if (momentum == 0) return false;
        momentum--;
        angle = (angle + 30) % 360;
        if (target != null) {
            cached = null;
            if (++worked == 100) momentum = 0;
        }
        return true;
    }

    public Pottery shape() {
        if (target != null && cached == null) cached = Pottery.shaped(start, target, worked / 100.0);
        return cached;
    }

    public Pottery take() {
        Pottery current = shape();
        start = target = cached = null;
        worked = 0;
        return current;
    }

    public void restore(Pottery start, Pottery target, int worked, int momentum, int angle) {
        this.start = start != null && target != null && start.size() == target.size() ? start : null;
        this.target = target;
        this.worked = target == null ? 0 : Math.max(0, Math.min(100, worked));
        this.momentum = this.worked == 100 ? 0 : Math.max(0, momentum);
        this.angle = Math.floorMod(angle, 360);
        cached = null;
    }

    public Pottery start() { return start; }
    public Pottery target() { return target; }
    public int worked() { return worked; }
    public int momentum() { return momentum; }
    public int angle() { return angle; }
}
