package potterycheck;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Locale;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL33;

/** Asynchronous GPU timestamps bracket opaque terrain, including both cutout layers. */
@Mod.EventBusSubscriber(modid = "primalpottery", value = Dist.CLIENT)
public final class TerrainTiming {
    private record Sample(int begin, int end) {}
    private static final ArrayDeque<Sample> pending = new ArrayDeque<>();
    private static final ArrayList<Double> gpuMs = new ArrayList<>();
    private static final ArrayList<Double> cpuMs = new ArrayList<>();
    private static long cpuStart;
    private static int begin;
    static boolean measuring;

    @SubscribeEvent public static void stage(RenderLevelStageEvent event) {
        if (!measuring) return;
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            collect();
            begin = GL15.glGenQueries();
            GL33.glQueryCounter(begin, GL33.GL_TIMESTAMP);
            cpuStart = System.nanoTime();
        }
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS && begin != 0) {
            int end = GL15.glGenQueries();
            GL33.glQueryCounter(end, GL33.GL_TIMESTAMP);
            pending.addLast(new Sample(begin, end));
            cpuMs.add((System.nanoTime() - cpuStart) / 1e6);
            begin = 0;
        }
    }

    private static void collect() {
        while (!pending.isEmpty() && GL15.glGetQueryObjecti(pending.peek().end(), GL15.GL_QUERY_RESULT_AVAILABLE) != 0) {
            Sample sample = pending.remove();
            long elapsed = GL33.glGetQueryObjecti64(sample.end(), GL15.GL_QUERY_RESULT)
                    - GL33.glGetQueryObjecti64(sample.begin(), GL15.GL_QUERY_RESULT);
            gpuMs.add(elapsed / 1e6);
            GL15.glDeleteQueries(sample.begin());
            GL15.glDeleteQueries(sample.end());
        }
    }

    static String report() {
        measuring = false;
        collect();
        if (gpuMs.isEmpty()) throw new IllegalStateException("No terrain GPU timings collected");
        Collections.sort(gpuMs);
        Collections.sort(cpuMs);
        return String.format(Locale.ROOT, "%s; terrain GPU p50 %.3f ms, p95 %.3f ms (%d samples); terrain CPU submit p50 %.3f ms",
                GL11.glGetString(GL11.GL_RENDERER), gpuMs.get(gpuMs.size() / 2), gpuMs.get(gpuMs.size() * 95 / 100),
                gpuMs.size(), cpuMs.get(cpuMs.size() / 2));
    }
}
