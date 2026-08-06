package net.haro0.hytale.hyunit.test;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Holds every published member to having a doc comment.
 *
 * <p>Javadoc presence used to be enforced by review, and review is what let seven published members
 * through — {@code TestPlayer.join(String)}, {@code username()}, {@code uuid()},
 * {@code TestWorld.tick()}, {@code setBlock(...)} and the two {@code TestServer} escape hatches
 * since removed were all undocumented and all in the committed API snapshot. Every other invariant
 * in this repo is held by a test; this one now is too.
 *
 * <p><strong>Presence, not completeness.</strong> {@code Xdoclint:missing} would do this and more,
 * but it demands an {@code @return} on every reader and cannot be scoped, which is why it is off.
 * The distinction is deliberate: a member with no documentation at all is a gap a build can catch,
 * while whether the documentation says anything useful is a question for review.
 *
 * <p><strong>Reads source, not classes.</strong> Driving this from the compiled surface would need a
 * hand-kept exclusion list — anonymous classes, record accessors, enum {@code values()}, Lombok's
 * generated constructor — and each entry would be a hole the guard could go vacuous through. None of
 * those appear in source, so scanning source removes the list rather than maintaining it. The
 * class-set and source-set are held in agreement separately, by {@code ApiSurfaceTest}.
 *
 * <p>The one rule that remains is {@code @Override}, which is not an exclusion so much as a
 * different place to look: an overriding method inherits its contract, and javadoc renders the
 * supertype's text for it. Documenting {@code toString()} again on each value type would be noise.
 */
class PublishedJavadocTest {

    @Test
    void everyPublishedMemberIsDocumented() {
        List<String> undocumented = new ArrayList<>();
        for (GuardPaths.PublishedModule module : GuardPaths.publishedModules()) {
            List<Path> sources = publishedSources(module.sourceDir());
            assertFalse(sources.isEmpty(), "The scan found no source files in " + module.name()
                + ", which would make this guard pass vacuously for it. Has that source moved?");
            for (Path source : sources) {
                undocumented.addAll(undocumentedIn(source));
            }
        }

        assertTrue(undocumented.isEmpty(),
            "These published declarations carry no doc comment. Javadoc on published API is part of"
                + " the surface, not a nicety — a consumer reading an IDE tooltip sees whatever is"
                + " here.\n  " + String.join("\n  ", undocumented));
    }

    @Test
    void theScanReachesEveryPublishedModuleAndPackage() {
        assertFalse(GuardPaths.publishedModules().isEmpty(),
            "An empty module set would make every guard built on it pass having checked nothing.");

        List<String> packages = GuardPaths.publishedModules().stream()
            .flatMap(module -> publishedSources(module.sourceDir()).stream())
            .map(path -> path.getParent().getFileName().toString())
            .distinct()
            .sorted()
            .toList();

        assertTrue(packages.containsAll(
                List.of("testkit", "world", "player", "units", "assertions", "test")),
            "The scan must cover every published package in every published module, or a whole"
                + " package could go undocumented without failing. It reached: " + packages);
    }

    private static List<Path> publishedSources(Path root) {
        try (Stream<Path> files = Files.walk(root)) {
            return files
                .filter(path -> path.getFileName().toString().endsWith(".java"))
                .filter(path -> !root.relativize(path).toString().replace('\\', '/')
                    .startsWith("internal/"))
                .sorted()
                .toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Every {@code public} or {@code protected} declaration in {@code source} with no doc comment
     * ahead of it. Annotations and blank lines sit between the two often enough that they have to be
     * walked past; a line inside a block comment is not a declaration however it starts.
     */
    private static List<String> undocumentedIn(Path source) {
        List<String> lines;
        try {
            lines = Files.readAllLines(source);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }

        List<String> undocumented = new ArrayList<>();
        boolean inBlockComment = false;
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i).trim();
            boolean wasInComment = inBlockComment;
            if (!inBlockComment && line.startsWith("/*")) {
                inBlockComment = !line.contains("*/");
            } else if (inBlockComment && line.contains("*/")) {
                inBlockComment = false;
            }
            if (wasInComment || !(line.startsWith("public ") || line.startsWith("protected "))) {
                continue;
            }

            boolean overrides = false;
            int j = i - 1;
            while (j >= 0) {
                String previous = lines.get(j).trim();
                if (previous.isEmpty()) {
                    j--;
                } else if (previous.startsWith("@")) {
                    overrides |= previous.startsWith("@Override");
                    j--;
                } else {
                    break;
                }
            }
            if (overrides) {
                continue;
            }
            String previous = j >= 0 ? lines.get(j).trim() : "";
            if (!previous.endsWith("*/")) {
                undocumented.add(source.getFileName() + ":" + (i + 1) + "  "
                    + line.replaceAll("\\s*\\{$", ""));
            }
        }
        return undocumented;
    }
}
