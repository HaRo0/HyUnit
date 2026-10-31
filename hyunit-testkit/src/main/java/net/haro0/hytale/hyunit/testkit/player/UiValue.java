package net.haro0.hytale.hyunit.testkit.player;

import com.hypixel.hytale.protocol.FormattedMessage;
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

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * A value a server-defined UI page or HUD widget carries, for {@link BotUi#executePageCommand} and
 * {@link BotUi#executeHudCommand}.
 *
 * <p>The protocol models this as eighteen wrapper classes over a value each. That is a tagged
 * union, so this is eighteen factories rather than a builder: there is nothing to build, only a
 * choice of which of the eighteen a value is.
 *
 * <p>Six widths overload cleanly on their Java type. Ten others cannot — eight of the eighteen are
 * integer widths, and Java has no distinct type for an unsigned short or a signed byte — so they are
 * named. Each named factory that narrows validates its range rather than casting, for the reason
 * {@link net.haro0.hytale.hyunit.testkit.units.Rgb} records: a silent cast turns 256 into 0.
 *
 * <p>This lives beside the facade rather than in {@code units} because it is spoken by exactly one
 * method and by nothing on the read side, and because keeping its discriminator private means the
 * conversion has to be reachable from {@link BotUi} without publishing anything — which only
 * same-package access allows.
 */
public final class UiValue {

    private final Kind kind;
    private final Object value;

    private UiValue(Kind kind, Object value) {
        this.kind = kind;
        this.value = value;
    }

    /**
     * A text value.
     *
     * @param value the text
     * @return the value
     */
    public static UiValue of(String value) {
        return new UiValue(Kind.STRING, Objects.requireNonNull(value, "value"));
    }

    /**
     * A boolean value.
     *
     * @param value the flag
     * @return the value
     */
    public static UiValue of(boolean value) {
        return new UiValue(Kind.BOOL, value);
    }

    /**
     * A signed 32-bit value.
     *
     * @param value the number
     * @return the value
     */
    public static UiValue of(int value) {
        return new UiValue(Kind.INT, value);
    }

    /**
     * A signed 64-bit value.
     *
     * @param value the number
     * @return the value
     */
    public static UiValue of(long value) {
        return new UiValue(Kind.LONG, value);
    }

    /**
     * A single-precision value.
     *
     * @param value the number
     * @return the value
     */
    public static UiValue of(float value) {
        return new UiValue(Kind.FLOAT, value);
    }

    /**
     * A double-precision value.
     *
     * @param value the number
     * @return the value
     */
    public static UiValue of(double value) {
        return new UiValue(Kind.DOUBLE, value);
    }

    /**
     * An unsigned 8-bit value.
     *
     * @param value the number, 0-255
     * @return the value
     * @throws IllegalArgumentException if the number is out of range
     */
    public static UiValue ofByte(int value) {
        return new UiValue(Kind.BYTE, (byte) range(value, 0, 255, "byte"));
    }

    /**
     * A signed 8-bit value.
     *
     * @param value the number, -128 to 127
     * @return the value
     * @throws IllegalArgumentException if the number is out of range
     */
    public static UiValue ofSignedByte(int value) {
        return new UiValue(Kind.SBYTE, (byte) range(value, -128, 127, "signed byte"));
    }

    /**
     * A signed 16-bit value.
     *
     * @param value the number, -32768 to 32767
     * @return the value
     * @throws IllegalArgumentException if the number is out of range
     */
    public static UiValue ofShort(int value) {
        return new UiValue(Kind.SHORT, (short) range(value, -32768, 32767, "short"));
    }

    /**
     * An unsigned 16-bit value.
     *
     * @param value the number, 0-65535
     * @return the value
     * @throws IllegalArgumentException if the number is out of range
     */
    public static UiValue ofUnsignedShort(int value) {
        return new UiValue(Kind.USHORT, (short) range(value, 0, 65535, "unsigned short"));
    }

    /**
     * An unsigned 32-bit value.
     *
     * @param value the number, 0 to 4294967295
     * @return the value
     * @throws IllegalArgumentException if the number is out of range
     */
    public static UiValue ofUnsignedInt(long value) {
        return new UiValue(Kind.UINT, (int) range(value, 0L, 4_294_967_295L, "unsigned int"));
    }

    /**
     * An unsigned 64-bit value, carried as the bit pattern the wire holds.
     *
     * @param value the number
     * @return the value
     */
    public static UiValue ofUnsignedLong(long value) {
        return new UiValue(Kind.ULONG, value);
    }

    /**
     * An enumerated value, identified by its ordinal on the wire.
     *
     * @param value the ordinal
     * @return the value
     */
    public static UiValue ofEnum(long value) {
        return new UiValue(Kind.ENUM, value);
    }

    /**
     * A reference to a command the page exposes.
     *
     * @param commandId the command
     * @return the value
     */
    public static UiValue ofCommand(String commandId) {
        return new UiValue(Kind.COMMAND, Objects.requireNonNull(commandId, "commandId"));
    }

    /**
     * A list of values, all of one named type.
     *
     * @param itemTypeName the type the items share
     * @param items the items
     * @return the value
     */
    public static UiValue ofList(String itemTypeName, UiValue... items) {
        Objects.requireNonNull(itemTypeName, "itemTypeName");
        Objects.requireNonNull(items, "items");
        return new UiValue(Kind.LIST, new Object[] {itemTypeName, items.clone()});
    }

    /**
     * A named object with properties.
     *
     * @param typeName the object's type
     * @param properties the properties, by name
     * @return the value
     */
    public static UiValue ofObject(String typeName, Map<String, UiValue> properties) {
        Objects.requireNonNull(typeName, "typeName");
        Objects.requireNonNull(properties, "properties");
        return new UiValue(Kind.OBJECT, new Object[] {typeName, new LinkedHashMap<>(properties)});
    }

    /**
     * A colour with an alpha channel.
     *
     * @param color the colour
     * @param alpha the alpha channel, 0-255
     * @return the value
     * @throws IllegalArgumentException if the alpha is out of range
     */
    public static UiValue ofColor(Rgb color, int alpha) {
        Objects.requireNonNull(color, "color");
        return new UiValue(Kind.COLOR, new Object[] {color, (byte) range(alpha, 0, 255, "alpha")});
    }

    /**
     * A message, carried as plain text.
     *
     * <p>The wire form is a formatted message with styling, children and translation parameters.
     * Only its raw text is reachable here, because the rest would mean publishing the protocol
     * struct, and how a page uses the styling has not been recorded.
     *
     * @param text the text
     * @return the value
     */
    public static UiValue ofMessage(String text) {
        return new UiValue(Kind.MESSAGE, Objects.requireNonNull(text, "text"));
    }

    /**
     * The wire form of a value. The one hand-written mapping in this direction: the protocol side is
     * a class hierarchy with no {@code fromValue} to convert through.
     */
    static UIDataValue toProtocol(UiValue value) {
        if (value == null) {
            return null;
        }
        return switch (value.kind) {
            case STRING -> {
                UIStringDataValue wire = new UIStringDataValue();
                wire.value = (String) value.value;
                yield wire;
            }
            case BOOL -> {
                UIBoolDataValue wire = new UIBoolDataValue();
                wire.value = (Boolean) value.value;
                yield wire;
            }
            case INT -> {
                UIIntDataValue wire = new UIIntDataValue();
                wire.value = (Integer) value.value;
                yield wire;
            }
            case LONG -> {
                UILongDataValue wire = new UILongDataValue();
                wire.value = (Long) value.value;
                yield wire;
            }
            case FLOAT -> {
                UIFloatDataValue wire = new UIFloatDataValue();
                wire.value = (Float) value.value;
                yield wire;
            }
            case DOUBLE -> {
                UIDoubleDataValue wire = new UIDoubleDataValue();
                wire.value = (Double) value.value;
                yield wire;
            }
            case BYTE -> {
                UIByteDataValue wire = new UIByteDataValue();
                wire.value = (Byte) value.value;
                yield wire;
            }
            case SBYTE -> {
                UISByteDataValue wire = new UISByteDataValue();
                wire.value = (Byte) value.value;
                yield wire;
            }
            case SHORT -> {
                UIShortDataValue wire = new UIShortDataValue();
                wire.value = (Short) value.value;
                yield wire;
            }
            case USHORT -> {
                UIUShortDataValue wire = new UIUShortDataValue();
                wire.value = (Short) value.value;
                yield wire;
            }
            case UINT -> {
                UIUIntDataValue wire = new UIUIntDataValue();
                wire.value = (Integer) value.value;
                yield wire;
            }
            case ULONG -> {
                UIULongDataValue wire = new UIULongDataValue();
                wire.value = (Long) value.value;
                yield wire;
            }
            case ENUM -> {
                UIEnumDataValue wire = new UIEnumDataValue();
                wire.value = (Long) value.value;
                yield wire;
            }
            case COMMAND -> {
                UICommandDataValue wire = new UICommandDataValue();
                wire.commandId = (String) value.value;
                yield wire;
            }
            case LIST -> {
                Object[] parts = (Object[]) value.value;
                UiValue[] items = (UiValue[]) parts[1];
                UIListDataValue wire = new UIListDataValue();
                wire.itemTypeName = (String) parts[0];
                wire.items = new UIDataValue[items.length];
                for (int i = 0; i < items.length; i++) {
                    wire.items[i] = toProtocol(items[i]);
                }
                yield wire;
            }
            case OBJECT -> {
                Object[] parts = (Object[]) value.value;
                @SuppressWarnings("unchecked")
                Map<String, UiValue> properties = (Map<String, UiValue>) parts[1];
                UIObjectDataValue wire = new UIObjectDataValue();
                wire.typeName = (String) parts[0];
                wire.properties = new LinkedHashMap<>();
                properties.forEach((name, item) -> wire.properties.put(name, toProtocol(item)));
                yield wire;
            }
            case COLOR -> {
                Object[] parts = (Object[]) value.value;
                Rgb color = (Rgb) parts[0];
                yield new UIColorDataValue((byte) color.red(), (byte) color.green(),
                    (byte) color.blue(), (Byte) parts[1]);
            }
            case MESSAGE -> {
                FormattedMessage message = new FormattedMessage();
                message.rawText = (String) value.value;
                yield new UIFormattedMessageDataValue(message);
            }
        };
    }

    @Override
    public String toString() {
        return kind + "(" + describe() + ")";
    }

    private String describe() {
        if (value instanceof Object[] parts) {
            return String.valueOf(parts[0]);
        }
        return String.valueOf(value);
    }

    private static long range(long value, long low, long high, String what) {
        if (value < low || value > high) {
            throw new IllegalArgumentException("Value " + value + " is outside the range of a "
                + what + " (" + low + " to " + high + ").");
        }
        return value;
    }

    private enum Kind {
        STRING, BOOL, INT, LONG, FLOAT, DOUBLE, BYTE, SBYTE, SHORT, USHORT, UINT, ULONG, ENUM,
        COMMAND, LIST, OBJECT, COLOR, MESSAGE
    }
}
