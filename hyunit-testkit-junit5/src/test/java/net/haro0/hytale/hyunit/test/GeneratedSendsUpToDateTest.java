package net.haro0.hytale.hyunit.test;

import net.haro0.hytale.hyunit.tools.ToolSendsGenerator;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Holds the committed tool facades to what {@code ToolSendsGenerator} emits right now.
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
class GeneratedSendsUpToDateTest {

    private static final String REFRESH = "Run './gradlew :hyunit-testkit-junit5:generateToolSends',"
        + " read the diff, and commit it together with a refreshed API snapshot and"
        + " uncalibrated-count.txt.";

    @Test
    void everyCommittedFacadeMatchesWhatTheGeneratorEmits() {
        for (Map.Entry<String, String> file : ToolSendsGenerator.generate().entrySet()) {
            Path committed = GuardPaths.generatedDir().resolve(file.getKey());
            assertEquals(file.getValue(), read(committed),
                committed + " is not what the generator produces. " + REFRESH);
        }
    }

    @Test
    void theGeneratedDirectoryHoldsNothingTheGeneratorNoLongerOwns() {
        Set<String> emitted = new TreeSet<>(ToolSendsGenerator.generate().keySet());
        Set<String> committed = new TreeSet<>();
        try (Stream<Path> files = Files.list(GuardPaths.generatedDir())) {
            files.map(file -> file.getFileName().toString())
                .filter(name -> name.endsWith(".java"))
                .forEach(committed::add);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }

        assertEquals(emitted, committed,
            "The tools directory is not the set the generator emits, so one file is an orphan of an"
                + " earlier protocol. The generator owns every file in there; a hand-written"
                + " addition needs the generated/subclass split back first. " + REFRESH);
    }

    private static String read(Path file) {
        try {
            return Files.readString(file).replace("\r\n", "\n");
        } catch (IOException e) {
            throw new UncheckedIOException("Missing generated facade " + file + ". " + REFRESH, e);
        }
    }
}
