package potterycheck;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

final class FrameReport {
    static final boolean UNCAPPED = Boolean.getBoolean("potterycheck.uncapped");
    private final List<Long> frames = new ArrayList<>();
    private long elapsed;

    void sample(long nanos) {
        frames.add(nanos);
        elapsed += nanos;
    }

    String summary(String renderer) {
        Collections.sort(frames);
        return String.format(Locale.ROOT, "%s; 200 checkerboard pots, %d frames, %.1f average FPS, p50 %.3f ms, p95 %.3f ms (%s)",
                renderer, frames.size(), frames.size() * 1e9 / elapsed, frames.get(frames.size() / 2) / 1e6,
                frames.get(frames.size() * 95 / 100) / 1e6, UNCAPPED ? "unlimited, VSync off" : "30 FPS cap");
    }
}
