package net.modcrafters.minecraft.primalpottery.client;

import static net.modcrafters.minecraft.primalpottery.block.PotteryWheelBlockEntity.HEAD_RADIUS;
import static net.modcrafters.minecraft.primalpottery.block.PotteryWheelBlockEntity.KICK_BOTTOM;
import static net.modcrafters.minecraft.primalpottery.block.PotteryWheelBlockEntity.KICK_RADIUS;
import static net.modcrafters.minecraft.primalpottery.block.PotteryWheelBlockEntity.KICK_TOP;
import static net.modcrafters.minecraft.primalpottery.block.PotteryWheelBlockEntity.TABLE_TOP;
import static net.modcrafters.minecraft.primalpottery.block.PotteryWheelBlockEntity.WHEEL_TOP;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import net.minecraft.core.Direction;

/** The item and the placed trestle share the authored cuboids and face UVs in the vanilla model. */
record WheelModel(Mesh stand, Mesh spinning) {
    static final int ATLAS_SIZE = 256;
    private static final float UV_PER_PIXEL = 16f / ATLAS_SIZE;

    static WheelModel load() {
        Mesh stand = new Mesh();
        Mesh spinning = new Mesh();
        String path = "/assets/primalpottery/models/block/pottery_wheel.json";
        try (var reader = new InputStreamReader(Objects.requireNonNull(WheelModel.class.getResourceAsStream(path), path),
                StandardCharsets.UTF_8)) {
            JsonArray elements = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("elements");
            for (var entry : elements) {
                JsonObject element = entry.getAsJsonObject();
                switch (element.get("name").getAsString()) {
                    case "Kickwheel", "Throwing head" -> { /* The placed wheels use continuous octagonal rims. */ }
                    case "Spindle" -> addBox(spinning, element);
                    default -> addBox(stand, element);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        addDisc(spinning, KICK_BOTTOM, KICK_TOP, KICK_RADIUS, 164, 4, 4, 164);
        addDisc(spinning, TABLE_TOP, WHEEL_TOP, HEAD_RADIUS, 204, 4, 4, 180);
        return new WheelModel(stand, spinning);
    }

    private static void addBox(Mesh mesh, JsonObject element) {
        JsonArray from = element.getAsJsonArray("from");
        JsonArray to = element.getAsJsonArray("to");
        for (Direction side : Direction.values()) {
            JsonObject face = element.getAsJsonObject("faces").getAsJsonObject(side.getSerializedName());
            if (face == null) {
                continue;
            }
            mesh.boxFace(from.get(0).getAsDouble() * 2, from.get(1).getAsDouble() * 2, from.get(2).getAsDouble() * 2,
                    to.get(0).getAsDouble() * 2, to.get(1).getAsDouble() * 2, to.get(2).getAsDouble() * 2, side, Mesh.Texture.WHEEL_ATLAS);
            JsonArray uv = face.getAsJsonArray("uv");
            setRect(mesh.quads().getLast(), uv.get(0).getAsFloat(), uv.get(1).getAsFloat(),
                    uv.get(2).getAsFloat(), uv.get(3).getAsFloat());
        }
    }

    private static void addDisc(Mesh mesh, int bottom, int top, int radius, int capU, int capV, int rimU, int rimV) {
        Mesh disc = new Mesh();
        disc.cylinder(16, bottom, 16, top - bottom, radius, 0, Mesh.Texture.WHEEL_ATLAS);
        double sideWidth = 2 * radius * Math.sin(Math.PI / 8);
        int side = 0;
        for (Mesh.Quad q : disc.quads()) {
            if (q.ny == 0) {
                // Each facet starts on a texel boundary and uses its true length along the rim.
                int start = rimU + side++ * (int) Math.ceil(sideWidth);
                setRect(q, (float) (start + sideWidth) * UV_PER_PIXEL, rimV * UV_PER_PIXEL,
                        start * UV_PER_PIXEL, (rimV + top - bottom) * UV_PER_PIXEL);
            } else {
                int v = q.ny > 0 ? capV : capV + 2 * radius + 4;
                for (int i = 0; i < 4; i++) {
                    q.u[i] = (capU + radius + q.x[i] - 16) * UV_PER_PIXEL;
                    q.v[i] = (v + radius + q.z[i] - 16) * UV_PER_PIXEL;
                }
            }
        }
        mesh.add(disc);
    }

    private static void setRect(Mesh.Quad q, float left, float top, float right, float bottom) {
        q.u[0] = q.u[3] = left;
        q.u[1] = q.u[2] = right;
        q.v[0] = q.v[1] = bottom;
        q.v[2] = q.v[3] = top;
    }
}
