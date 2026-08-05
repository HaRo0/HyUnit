package net.haro0.hytale.hyunit.test;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.Handle;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Proves the assertion layer never advances the world it is describing.
 *
 * <p>That promise is the layer's whole point — an assertion that steps ticks changes the state it
 * claims to be reporting — and it is the one property no assertion's own test can establish, since a
 * test would have to know in advance which reach was the wrong one.
 *
 * <p>The scan reads compiled classes rather than source, because source cannot do this honestly.
 * {@code PlayerOnServer.component} never appears as literal text: calls go through an instance the
 * receiver's own name has nothing to do with. Matching bare {@code .component(} or {@code .position(}
 * instead would collide with this layer's own selectors of the same name and fail every clean build.
 * Bytecode carries the exact owner beside the exact method name, so the two are distinguishable.
 */
class AssertionsNeverAdvanceTimeTest {

    private static final String ASSERTIONS = GuardPaths.TESTKIT_PACKAGE + ".assertions.";
    private static final String SETTLE = GuardPaths.TESTKIT_PACKAGE + ".internal.Settle";
    private static final String WORLD_SETTLE = GuardPaths.TESTKIT_PACKAGE + ".internal.WorldSettle";

    private static final String TEST_WORLD = "net/haro0/hytale/hyunit/testkit/world/TestWorld";
    private static final String PLAYER_ON_SERVER =
        "net/haro0/hytale/hyunit/testkit/player/PlayerOnServer";
    private static final String WORLD_TICKER =
        "com/hypixel/hytale/server/core/universe/world/WorldTicker";

    /**
     * Every call the assertion layer must not make, by owner. The name says one rule; there are
     * <strong>three</strong>, and conflating them is how a denial survives the reason for it.
     *
     * <p><strong>Must not advance time.</strong> {@code step}, {@code stepUntil} and
     * {@code loadChunkTicking} drive the world directly, and {@code callDrivingTheWorld} is the
     * primitive they drive it through — it is the one that used to be {@code call}. {@code resume}
     * is worse than any of them: it hands the world back to the engine and advances unbounded time,
     * and {@code TestWorld.ticker} exposes a second spelling of it, which is why the ticker's mode
     * setters are named too.
     *
     * <p><strong>Must not write.</strong> {@code run} and {@code setBlock} no longer advance time —
     * they wait, like everything else — but an assertion that mutates the world is describing
     * something it caused. They stay denied under a different rule, and dropping them when the first
     * rule stopped applying would have silently permitted {@code setBlock} in an assertion.
     *
     * <p><strong>Must not stack a second timeout.</strong>
     * {@code PlayerOnServer.component}/{@code position} do not advance time either. They carry their
     * own five-second budget, so an assertion calling one would stack it on the check's and wait
     * twice for a single failure. The layer reaches the entity through
     * {@code PlayerCheck.componentOf} inside an observation already on the world thread, which costs
     * nothing and cannot double a timeout.
     *
     * <p>{@code TestWorld.call} is deliberately <strong>absent</strong>: it waits now, and
     * {@code WorldSettle} — which this guard scans — has to call it.
     */
    private static final Map<String, Set<String>> DENIED = Map.of(
        TEST_WORLD, Set.of("callDrivingTheWorld", "run", "step", "stepUntil", "setBlock", "resume",
            "loadChunkTicking"),
        PLAYER_ON_SERVER, Set.of("component", "position"),
        WORLD_TICKER, Set.of("resumeBaseTicks", "stopBaseTicks"));

    private static final String STEP_TICKS = "stepTicks";

    @Test
    void nothingInTheAssertionLayerCallsATimeAdvancingMethod() {
        Map<String, byte[]> scanned = scanned();
        assertFalse(scanned.isEmpty(), "The scan found no classes at all, which would make this"
            + " guard pass vacuously. Has the assertions package moved?");
        assertTrue(scanned.containsKey(WORLD_SETTLE), "The scan must cover " + WORLD_SETTLE + ".");
        assertTrue(scanned.containsKey(SETTLE), "The scan must cover " + SETTLE + ".");

        List<String> violations = new ArrayList<>();
        scanned.forEach((binary, bytecode) -> violations.addAll(deniedCalls(binary, bytecode)));

        assertTrue(violations.isEmpty(), "An assertion must never advance the world it is"
            + " describing, and these calls do:\n  " + String.join("\n  ", violations));
    }

    /**
     * The one exemption has to be real, or the guard would be enforcing a rule with a hole in it
     * that nothing occupies. {@code WorldSettle} is where {@code .stepping(n)}'s advance lambda
     * lives, so it is the only place the ticker may be driven from at all.
     */
    @Test
    void theOnlyPermittedAdvanceIsTheOneSteppingBuys() {
        Map<String, byte[]> scanned = scanned();
        List<String> found = callsTo(WORLD_SETTLE, scanned.get(WORLD_SETTLE), STEP_TICKS);

        assertFalse(found.isEmpty(), WORLD_SETTLE + " is the only class allowed to drive the ticker,"
            + " and it no longer does — so the exemption this guard carves out is now unoccupied and"
            + " should be removed rather than left as a hole.");
    }

    /** Every class the promise covers: the whole assertion layer, and the waiter beneath it. */
    private static Map<String, byte[]> scanned() {
        List<String> names = GuardPaths.classNames().stream()
            .filter(AssertionsNeverAdvanceTimeTest::isScanned)
            .toList();
        Path source = GuardPaths.codeSource();
        Map<String, byte[]> bytecode = new LinkedHashMap<>();
        if (Files.isDirectory(source)) {
            for (String binary : names) {
                bytecode.put(binary, read(source.resolve(entryName(binary))));
            }
            return bytecode;
        }
        try (JarFile jar = new JarFile(source.toFile())) {
            for (String binary : names) {
                JarEntry entry = jar.getJarEntry(entryName(binary));
                try (InputStream bytes = jar.getInputStream(entry)) {
                    bytecode.put(binary, bytes.readAllBytes());
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return bytecode;
    }

    private static boolean isScanned(String binary) {
        return binary.startsWith(ASSERTIONS)
            || binary.equals(SETTLE) || binary.startsWith(SETTLE + "$")
            || binary.equals(WORLD_SETTLE) || binary.startsWith(WORLD_SETTLE + "$");
    }

    private static List<String> deniedCalls(String binary, byte[] bytecode) {
        List<String> violations = new ArrayList<>();
        walk(bytecode, (from, owner, name) -> {
            if (DENIED.getOrDefault(owner, Set.of()).contains(name)) {
                violations.add(binary + "." + from + " calls "
                    + owner.replace('/', '.') + "." + name);
            }
            if (WORLD_TICKER.equals(owner) && STEP_TICKS.equals(name) && !isWorldSettle(binary)) {
                violations.add(binary + "." + from + " calls " + WORLD_TICKER.replace('/', '.')
                    + "." + name + ", which only " + WORLD_SETTLE + " may do");
            }
        });
        return violations;
    }

    private static List<String> callsTo(String binary, byte[] bytecode, String name) {
        List<String> found = new ArrayList<>();
        walk(bytecode, (from, calledOwner, calledName) -> {
            if (WORLD_TICKER.equals(calledOwner) && name.equals(calledName)) {
                found.add(binary + "." + from);
            }
        });
        return found;
    }

    private static boolean isWorldSettle(String binary) {
        return binary.equals(WORLD_SETTLE) || binary.startsWith(WORLD_SETTLE + "$");
    }

    /**
     * Reports every call site, including the ones a method reference hides.
     *
     * <p>A lambda body compiles into a synthetic method of its own class, so its calls arrive here
     * like any other. A method reference does not: {@code world::step} becomes an
     * {@code invokedynamic} whose target is a bootstrap argument, and reading only the call
     * instructions would miss it entirely.
     */
    private static void walk(byte[] bytecode, CallSite visitor) {
        new ClassReader(bytecode).accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
                return new MethodVisitor(Opcodes.ASM9) {
                    @Override
                    public void visitMethodInsn(int opcode, String owner, String called,
                                                String calledDescriptor, boolean isInterface) {
                        visitor.at(name, owner, called);
                    }

                    @Override
                    public void visitInvokeDynamicInsn(String indyName, String indyDescriptor,
                                                       Handle bootstrap, Object... arguments) {
                        for (Object argument : arguments) {
                            if (argument instanceof Handle handle) {
                                visitor.at(name, handle.getOwner(), handle.getName());
                            }
                        }
                    }
                };
            }
        }, ClassReader.SKIP_FRAMES);
    }

    private static String entryName(String binary) {
        return binary.replace('.', '/') + ".class";
    }

    private static byte[] read(Path file) {
        try {
            return Files.readAllBytes(file);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @FunctionalInterface
    private interface CallSite {

        void at(String from, String owner, String name);
    }
}
