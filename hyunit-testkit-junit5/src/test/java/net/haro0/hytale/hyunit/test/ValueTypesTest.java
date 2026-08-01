package net.haro0.hytale.hyunit.test;

import com.hypixel.hytale.protocol.Asset;
import com.hypixel.hytale.protocol.Color;
import com.hypixel.hytale.protocol.HostAddress;
import net.haro0.hytale.hyunit.testkit.units.AssetRef;
import net.haro0.hytale.hyunit.testkit.units.Host;
import net.haro0.hytale.hyunit.testkit.units.QuarterTurn;
import net.haro0.hytale.hyunit.testkit.units.Rgb;
import net.haro0.hytale.hyunit.testkit.units.RotationSteps;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Covers the value types that stand in for the flat protocol structs.
 *
 * <p>Two things are checked, and the second is the one that stops the types going stale. The range
 * checks are what make widening a signed {@code byte} or {@code short} to {@code int} safe rather
 * than silently narrowing. The component comparison holds each record to the struct it replaces, so
 * a Hytale field addition fails here instead of being quietly dropped by a conversion that only
 * copies the fields it knows about.
 */
class ValueTypesTest {

    @Test
    void everyColourChannelIsRangeChecked() {
        assertDoesNotThrow(() -> new Rgb(0, 0, 0));
        assertDoesNotThrow(() -> new Rgb(255, 255, 255));
        assertThrows(IllegalArgumentException.class, () -> new Rgb(-1, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new Rgb(256, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new Rgb(0, -1, 0));
        assertThrows(IllegalArgumentException.class, () -> new Rgb(0, 256, 0));
        assertThrows(IllegalArgumentException.class, () -> new Rgb(0, 0, -1));
        assertThrows(IllegalArgumentException.class, () -> new Rgb(0, 0, 256));
    }

    @Test
    void aPortIsRangeChecked() {
        assertDoesNotThrow(() -> new Host("h", 0));
        assertDoesNotThrow(() -> new Host("h", 65535));
        assertThrows(IllegalArgumentException.class, () -> new Host("h", -1));
        assertThrows(IllegalArgumentException.class, () -> new Host("h", 65536));
        assertThrows(NullPointerException.class, () -> new Host(null, 1));
    }

    @Test
    void anAssetReferenceNeedsBothHalves() {
        assertDoesNotThrow(() -> new AssetRef("hash", "name"));
        assertThrows(NullPointerException.class, () -> new AssetRef(null, "name"));
        assertThrows(NullPointerException.class, () -> new AssetRef("hash", null));
    }

    @Test
    void everyValueTypeCoversItsProtocolStruct() {
        assertComponentsMatch(Rgb.class, Color.class);
        assertComponentsMatch(Host.class, HostAddress.class);
        assertComponentsMatch(AssetRef.class, Asset.class);
    }

    @Test
    void anUnrotatedBlockIsSpelledOneWay() {
        assertEquals(RotationSteps.of(QuarterTurn.NONE, QuarterTurn.NONE, QuarterTurn.NONE),
            RotationSteps.NONE);
        assertEquals(RotationSteps.of(QuarterTurn.NINETY, QuarterTurn.NONE, QuarterTurn.NONE),
            RotationSteps.yaw(QuarterTurn.NINETY));
    }

    @Test
    void aRotationPrintsTheAnglesAnAssertionReports() {
        assertEquals("yaw=0 pitch=0 roll=0", RotationSteps.NONE.toString());
        assertEquals("yaw=90 pitch=180 roll=270",
            RotationSteps.of(QuarterTurn.NINETY, QuarterTurn.ONE_EIGHTY, QuarterTurn.TWO_SEVENTY)
                .toString());
    }

    private static void assertComponentsMatch(Class<?> value, Class<?> struct) {
        Set<String> components = new LinkedHashSet<>();
        for (RecordComponent component : value.getRecordComponents()) {
            components.add(component.getName());
        }
        Set<String> fields = new LinkedHashSet<>();
        for (Field field : struct.getDeclaredFields()) {
            if (Modifier.isPublic(field.getModifiers()) && !Modifier.isStatic(field.getModifiers())) {
                fields.add(field.getName());
            }
        }
        assertEquals(fields, components, value.getSimpleName() + " no longer names the same fields"
            + " as " + struct.getSimpleName() + ". A field added on the protocol side would"
            + " otherwise be dropped silently by the conversion, which only copies what it knows"
            + " about. Expected " + fields + " but the record has "
            + Arrays.toString(value.getRecordComponents()) + ".");
    }
}
