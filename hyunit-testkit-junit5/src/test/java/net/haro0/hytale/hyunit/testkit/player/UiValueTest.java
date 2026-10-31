package net.haro0.hytale.hyunit.testkit.player;

import com.hypixel.hytale.protocol.packets.interface_.UIBoolDataValue;
import com.hypixel.hytale.protocol.packets.interface_.UIByteDataValue;
import com.hypixel.hytale.protocol.packets.interface_.UIColorDataValue;
import com.hypixel.hytale.protocol.packets.interface_.UICommandDataValue;
import com.hypixel.hytale.protocol.packets.interface_.UIDataValue;
import com.hypixel.hytale.protocol.packets.interface_.UIDoubleDataValue;
import com.hypixel.hytale.protocol.packets.interface_.UIEnumDataValue;
import com.hypixel.hytale.protocol.packets.interface_.UIFloatDataValue;
import com.hypixel.hytale.protocol.packets.interface_.UIFormattedMessageDataValue;
import com.hypixel.hytale.protocol.packets.interface_.UIIntDataValue;
import com.hypixel.hytale.protocol.packets.interface_.UIListDataValue;
import com.hypixel.hytale.protocol.packets.interface_.UILongDataValue;
import com.hypixel.hytale.protocol.packets.interface_.UIObjectDataValue;
import com.hypixel.hytale.protocol.packets.interface_.UISByteDataValue;
import com.hypixel.hytale.protocol.packets.interface_.UIShortDataValue;
import com.hypixel.hytale.protocol.packets.interface_.UIStringDataValue;
import com.hypixel.hytale.protocol.packets.interface_.UIUIntDataValue;
import com.hypixel.hytale.protocol.packets.interface_.UIULongDataValue;
import com.hypixel.hytale.protocol.packets.interface_.UIUShortDataValue;
import net.haro0.hytale.hyunit.testkit.units.Rgb;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Modifier;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Covers the eighteen UI value factories and the one hand-written conversion in this change.
 *
 * <p>Sits in {@code testkit.player} to reach the package-private {@code toProtocol}, the
 * {@code InboxTest} precedent.
 *
 * <p>The per-factory checks alone would be a floor, and this project's standing objection to a floor
 * is that it goes stale: a nineteenth {@code UIDataValue} subclass would leave the surface unable to
 * express it and nothing would say so. So the subclass set is discovered from the protocol jar and
 * compared for equality.
 */
class UiValueTest {

    private static final String PACKAGE = "com/hypixel/hytale/protocol/packets/interface_/";

    @Test
    void everyFactoryProducesItsWireClassAndCarriesItsValue() {
        assertInstanceOf(UIStringDataValue.class, UiValue.toProtocol(UiValue.of("x")));
        assertEquals("x", ((UIStringDataValue) UiValue.toProtocol(UiValue.of("x"))).value);
        assertEquals(true, ((UIBoolDataValue) UiValue.toProtocol(UiValue.of(true))).value);
        assertEquals(7, ((UIIntDataValue) UiValue.toProtocol(UiValue.of(7))).value);
        assertEquals(8L, ((UILongDataValue) UiValue.toProtocol(UiValue.of(8L))).value);
        assertEquals(1.5f, ((UIFloatDataValue) UiValue.toProtocol(UiValue.of(1.5f))).value);
        assertEquals(2.5d, ((UIDoubleDataValue) UiValue.toProtocol(UiValue.of(2.5d))).value);
        assertEquals((byte) 255, ((UIByteDataValue) UiValue.toProtocol(UiValue.ofByte(255))).value);
        assertEquals((byte) -5,
            ((UISByteDataValue) UiValue.toProtocol(UiValue.ofSignedByte(-5))).value);
        assertEquals((short) -300,
            ((UIShortDataValue) UiValue.toProtocol(UiValue.ofShort(-300))).value);
        assertEquals((short) 65535,
            ((UIUShortDataValue) UiValue.toProtocol(UiValue.ofUnsignedShort(65535))).value);
        assertEquals((int) 4_294_967_295L,
            ((UIUIntDataValue) UiValue.toProtocol(UiValue.ofUnsignedInt(4_294_967_295L))).value);
        assertEquals(9L, ((UIULongDataValue) UiValue.toProtocol(UiValue.ofUnsignedLong(9L))).value);
        assertEquals(3L, ((UIEnumDataValue) UiValue.toProtocol(UiValue.ofEnum(3L))).value);
        assertEquals("cmd",
            ((UICommandDataValue) UiValue.toProtocol(UiValue.ofCommand("cmd"))).commandId);

        UIListDataValue list =
            (UIListDataValue) UiValue.toProtocol(UiValue.ofList("T", UiValue.of(1)));
        assertEquals("T", list.itemTypeName);
        assertEquals(1, list.items.length);
        assertInstanceOf(UIIntDataValue.class, list.items[0]);

        Map<String, UiValue> properties = new LinkedHashMap<>();
        properties.put("a", UiValue.of("b"));
        UIObjectDataValue object =
            (UIObjectDataValue) UiValue.toProtocol(UiValue.ofObject("Obj", properties));
        assertEquals("Obj", object.typeName);
        assertInstanceOf(UIStringDataValue.class, object.properties.get("a"));

        UIColorDataValue color =
            (UIColorDataValue) UiValue.toProtocol(UiValue.ofColor(new Rgb(255, 2, 3), 128));
        assertEquals((byte) 255, color.red);
        assertEquals((byte) 2, color.green);
        assertEquals((byte) 3, color.blue);
        assertEquals((byte) 128, color.alpha);
        assertEquals("hi",
            ((UIFormattedMessageDataValue) UiValue.toProtocol(UiValue.ofMessage("hi"))).value.rawText);
    }

    @Test
    void theFactoriesCoverEveryWireSubclassExactly() {
        Set<String> produced = new TreeSet<>();
        for (UiValue value : List.of(
                UiValue.of("x"), UiValue.of(true), UiValue.of(1), UiValue.of(1L),
                UiValue.of(1f), UiValue.of(1d), UiValue.ofByte(1), UiValue.ofSignedByte(1),
                UiValue.ofShort(1), UiValue.ofUnsignedShort(1), UiValue.ofUnsignedInt(1L),
                UiValue.ofUnsignedLong(1L), UiValue.ofEnum(1L), UiValue.ofCommand("c"),
                UiValue.ofList("T"), UiValue.ofObject("O", Map.of()),
                UiValue.ofColor(new Rgb(1, 2, 3), 4), UiValue.ofMessage("m"))) {
            produced.add(UiValue.toProtocol(value).getClass().getSimpleName());
        }

        assertEquals(new TreeSet<>(wireSubclasses()), produced,
            "The UiValue factories no longer stand for exactly the UIDataValue subclasses the"
                + " protocol defines. A subclass with no factory cannot be expressed at all, and a"
                + " factory with no subclass no longer maps to anything.");
    }

    @Test
    void everyNarrowingFactoryRejectsOutOfRange() {
        assertThrows(IllegalArgumentException.class, () -> UiValue.ofByte(-1));
        assertThrows(IllegalArgumentException.class, () -> UiValue.ofByte(256));
        assertThrows(IllegalArgumentException.class, () -> UiValue.ofSignedByte(-129));
        assertThrows(IllegalArgumentException.class, () -> UiValue.ofSignedByte(128));
        assertThrows(IllegalArgumentException.class, () -> UiValue.ofShort(-32769));
        assertThrows(IllegalArgumentException.class, () -> UiValue.ofShort(32768));
        assertThrows(IllegalArgumentException.class, () -> UiValue.ofUnsignedShort(-1));
        assertThrows(IllegalArgumentException.class, () -> UiValue.ofUnsignedShort(65536));
        assertThrows(IllegalArgumentException.class, () -> UiValue.ofUnsignedInt(-1L));
        assertThrows(IllegalArgumentException.class,
            () -> UiValue.ofUnsignedInt(4_294_967_296L));
        assertThrows(IllegalArgumentException.class, () -> UiValue.ofColor(new Rgb(0, 0, 0), -1));
        assertThrows(IllegalArgumentException.class, () -> UiValue.ofColor(new Rgb(0, 0, 0), 256));
    }

    /**
     * The concrete {@code UIDataValue} subclasses, read from wherever the protocol classes came
     * from. Fails rather than skipping when neither a jar nor a directory resolves: a guard that
     * cannot look must say so, not pass.
     */
    private static Set<String> wireSubclasses() {
        Path source;
        try {
            source = Path.of(UIDataValue.class.getProtectionDomain().getCodeSource()
                .getLocation().toURI());
        } catch (URISyntaxException | NullPointerException e) {
            throw new IllegalStateException("Cannot locate the protocol classes, so the subclass"
                + " set cannot be checked. Failing rather than passing vacuously.", e);
        }

        Set<String> names = new LinkedHashSet<>();
        if (Files.isDirectory(source)) {
            try (Stream<Path> files = Files.walk(source.resolve(PACKAGE))) {
                files.filter(file -> file.getFileName().toString().endsWith(".class"))
                    .forEach(file -> keep(names, file.getFileName().toString()
                        .replace(".class", "")));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        } else {
            try (JarFile jar = new JarFile(source.toFile())) {
                jar.stream().map(JarEntry::getName)
                    .filter(entry -> entry.startsWith(PACKAGE) && entry.endsWith(".class"))
                    .forEach(entry -> keep(names,
                        entry.substring(PACKAGE.length(), entry.length() - ".class".length())));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }

        if (names.isEmpty()) {
            throw new IllegalStateException("Found no UIDataValue subclasses under " + source
                + ", which cannot be right. Failing rather than passing vacuously.");
        }
        return names;
    }

    private static void keep(Set<String> names, String simpleName) {
        if (simpleName.contains("$")) {
            return;
        }
        try {
            Class<?> type = Class.forName(PACKAGE.replace('/', '.') + simpleName, false,
                UIDataValue.class.getClassLoader());
            if (UIDataValue.class.isAssignableFrom(type)
                && !Modifier.isAbstract(type.getModifiers())) {
                names.add(type.getSimpleName());
            }
        } catch (ClassNotFoundException ignored) {
            // Not every class in the package is loadable in isolation; those cannot be subclasses.
        }
    }
}
