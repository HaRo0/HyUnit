package net.haro0.hytale.hyunit.testkit.player;

import com.hypixel.hytale.protocol.PlayerSkin;
import net.haro0.hytale.hyunit.testkit.units.Skin;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Covers the twenty-slot skin conversion, in both directions.
 *
 * <p>Sits in {@code testkit.player} to reach the package-private converters.
 *
 * <p>This exists because a dropped slot is otherwise invisible. Every field of the wire form is
 * nullable, so a conversion that copied half of them would still produce a valid login, the player
 * would simply render without those pieces, and the whole suite would stay green. Nothing else in
 * the build would notice.
 */
class SkinTest {

    private static final String[] SLOTS = {
        "bodyCharacteristic", "underwear", "face", "eyes",
        "ears", "mouth", "facialHair", "haircut",
        "eyebrows", "pants", "overpants", "undertop",
        "overtop", "shoes", "headAccessory", "faceAccessory",
        "earAccessory", "skinFeature", "gloves", "cape"
    };

    @Test
    void everySlotSurvivesBothDirections() throws Exception {
        Skin.Builder builder = Skin.builder();
        for (String slot : SLOTS) {
            Skin.Builder.class.getMethod(slot, String.class).invoke(builder, "value-" + slot);
        }
        Skin original = builder.build();

        PlayerSkin wire = BotSession.toProtocol(original);
        for (String slot : SLOTS) {
            assertEquals("value-" + slot, PlayerSkin.class.getField(slot).get(wire),
                "Slot " + slot + " was dropped on the way to the wire. Every wire slot is"
                    + " nullable, so a dropped one renders as nothing and fails nothing else.");
        }

        Skin back = BotSession.fromProtocol(wire);
        for (String slot : SLOTS) {
            assertEquals("value-" + slot, Skin.class.getMethod(slot).invoke(back),
                "Slot " + slot + " was dropped on the way back from the wire.");
        }
        assertEquals(original, back);
    }

    @Test
    void nullConvertsToNullBothWays() {
        assertNull(BotSession.toProtocol((Skin) null));
        assertNull(BotSession.fromProtocol((PlayerSkin) null));
    }

    @Test
    void theSlotsAreExactlyTheWireFields() {
        Set<String> readers = new TreeSet<>();
        for (Method method : Skin.class.getDeclaredMethods()) {
            if (Modifier.isPublic(method.getModifiers()) && method.getParameterCount() == 0
                && method.getReturnType() == String.class
                && !method.getName().equals("toString")) {
                readers.add(method.getName());
            }
        }
        Set<String> fields = new TreeSet<>();
        for (Field field : PlayerSkin.class.getDeclaredFields()) {
            if (Modifier.isPublic(field.getModifiers())
                && !Modifier.isStatic(field.getModifiers())) {
                fields.add(field.getName());
            }
        }
        assertEquals(fields, readers, "Skin no longer names the same slots as the wire form. A slot"
            + " Hytale adds would otherwise be unrepresentable with nothing saying so.");
    }

    @Test
    void theDefaultSkinStillSendsWhatItAlwaysHas() {
        PlayerSkin wire = BotSession.toProtocol(BotSession.defaultSkin());
        Set<String> populated = new LinkedHashSet<>();
        for (String slot : SLOTS) {
            try {
                if (PlayerSkin.class.getField(slot).get(wire) != null) {
                    populated.add(slot);
                }
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
        assertEquals(Set.of("bodyCharacteristic", "underwear", "face", "ears", "mouth", "haircut",
            "eyebrows", "eyes", "pants", "overpants", "undertop", "overtop", "shoes"), populated,
            "The default skin populates a different set of slots than it used to, so the login"
                + " sends something other than what it sent before this change.");
    }
}
