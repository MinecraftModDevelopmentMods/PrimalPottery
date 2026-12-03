package net.modcrafters.minecraft.primalpottery.pottery;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.Objects;

/** The same native-stack checks run against both Forge tag formats and the component-backed format. */
public abstract class StackProfileContract<S, T> {
    protected abstract PotteryStackProfiles<S> profiles();
    protected abstract T parse(String snbt) throws Exception;
    protected abstract S stackWith(T data);
    protected abstract T data(S stack);

    public final void verifySavedProfiles() throws Exception {
        asymmetricPaintAndOrderedRingsSurvive();
        sameShapeDistinguishesAnOldJarFromAPlatter();
        strictReadsRejectMissingMalformedAndOversizedProfilesWithoutEditingThem();
    }

    private static void expect(Object expected, Object actual, String field) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError(field + ": expected " + expected + ", got " + actual);
        }
    }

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
        Objects.requireNonNull(profile, name);
        expect(size, profile.size(), name + " size");
        expect(type, profile.classify().type(), name + " type");
        expect(volume, profile.classify().volume(), name + " capacity");

        // Write into an existing stack with a different profile and compare its entire native payload.
        S target = stackWith(parse("{" + metadata + ",pottery:{obsolete:1b}}"));
        profiles().write(target, profile);
        expect(original, data(target), name + " stack data");
        return profile;
    }

    private void asymmetricPaintAndOrderedRingsSurvive() throws Exception {
        Pottery jug = checkSaved("painted-jug", Pottery.Size.SMALL, PotteryType.JUG, 22);
        expect(Arrays.asList(new PotteryDisc(3, 4, 2), new PotteryDisc(2, 5)), jug.discs(), "ring order");
        expect(FacePaint.EMPTY.with(3, 7).with(241, 2), jug.paint(), "paint orientation");
    }

    private void sameShapeDistinguishesAnOldJarFromAPlatter() throws Exception {
        Pottery jar = checkSaved("large-jar", Pottery.Size.LARGE, PotteryType.JAR, 329);
        Pottery platter = checkSaved("platter", Pottery.Size.LARGE, PotteryType.PLATTER, 0);
        expect(jar.discs(), platter.discs(), "large profile geometry");
        Objects.requireNonNull(jar.cover(), "legacy jar cover");
        expect(null, platter.cover(), "platter cover");
    }

    private void strictReadsRejectMissingMalformedAndOversizedProfilesWithoutEditingThem() throws Exception {
        String many = String.join(",", Collections.nCopies(65, "{height:0.1d,radius:2d}"));
        for (String source : Arrays.asList("{}", "{pottery:42}", "{pottery:{}}",
                "{pottery:{discs:[{height:0d,radius:4d}]}}", "{pottery:{discs:[" + many + "]}}")) {
            S stack = stackWith(parse(source));
            expect(null, profiles().read(stack), source);
            expect(parse(source), data(stack), "unchanged " + source);
        }
    }
}
