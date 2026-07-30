package net.haro0.hytale.hyunit.test;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Refuses to let a committed capture carry a credential.
 *
 * <p>Captures are recorded from a real client against a server in authenticated mode, so a login
 * carries a live token. {@code PacketDump} masks by default; this asserts the result, because the
 * masking is the only thing standing between a recording session and a secret in the history.
 */
class CaptureRedactionTest {

    /**
     * Matches both render forms, since {@code PacketDump} writes {@code name=value} at the top
     * level and inside {@code Type{field=value}} alike. A value is acceptable only as {@code -}
     * (the field was null) or {@code REDACTED} (populated but withheld).
     */
    private static final Pattern SENSITIVE = Pattern.compile(
        "\\b(identityToken|accessToken|serverAuthorizationGrant|hash|referralData|uuid)"
            + "=([^\\s,}]*)");

    @Test
    void noCommittedCaptureContainsACredential() {
        List<String> leaks = new ArrayList<>();
        for (Path capture : GuardPaths.captures()) {
            List<String> lines;
            try {
                lines = Files.readAllLines(capture);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            for (int i = 0; i < lines.size(); i++) {
                Matcher matcher = SENSITIVE.matcher(lines.get(i));
                while (matcher.find()) {
                    String value = matcher.group(2);
                    if (!value.equals("-") && !value.equals("REDACTED")) {
                        leaks.add(capture.getFileName() + ":" + (i + 1) + " " + matcher.group(1));
                    }
                }
            }
        }
        assertTrue(leaks.isEmpty(),
            "These captures carry values that must never be committed. Do not edit them by hand —"
                + " fix PacketDump's allowlist and record again: " + leaks);
    }
}
