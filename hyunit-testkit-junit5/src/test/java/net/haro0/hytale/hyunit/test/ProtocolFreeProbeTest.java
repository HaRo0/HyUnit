package net.haro0.hytale.hyunit.test;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Keeps {@link ProtocolFreeProbe} honest.
 *
 * <p>The probe's guarantee is that it compiles, but compilation alone can only be true once. Nothing
 * would stop a later edit from adding a protocol import to make some new call site work, and the
 * file would go on compiling with the promise quietly broken. So the probe's own source text is read
 * and required to contain no {@code com.hypixel} anywhere.
 *
 * <p>This is the semantic guarantee of the whole change. The leak allow-list is the ratchet that
 * keeps score over signatures; this is the part that says a modder can actually write a test.
 */
class ProtocolFreeProbeTest {

    private static final String PROTOCOL = "com.hypixel";

    @Test
    void theProbeNamesNoProtocolType() {
        Path probe = GuardPaths.probeSource();
        List<String> offending = new ArrayList<>();
        List<String> lines = read(probe);
        boolean inBlockComment = false;
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            String trimmed = line.trim();
            if (inBlockComment) {
                if (trimmed.contains("*/")) {
                    inBlockComment = false;
                }
                continue;
            }
            if (trimmed.startsWith("/*")) {
                inBlockComment = !trimmed.contains("*/");
                continue;
            }
            if (trimmed.startsWith("//")) {
                continue;
            }
            if (line.contains(PROTOCOL)) {
                offending.add((i + 1) + ": " + trimmed);
            }
        }

        assertTrue(offending.isEmpty(), "The probe names a protocol type, so it no longer shows"
            + " what a modder can write without importing one. Whatever needed the import is the"
            + " leak that still has to be closed:\n  " + String.join("\n  ", offending));
    }

    private static List<String> read(Path file) {
        try {
            return List.of(Files.readString(file).replace("\r\n", "\n").split("\n"));
        } catch (IOException e) {
            throw new UncheckedIOException("Missing probe " + file + ". It is the only artefact"
                + " that carries this change's guarantee, so its absence is a failure.", e);
        }
    }
}
