package net.modcrafters.minecraft.primalpottery.template;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryDisc;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryProfile;
import net.modcrafters.minecraft.primalpottery.pottery.PotteryTemplates;

/** State and coordinates of the template editor, in pixels relative to the background artwork. */
public final class TemplatePanel {
    public interface Canvas extends TemplatePreview.Canvas {
        void fill(int left, int top, int right, int bottom, int color);
    }

    public static final int WIDTH = 248, HEIGHT = 206;
    private static final int CENTER = 67, BASE = 122, CLAY_HEIGHT = 84;
    private final Deque<Pottery> undo = new ArrayDeque<>();
    private Pottery shape;
    private Pottery.Info info;
    private String heightLabel;
    private List<PotteryProfile.Station> outside, cavity;
    private TemplatePreview preview;
    private Pottery heightSource;
    private boolean hollow, turning;
    private int dragButton = -1, lastRow;
    private double lastX, lastY, yaw = 25, tilt = 35;
    private int[] edges;

    public TemplatePanel(Pottery initial) { update(initial); }

    public Pottery shape() { return shape; }
    public Pottery.Info info() { return info; }
    public String heightLabel() { return heightLabel; }
    public boolean hollow() { return hollow; }
    public void hollow(boolean value) { hollow = value; }
    public boolean canUndo() { return !undo.isEmpty(); }
    public boolean canResize(int step) { return step < 0 ? shape.height() > 1 : shape.height() < shape.size().units; }

    private void update(Pottery pottery) {
        shape = pottery;
        info = pottery.classify();
        heightLabel = java.text.NumberFormat.getNumberInstance().format(pottery.height());
        outside = PotteryProfile.profile(shape.discs(), false);
        cavity = PotteryProfile.profile(shape.discs(), true);
        preview = new TemplatePreview(pottery);
        edges = new int[shape.discs().size() + 1];
        edges[edges.length - 1] = BASE;
        double height = 0;
        for (int i = edges.length - 2; i >= 0; i--) {
            height += shape.discs().get(i).height();
            edges[i] = BASE - (int) Math.round(height * scale());
        }
    }

    private double scale() { return (double) CLAY_HEIGHT / shape.size().units; }

    private void remember() {
        if (undo.size() == 32) undo.removeLast();
        undo.push(shape);
    }

    public void undo() {
        if (canUndo()) {
            heightSource = null;
            update(undo.pop());
        }
    }

    public void resize(int step) {
        if (!canResize(step)) return;
        remember();
        if (heightSource == null) heightSource = shape;
        int target = step < 0 ? (int) Math.ceil(shape.height()) - 1 : (int) Math.floor(shape.height()) + 1;
        update(target == heightSource.height() ? heightSource : heightSource.withHeight(target));
    }

    public boolean begin(double x, double y, int button) {
        if (dragButton != -1 || (button != 0 && button != 1)) return false;
        turning = button == 0 && x >= 135 && x < 239 && y >= 22 && y < 134;
        if (!turning) {
            lastRow = rowAt(y);
            if (lastRow < 0 || Math.abs(x - CENTER) > CLAY_HEIGHT / 2 + 1) return false;
            remember();
        }
        dragButton = button;
        lastX = x;
        lastY = y;
        return drag(x, y, button);
    }

    public boolean drag(double x, double y, int button) {
        if (button != dragButton || button < 0) return false;
        if (turning) {
            yaw += (x - lastX) * 2;
            tilt = Math.max(10, Math.min(75, tilt + y - lastY));
        } else {
            int row = rowAt(y);
            if (row < 0) return true;
            sculpt(row, x, y);
            lastRow = row;
        }
        lastX = x;
        lastY = y;
        return true;
    }

    public void release() {
        dragButton = -1;
        turning = false;
    }

    private int rowAt(double y) {
        for (int i = 0; i < edges.length - 1; i++) if (y >= edges[i] && y < edges[i + 1]) return i;
        return -1;
    }

    private void sculpt(int row, double x, double y) {
        List<PotteryDisc> rings = new ArrayList<>(shape.discs());
        int step = row >= lastRow ? 1 : -1;
        int first = row == lastRow ? row : lastRow + step;
        boolean inside = hollow || dragButton == 1;
        for (int i = first; i != row + step; i += step) {
            double midY = (edges[i] + edges[i + 1]) * 0.5;
            double strokeX = i == row ? x : lastX + (x - lastX) * (midY - lastY) / (y - lastY);
            double radius = Math.min(shape.size().radius(), Math.abs(strokeX - CENTER) / scale());
            PotteryDisc old = rings.get(i);
            double outer = inside ? old.radius() : Math.max(1, radius);
            rings.set(i, new PotteryDisc(old.height(), outer, Math.min(outer, inside ? radius : old.innerRadius())));
        }
        Pottery edited = PotteryTemplates.stamp(shape.size(), rings);
        if (edited != null && !edited.discs().equals(shape.discs())) {
            heightSource = null;
            update(edited);
        }
    }

    public void draw(Canvas canvas, int left, int top) {
        for (int py = edges[0]; py < BASE; py++) {
            double h = (BASE - py - 0.5) / scale();
            int r = (int) Math.round(PotteryProfile.sample(outside, h) * scale());
            int cx = left + CENTER, y = top + py;
            canvas.fill(cx - r, y, cx + r, y + 1, 0xff955d49);
            canvas.fill(cx - r * 3 / 4, y, cx + r / 2, y + 1, 0xffc48564);
            canvas.fill(cx - r / 3, y, cx + r / 5, y + 1, 0xffd79773);
            if ((hollow || dragButton == 1 || py == edges[0]) && !cavity.isEmpty()) {
                int hole = (int) Math.round(PotteryProfile.sample(cavity, h) * scale());
                canvas.fill(cx - hole, y, cx + hole, y + 1, 0xff684537);
            }
        }
        preview.draw(canvas, left + 187, top + 78, yaw, tilt);
    }

    public String hint(double x, double y) {
        if (turning || x >= 135 && x < 239 && y >= 22 && y < 134) return "turn_hint";
        return hollow || dragButton == 1 ? "hollow_hint" : "shape_hint";
    }
}
