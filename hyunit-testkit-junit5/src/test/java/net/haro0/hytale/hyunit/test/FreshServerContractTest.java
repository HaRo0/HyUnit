package net.haro0.hytale.hyunit.test;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.annotation.ElementType;
import java.lang.annotation.Target;
import java.nio.file.Files;


import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Holds {@link FreshServer} to the two things about it a build depends on and a reader cannot see.
 *
 * <p>Both are string- or enum-level couplings that compile fine when broken. The tag is what
 * {@code build.gradle} filters on, so a rename here and nowhere else would silently stop selecting
 * the tests into {@code freshServerTests} — they would vanish from both tasks rather than fail.
 */
class FreshServerContractTest {

    @Test
    void theAnnotationIsClassesOnly() {
        Target target = FreshServer.class.getAnnotation(Target.class);
        assertArrayEquals(new ElementType[] {ElementType.TYPE}, target.value(),
            "A JVM is forked per class, so a method-level mark would pull its siblings into the"
                + " fresh-server run with it — a whole class isolated because one method asked.");
    }

    @Test
    void theTagIsTheOneTheBuildFiltersOn() {
        assertEquals("fresh-server", FreshServer.TAG,
            "The constant and the literal in build.gradle are one coupling with two spellings.");
        assertEquals(FreshServer.TAG, FreshServer.class.getAnnotation(Tag.class).value(),
            "The @Tag must carry the constant, or the build filters on a tag nothing applies.");

        String build = read();
        assertTrue(build.contains("excludeTags '" + FreshServer.TAG + "'"),
            "'test' must exclude the tag, or these run twice — once sharing a server.");
        assertTrue(build.contains("includeTags '" + FreshServer.TAG + "'"),
            "'freshServerTests' must include the tag, or nothing selects them at all.");
    }

    private static String read() {
        try {
            return Files.readString(GuardPaths.junit5BuildFile());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
