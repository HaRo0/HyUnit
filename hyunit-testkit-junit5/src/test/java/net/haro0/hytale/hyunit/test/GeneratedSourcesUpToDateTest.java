package net.haro0.hytale.hyunit.test;

import net.haro0.hytale.hyunit.tools.ToClientTokensGenerator;
import net.haro0.hytale.hyunit.tools.ToolSendsGenerator;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Holds every committed generated file to what its generator emits right now.
 *
 * <p>Two generators are covered: {@code ToolSendsGenerator} for the three tooling facades and
 * {@code ToClientTokensGenerator} for the packet tokens. The orphan scan compares the
 * marker-carrying files against the union of both, so a file orphaned by either is still caught
 * without anyone keeping a list by hand.
 *
 * <p>The generated sends are published API derived from {@code PacketRegistry}, and the build
 * deliberately never regenerates them. Without this test the two drift apart in silence: a Hytale
 * update reshapes the tooling protocol, the committed facades keep compiling against whatever
 * survived, and the testkit goes on offering sends for packets the server no longer accepts. Here
 * that update is a failure naming the file, which a human resolves by regenerating and reading the
 * diff.
 *
 * <p>Comparison is on content with line endings normalised, not on raw bytes: {@code
 * core.autocrlf} makes the bytes in a working tree a property of the checkout rather than of the
 * file, and {@code ApiSurfaceTest} already treats the committed snapshot the same way.
 */
class GeneratedSourcesUpToDateTest {

    private static final String REFRESH = "Run './gradlew :hyunit-testkit-junit5:generateToolSends',"
        + " and './gradlew :hyunit-testkit-junit5:generateToClientTokens', read the diff, and"
        + " commit it together with a refreshed API snapshot and uncalibrated-count.txt.";

    private static Map<String, String> generated() {
        Map<String, String> files = new LinkedHashMap<>(ToolSendsGenerator.generate());
        files.putAll(ToClientTokensGenerator.generate());
        return files;
    }

    @Test
    void everyCommittedFacadeMatchesWhatTheGeneratorEmits() {
        for (Map.Entry<String, String> file : generated().entrySet()) {
            Path committed = GuardPaths.playerSourceDir().resolve(file.getKey());
            assertEquals(file.getValue(), read(committed),
                committed + " is not what the generator produces. " + REFRESH);
        }
    }

    /**
     * The line the generator writes into every file it owns. Hand-written facades never carry it,
     * so it identifies generated source now that the two sit in one package.
     */
    private static final String GENERATED_MARKER =
        "Generated from {@code PacketRegistry} and never hand-edited";

    @Test
    void nothingClaimsToBeGeneratedThatTheGeneratorNoLongerEmits() {
        Set<String> emitted = new TreeSet<>(generated().keySet());
        Set<String> committed = new TreeSet<>();
        try (Stream<Path> files = Files.list(GuardPaths.playerSourceDir())) {
            files.filter(file -> file.getFileName().toString().endsWith(".java"))
                .filter(file -> read(file).contains(GENERATED_MARKER))
                .forEach(file -> committed.add(file.getFileName().toString()));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }

        assertEquals(emitted, committed,
            "A file claims to be generated but is not one the generator emits, so it is an orphan"
                + " of an earlier protocol — or a hand-written facade has copied the generated"
                + " header and should not have. " + REFRESH);
    }

    private static String read(Path file) {
        try {
            return Files.readString(file).replace("\r\n", "\n");
        } catch (IOException e) {
            throw new UncheckedIOException("Missing generated facade " + file + ". " + REFRESH, e);
        }
    }
}
