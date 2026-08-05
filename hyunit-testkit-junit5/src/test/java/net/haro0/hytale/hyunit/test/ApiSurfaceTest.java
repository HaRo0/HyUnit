package net.haro0.hytale.hyunit.test;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Holds the published surface of {@code hyunit-testkit} to a committed snapshot.
 *
 * <p>There is no binary-compatibility tooling on this build, so a signature that changes shape goes
 * out in a release unnoticed. Comparing against a checked-in list makes every change to the surface
 * — additive or not — something a human approved by regenerating the file.
 *
 * <p>The same class writes the snapshot when {@code hyunit.api.write} is set, so the two directions
 * cannot drift apart. That is what {@code ./gradlew :hyunit-testkit-junit5:apiDump} runs.
 */
class ApiSurfaceTest {

    private static final String REFRESH = "Run './gradlew :hyunit-testkit-junit5:apiDump' and commit"
        + " the regenerated snapshot alongside the change.";

    @Test
    void thePublishedSurfaceMatchesTheCommittedSnapshot() {
        for (GuardPaths.PublishedModule module : GuardPaths.publishedModules()) {
            Path file = module.apiFile();
            String live = String.join("\n", surface(module)) + "\n";

            if (Boolean.getBoolean("hyunit.api.write")) {
                try {
                    Files.createDirectories(file.getParent());
                    Files.writeString(file, live);
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
                continue;
            }

            String committed;
            try {
                committed = Files.readString(file).replace("\r\n", "\n");
            } catch (IOException e) {
                throw new UncheckedIOException("Missing API snapshot " + file + ". " + REFRESH, e);
            }
            assertEquals(committed, live, "The published surface of " + module.name()
                + " has changed. " + REFRESH);
        }
    }

    private static List<String> surface(GuardPaths.PublishedModule module) {
        List<String> lines = new ArrayList<>();
        List<Class<?>> types = new ArrayList<>(GuardPaths.publishedClassesIn(module));
        types.sort(Comparator.comparing(Class::getName));

        for (Class<?> type : types) {
            if (!isPublished(type.getModifiers())) {
                continue;
            }
            List<String> members = new ArrayList<>();
            for (Field field : type.getDeclaredFields()) {
                if (isPublished(field.getModifiers()) && !field.isSynthetic()) {
                    members.add("  field " + typeName(field.getType()) + " " + field.getName());
                }
            }
            for (Constructor<?> constructor : type.getDeclaredConstructors()) {
                if (isPublished(constructor.getModifiers()) && !constructor.isSynthetic()) {
                    members.add("  ctor <init>" + parameters(constructor.getParameterTypes()));
                }
            }
            for (Method method : type.getDeclaredMethods()) {
                if (isPublished(method.getModifiers()) && !method.isSynthetic()) {
                    members.add("  method " + typeName(method.getReturnType()) + " "
                        + method.getName() + parameters(method.getParameterTypes()));
                }
            }
            members.sort(null);
            lines.add(type.getName());
            lines.addAll(members);
        }
        return lines;
    }

    private static boolean isPublished(int modifiers) {
        return Modifier.isPublic(modifiers) || Modifier.isProtected(modifiers);
    }

    private static String parameters(Class<?>[] types) {
        return Arrays.stream(types).map(ApiSurfaceTest::typeName)
            .collect(Collectors.joining(", ", "(", ")"));
    }

    private static String typeName(Class<?> type) {
        return type.getCanonicalName() == null ? type.getName() : type.getCanonicalName();
    }
}
