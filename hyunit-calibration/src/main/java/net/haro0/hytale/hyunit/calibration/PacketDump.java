package net.haro0.hytale.hyunit.calibration;

import com.hypixel.hytale.protocol.Packet;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

/**
 * Describes any packet by reflection over its public fields.
 *
 * <p>Protocol classes are plain field carriers with no useful {@code toString}, and there are
 * hundreds of them. Reflecting means a calibration covers packets nobody has written code for yet,
 * and keeps working when Hytale adds or renames a field.
 */
public final class PacketDump {

    private PacketDump() {
    }

    /** The packet's simple class name, which is how calibrations group and name things. */
    public static String nameOf(Packet packet) {
        return packet.getClass().getSimpleName();
    }

    /**
     * Renders every populated field of a packet, one level deep into nested protocol objects.
     * Fields left null are reported as {@code -}, because which fields a real client bothers to
     * populate is exactly what a mock has to reproduce.
     *
     * @param packet the packet to describe
     * @return a single-line description
     */
    public static String describe(Packet packet) {
        StringBuilder out = new StringBuilder();
        for (Field field : packet.getClass().getFields()) {
            if (Modifier.isStatic(field.getModifiers())) {
                continue;
            }
            Object value;
            try {
                value = field.get(packet);
            } catch (IllegalAccessException e) {
                continue;
            }
            if (!out.isEmpty()) {
                out.append(' ');
            }
            out.append(field.getName()).append('=').append(render(value, true));
        }
        return out.isEmpty() ? "(no fields)" : out.toString();
    }

    private static String render(Object value, boolean expand) {
        if (value == null) {
            return "-";
        }
        Class<?> type = value.getClass();
        if (type.isArray()) {
            int length = Array.getLength(value);
            return length == 0 ? "[]" : "[" + length + " entries]";
        }
        if (value instanceof Number || value instanceof Boolean || value instanceof CharSequence
            || type.isEnum() || value instanceof java.util.UUID) {
            return String.valueOf(value);
        }
        if (!expand || !type.getName().startsWith("com.hypixel.hytale.protocol")) {
            return type.getSimpleName();
        }

        StringBuilder nested = new StringBuilder();
        for (Field field : type.getFields()) {
            if (Modifier.isStatic(field.getModifiers())) {
                continue;
            }
            Object inner;
            try {
                inner = field.get(value);
            } catch (IllegalAccessException e) {
                continue;
            }
            if (inner == null) {
                continue;
            }
            if (!nested.isEmpty()) {
                nested.append(',');
            }
            nested.append(field.getName()).append('=').append(render(inner, false));
        }
        return type.getSimpleName() + "{" + nested + "}";
    }
}
