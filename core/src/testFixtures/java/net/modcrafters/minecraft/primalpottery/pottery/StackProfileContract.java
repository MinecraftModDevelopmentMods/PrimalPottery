package net.modcrafters.minecraft.primalpottery.pottery;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.Objects;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** The same native-stack checks run against both Forge tag formats and the component-backed format. */
public abstract class StackProfileContract<S, T> {
    protected abstract PotteryStackProfiles<S> profiles();
    protected abstract T parse(String snbt) throws Exception;
    protected abstract S stackWith(T data);
    protected abstract T data(S stack);

    // These are literal outputs of Pottery.save() at 286afa4 (before platters) and be42faa.
    private String fixture(String name) throws Exception {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(Objects.requireNonNull(
                getClass().getResourceAsStream("/profiles/" + name + ".snbt")), StandardCharsets.UTF_8))) {
            return reader.readLine();
        }
    }

    private Pottery checkSaved(String name, Pottery.Size size, PotteryType type, int volume) throws Exception {
        String metadata = "dye:blue,lid:1b,other:{label:Kiln,values:[1,3,5]}";
        T original = parse("{" + metadata + ",pottery:" + fixture(name) + "}");
        S stack = stackWith(original);
        Pottery profile = profiles().read(stack);
        assertNotNull(profile, name);
        assertEquals(size, profile.size());
        assertEquals(type, profile.classify().type());
        assertEquals(volume, profile.classify().volume());

        // Write into an existing stack with a different profile and compare its entire native payload.
        S target = stackWith(parse("{" + metadata + ",pottery:{obsolete:1b}}"));
        profiles().write(target, profile);
        assertEquals(original, data(target), name);
        return profile;
    }

    @Test
    public void asymmetricPaintAndOrderedRingsSurvive() throws Exception {
        Pottery jug = checkSaved("painted-jug", Pottery.Size.SMALL, PotteryType.JUG, 22);
        assertEquals(Arrays.asList(new PotteryDisc(3, 4, 2), new PotteryDisc(2, 5)), jug.discs());
        assertEquals(FacePaint.EMPTY.with(3, 7).with(241, 2), jug.paint());
    }

    @Test
    public void sameShapeDistinguishesAnOldJarFromAPlatter() throws Exception {
        Pottery jar = checkSaved("large-jar", Pottery.Size.LARGE, PotteryType.JAR, 329);
        Pottery platter = checkSaved("platter", Pottery.Size.LARGE, PotteryType.PLATTER, 0);
        assertEquals(jar.discs(), platter.discs());
        assertNotNull(jar.cover());
        assertNull(platter.cover());
    }

    @Test
    public void strictReadsRejectMissingMalformedAndOversizedProfilesWithoutEditingThem() throws Exception {
        String many = String.join(",", Collections.nCopies(65, "{height:0.1d,radius:2d}"));
        for (String source : Arrays.asList("{}", "{pottery:42}", "{pottery:{}}",
                "{pottery:{discs:[{height:0d,radius:4d}]}}", "{pottery:{discs:[" + many + "]}}")) {
            S stack = stackWith(parse(source));
            assertNull(profiles().read(stack), source);
            assertEquals(parse(source), data(stack));
        }
    }
}
