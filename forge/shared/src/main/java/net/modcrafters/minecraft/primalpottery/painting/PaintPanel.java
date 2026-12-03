package net.modcrafters.minecraft.primalpottery.painting;

import net.modcrafters.minecraft.primalpottery.pottery.FacePaint;
import net.modcrafters.minecraft.primalpottery.pottery.Pottery;

/** Pixels and hit tests are in GUI units, relative to the frame. */
public final class PaintPanel {
    public interface View {
        Pottery profile();
        int tint();
        int volume(int dye);
        int count(int dye);
        boolean canUndo();
    }
    public interface Canvas {
        void rect(int x, int y, int w, int h, int color);
        void text(String label, int x, int y, float scale);
        void preview(Pottery pot, float yaw, float tilt);
        void stroke(int action);
    }

    public static final int WIDTH = 248, HEIGHT = 182;
    private static final int PIXEL = 6, Y = 26, TANK = 13, SWATCH = 12, STRIDE = 14;
    private int selected, columns = FacePaint.SIDE, last = -1;
    private float yaw, tilt = 30;
    private boolean turning;
    private double lastX, lastY;
    private final View view;
    private final Canvas canvas;

    public PaintPanel(View view, Canvas canvas) { this.view = view; this.canvas = canvas; }
    public int selected() { return selected; }
    public void erase() { selected = FacePaint.ERASE; }
    private int gridX() { return 10 + (FacePaint.SIDE - columns) * PIXEL / 2; }
    private int cell(int x, int y) { return columns == FacePaint.SIDE ? y * FacePaint.SIDE + x : x * FacePaint.SIDE + y; }
    public int tank(double x, double y) {
        int dx = (int) Math.floor(x) - TANK;
        return dx >= 0 && dx / STRIDE < 16 && dx % STRIDE < SWATCH && y >= 127 && y < 148 ? dx / STRIDE : -1;
    }

    public void draw() {
        canvas.rect(0,0,WIDTH,HEIGHT,0xff393330);
        canvas.rect(1,1,WIDTH-3,HEIGHT-3,0xfff4efeb);
        canvas.rect(3,3,WIDTH-6,HEIGHT-6,0xffc9c3be);
        canvas.rect(8,5,18,18,0xff665a51);
        canvas.rect(9,6,16,16,0xff9b9087);
        Pottery pot = view.profile();
        int next = pot == null ? 16 : pot.paintColumns();
        if (next != columns) { columns = next; tilt = columns == 16 ? 30 : 65; }
        FacePaint pattern = pot == null ? FacePaint.EMPTY : pot.paint();
        int clay = view.tint() < 0 ? 0x92583e : view.tint();
        canvas.rect(gridX()-1, Y-1, columns*PIXEL+2, 98, 0xff594236);
        for (int row = 0; row < 16; row++) for (int col = 0; col < columns; col++) {
            int color = pattern.color(cell(col,row));
            canvas.rect(gridX()+col*PIXEL,Y+row*PIXEL,5,5,0xff000000 | (color < 0 ? clay : Pigments.ink(color)));
        }
        canvas.rect(114,25,124,98,0xff916953);
        if (pot != null) canvas.preview(pot, yaw, tilt);
        for (int color = 0; color < FacePaint.COLORS; color++) {
            int x = TANK + STRIDE * color;
            canvas.rect(x,127,SWATCH,SWATCH, selected == color ? 0xffffffff : 0xff695e56);
            canvas.rect(x+1,128,SWATCH-2,SWATCH-2,0xff000000 | Pigments.ink(color));
            canvas.rect(x,140,SWATCH,2,0xff40352d);
            canvas.rect(x,140,(view.volume(color)*SWATCH+99)/100,2,0xfff3dec1);
            canvas.text("+" + view.count(color), x, 144, .65F);
        }
    }

    public boolean press(double x, double y, int button) {
        last = -1;
        if (button == 0 && x >= 114 && x < 238 && y >= 25 && y < 123) {
            turning = true; lastX = x; lastY = y; return true;
        }
        int dye = tank(x,y);
        if (button == 0 && dye >= 0) { selected = dye; return true; }
        return drag(x,y,button);
    }
    public boolean drag(double x, double y, int button) {
        if (turning) {
            yaw += (float) (x - lastX) * 2;
            tilt = Math.max(5, Math.min(85, tilt + (float)(y - lastY)));
            lastX = x; lastY = y;
            return true;
        }
        if (x < gridX() || x >= gridX()+columns*PIXEL || y < Y || y >= Y+96 || button < 0 || button > 1) return false;
        int target = cell((int)(x-gridX())/PIXEL, (int)(y-Y)/PIXEL);
        if (target != last && view.profile() != null) canvas.stroke(PaintBrush.stroke(target, button == 1 ? FacePaint.ERASE : selected));
        last = target;
        return true;
    }
    public void release() { turning = false; last = -1; }
}
