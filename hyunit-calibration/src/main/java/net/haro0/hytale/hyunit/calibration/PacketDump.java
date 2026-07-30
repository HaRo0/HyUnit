package net.haro0.hytale.hyunit.calibration;

import com.hypixel.hytale.protocol.Packet;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Set;
import java.util.UUID;

/**
 * Describes any packet by reflection over its public fields, masking anything that could carry a
 * credential.
 *
 * <p>Protocol classes are plain field carriers with no useful {@code toString}, and there are
 * hundreds of them. Reflecting means a calibration covers packets nobody has written code for yet,
 * and keeps working when Hytale adds or renames a field.
 *
 * <p>Because captures are committed to the repository, rendering is <em>allowlist-or-mask</em>:
 * only shapes that cannot carry a secret render freely, and everything else renders only when its
 * field name is known benign. A credential field added by a future Hytale build is therefore masked
 * before anyone has heard of it, which a list of known-bad names cannot manage.
 */
public final class PacketDump {

    /** Stands in for a populated value that was withheld. Distinct from {@code -}, meaning null. */
    private static final String REDACTED = "REDACTED";

    /**
     * Field names whose values render in full. Everything of credential-capable shape that is not
     * named here is masked, so this list grows only by review, as real captures show which strings
     * a calibration actually needs.
     *
     * <p>Deliberately absent, and never to be added: {@code identityToken}, {@code referralData},
     * {@code accessToken}, {@code serverAuthorizationGrant}, {@code hash},
     * {@code passwordChallenge}, and every account or world {@code uuid}.
     */
    private static final Set<String> BENIGN_FIELDS = Set.of(
        "actorName", "animation", "argTypeId", "assetType", "blockParticleSetId", "buttonId",
        "chainId", "clientVersion", "command", "commandId", "cooldownId", "defaultValue",
        "description", "dropListId", "faceType", "gatherType", "gradientId", "gradientSet",
        "groupId", "icon", "id", "interactionHint", "itemId", "itemInHandId", "language",
        "markerImage", "materialName", "model", "modelVFXId", "name", "pack", "part",
        "particleSystemId", "path", "property", "sceneName", "screenEffect", "selector",
        "statusEffectIcon", "systemId", "targetNodeName", "text", "texture", "track", "trailId",
        "typeName", "usageText", "username", "utilityItemId", "value", "variable", "version",
        "volumeId");

    private PacketDump() {
    }

    /** The packet's simple class name, which is how calibrations group and name things. */
    public static String nameOf(Packet packet) {
        return packet.getClass().getSimpleName();
    }

    /**
     * Renders every populated field of a packet, one level deep into nested protocol objects.
     * Fields left null are reported as {@code -}, because which fields a real client bothers to
     * populate is exactly what a mock has to reproduce; fields that were populated but withheld are
     * reported as {@code REDACTED}, so the population counts stay honest.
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
            out.append(field.getName()).append('=').append(render(field.getName(), value, true));
        }
        return out.isEmpty() ? "(no fields)" : out.toString();
    }

    private static String render(String name, Object value, boolean expand) {
        if (value == null) {
            return "-";
        }
        Class<?> type = value.getClass();
        if (value instanceof Number || value instanceof Boolean || type.isEnum()) {
            return String.valueOf(value);
        }
        if (type.isArray()) {
            if (!BENIGN_FIELDS.contains(name)) {
                return REDACTED;
            }
            int length = Array.getLength(value);
            return length == 0 ? "[]" : "[" + length + " entries]";
        }
        if (value instanceof CharSequence || value instanceof UUID) {
            return BENIGN_FIELDS.contains(name) ? String.valueOf(value) : REDACTED;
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
            nested.append(field.getName()).append('=').append(render(field.getName(), inner, false));
        }
        return type.getSimpleName() + "{" + nested + "}";
    }
}
