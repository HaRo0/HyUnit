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
    static final String JUNIT5_PACKAGE = "net.haro0.hytale.hyunit.test";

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
     * A module whose surface is published, and therefore guarded.
     *
     * <p>There is a set of these rather than one hardcoded module because that is what stops the
     * gap recurring: {@code hyunit-testkit-junit5} was published and covered by neither the API
     * snapshot nor the javadoc guard, and nothing said so. A third module joins by adding an entry.
     *
     * @param name the Gradle module name, used in failure messages
     * @param packagePrefix the published package root
     * @param anchor any class in the module, used to find its compiled output
     * @param apiFile the committed surface snapshot
     * @param sourceDir the published source root
     */
    record PublishedModule(String name, String packagePrefix, Class<?> anchor, Path apiFile,
                           Path sourceDir) {

        /** Where this module's compiled classes live, whether a build directory or a jar. */
        Path codeSource() {
            try {
                return Path.of(anchor.getProtectionDomain().getCodeSource().getLocation().toURI());
            } catch (URISyntaxException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    /** Every module the build publishes. Guards iterate this; none of them names a module. */
    static List<PublishedModule> publishedModules() {
        return List.of(
            new PublishedModule("hyunit-testkit", TESTKIT_PACKAGE, TestPlayer.class,
                required("hyunit.apiFile"), required("hyunit.testkitSourceDir")),
            new PublishedModule("hyunit-testkit-junit5", JUNIT5_PACKAGE, HytaleServerTest.class,
                required("hyunit.junit5ApiFile"), required("hyunit.junit5SourceDir")));
    }

    /**
     * Every published class across every published module, loaded without running static
     * initialisers so that reflecting over the surface cannot boot anything. The {@code internal}
     * package is left out for the same reason javadoc excludes it: it is not published surface.
     */
    static List<Class<?>> publishedClasses() {
        List<Class<?>> classes = new ArrayList<>();
        for (PublishedModule module : publishedModules()) {
            classes.addAll(publishedClassesIn(module));
        }
        return classes;
    }

    /** The published classes of one module, for guards that report per module. */
    static List<Class<?>> publishedClassesIn(PublishedModule module) {
        List<Class<?>> classes = new ArrayList<>();
        for (String binary : classNamesIn(module)) {
            if (binary.contains(".internal.")) {
                continue;
            }
            try {
                classes.add(Class.forName(binary, false, module.anchor().getClassLoader()));
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException(e);
            }
        }
        return classes;
    }

    /**
     * Binary names of every class in {@code hyunit-testkit}'s published package.
     *
     * <p>Deliberately single-module: {@code AssertionsNeverAdvanceTimeTest} resolves bytecode
     * against one code source, and the assertion layer it scans lives only here. Widening this to
     * the module set would make it resolve paths that do not exist in the other module's output.
     */
    static List<String> classNames() {
        return classNamesIn(publishedModules().get(0));
    }

    /** Binary names of every class in one module's published package. */
    static List<String> classNamesIn(PublishedModule module) {
        Path source = module.codeSource();
        String prefix = module.packagePrefix().replace('.', '/');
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

    /** {@code hyunit-testkit}'s compiled output, for the single-module bytecode scan. */
    static Path codeSource() {
        try {
            return Path.of(TestPlayer.class.getProtectionDomain().getCodeSource()
                .getLocation().toURI());
        } catch (URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }
}
