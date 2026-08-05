package net.haro0.hytale.hyunit.test;

import net.haro0.hytale.hyunit.testkit.player.TestPlayer;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.stream.Stream;

/**
 * Locates the files and classes the server-free guard tests read.
 *
 * <p>The test task runs outside the project tree, so nothing here may be resolved relative to the
 * working directory; paths arrive as system properties set in {@code build.gradle}.
 */
final class GuardPaths {

    static final String TESTKIT_PACKAGE = "net.haro0.hytale.hyunit.testkit";

    private GuardPaths() {
    }

    static Path required(String property) {
        String value = System.getProperty(property);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("System property '" + property + "' is not set."
                + " The guard tests read files in other modules, so build.gradle must pass their"
                + " paths in explicitly.");
        }
        return Path.of(value);
    }

    static Path apiFile() {
        return required("hyunit.apiFile");
    }

    static Path captureDir() {
        return required("hyunit.captureDir");
    }

    static Path protocolLeaksFile() {
        return required("hyunit.protocolLeaks");
    }

    static Path probeSource() {
        return required("hyunit.probeSource");
    }

    static Path playerSourceDir() {
        return required("hyunit.playerSourceDir");
    }

    /**
     * The published source tree. Deliberately the {@code testkit} package rather than the module's
     * source root, which also holds the transformer and {@code WorldTicker} — neither published,
     * and both would otherwise have to be excluded by name.
     */
    static Path testkitSourceDir() {
        return required("hyunit.testkitSourceDir");
    }

    /**
     * This module's build file. Read by the guard that holds {@code @FreshServer}'s tag and the
     * literal {@code build.gradle} filters on to the same string — a coupling that compiles fine
     * when broken and silently deselects every tagged test.
     */
    static Path junit5BuildFile() {
        return required("hyunit.junit5BuildFile");
    }

    static Path statusReadme() {
        return required("hyunit.statusReadme");
    }

    /** Committed captures, excluding the bookkeeping files that share the directory. */
    static List<Path> captures() {
        Path dir = captureDir();
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(dir)) {
            return files.filter(file -> file.getFileName().toString().endsWith(".txt"))
                .filter(file -> !file.getFileName().toString().equals("uncalibrated-count.txt"))
                .sorted()
                .toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static boolean hasCapture(String area) {
        return Files.isRegularFile(captureDir().resolve(area + ".txt"));
    }

    /**
     * Every published class of {@code hyunit-testkit}, loaded without running static initialisers
     * so that reflecting over the surface cannot boot anything. The {@code internal} package is
     * left out for the same reason javadoc excludes it: it is not published surface.
     */
    static List<Class<?>> publishedClasses() {
        List<Class<?>> classes = new ArrayList<>();
        for (String binary : classNames()) {
            if (binary.contains(".internal.")) {
                continue;
            }
            try {
                classes.add(Class.forName(binary, false, TestPlayer.class.getClassLoader()));
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException(e);
            }
        }
        return classes;
    }

    /** Binary names of every class in the published package, from a build directory or a jar. */
    static List<String> classNames() {
        Path source = codeSource();
        String prefix = TESTKIT_PACKAGE.replace('.', '/');
        List<String> names = new ArrayList<>();

        if (Files.isDirectory(source)) {
            try (Stream<Path> files = Files.walk(source.resolve(prefix))) {
                files.forEach(file -> {
                    String relative = source.relativize(file).toString().replace('\\', '/');
                    if (relative.endsWith(".class")) {
                        names.add(binaryName(relative));
                    }
                });
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        } else {
            try (JarFile jar = new JarFile(source.toFile())) {
                jar.stream().map(JarEntry::getName)
                    .filter(entry -> entry.startsWith(prefix + "/") && entry.endsWith(".class"))
                    .forEach(entry -> names.add(binaryName(entry)));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }

        names.sort(null);
        return names;
    }

    private static String binaryName(String path) {
        return path.substring(0, path.length() - ".class".length()).replace('/', '.');
    }

    static Path codeSource() {
        try {
            return Path.of(TestPlayer.class.getProtectionDomain().getCodeSource()
                .getLocation().toURI());
        } catch (URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }
}
