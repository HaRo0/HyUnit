package net.haro0.hytale.hyunit.tools;

import com.hypixel.hytale.protocol.PacketRegistry;
import com.hypixel.hytale.protocol.ToClientPacket;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Emits the to-client packet tokens from {@code PacketRegistry}.
 *
 * <p>A sibling of {@link ToolSendsGenerator}, and generated for the same reason: the class is a pure
 * function of the registry — the constant name is the packet's simple name in screaming snake, the
 * value is its class literal, the label is the registry's own name string. Nothing here is
 * editorial, so hand-writing 214 constants would be a stale list by construction.
 *
 * <p>Deliberately not wired into any build task, exactly as the send generator is not: the published
 * API must not become a function of whichever Hytale jar is on the classpath, so regeneration is
 * something a human runs and then reads the diff of.
 */
public final class ToClientTokensGenerator {

    private static final String FILE = "ToClient.java";

    private ToClientTokensGenerator() {
    }

    /**
     * Writes the token class.
     *
     * @param args the output directory; defaults to the {@code hyunit.playerSourceDir} property
     * @throws IOException if the file cannot be written
     */
    public static void main(String[] args) throws IOException {
        String target = args.length > 0 ? args[0] : System.getProperty("hyunit.playerSourceDir");
        if (target == null || target.isBlank()) {
            throw new IllegalArgumentException("Pass the output directory, or set"
                + " -Dhyunit.playerSourceDir. This writes published source, so it never guesses.");
        }
        Path directory = Path.of(target);
        Files.createDirectories(directory);
        for (Map.Entry<String, String> file : generate().entrySet()) {
            Path path = directory.resolve(file.getKey());
            Files.writeString(path, file.getValue(), StandardCharsets.UTF_8);
            System.out.println("wrote " + path);
        }
    }

    /**
     * Renders the token class.
     *
     * @return file name to source text
     */
    public static Map<String, String> generate() {
        List<PacketRegistry.PacketInfo> packets = toClient();
        if (packets.isEmpty()) {
            throw new IllegalStateException("No to-client packets matched. The protocol has been"
                + " reorganised; re-read it before regenerating.");
        }
        Map<String, String> files = new LinkedHashMap<>();
        files.put(FILE, render(packets));
        return files;
    }

    private static List<PacketRegistry.PacketInfo> toClient() {
        List<PacketRegistry.PacketInfo> matched = new ArrayList<>();
        Set<String> claimed = new TreeSet<>();
        for (PacketRegistry.PacketInfo info : PacketRegistry.all().values()) {
            if (!ToClientPacket.class.isAssignableFrom(info.type())) {
                continue;
            }
            if (!claimed.add(constantName(info))) {
                throw new IllegalStateException(info.type().getName() + " yields a constant name"
                    + " another packet already claims. Two packets would share one token, so the"
                    + " naming rule has to change before regenerating.");
            }
            matched.add(info);
        }
        matched.sort(Comparator.comparing(ToClientTokensGenerator::constantName));
        return matched;
    }

    private static String render(List<PacketRegistry.PacketInfo> packets) {
        StringBuilder out = new StringBuilder();
        out.append("package net.haro0.hytale.hyunit.testkit.player;\n\n")
            .append("import com.hypixel.hytale.protocol.Packet;\n\n")
            .append("/**\n")
            .append(" * The ").append(packets.size())
            .append(" packets this build's server can send a client, one token each.\n")
            .append(" *\n")
            .append(" * <p>Naming a packet is what an inbox assertion is for, and doing it with one"
                + " of these names\n")
            .append(" * no protocol type: {@code assertOnBot(bot).received(ToClient.PING)} needs no"
                + " import at all.\n")
            .append(" * A token carries its packet's class, so a predicate over it still infers —"
                + " {@code\n")
            .append(" * received(ToClient.PING, p -> p.id == 1)} types {@code p} without the caller"
                + " naming the type.\n")
            .append(" *\n")
            .append(" * <p>This is a class rather than an enum because an enum constant cannot carry"
                + " a type argument,\n")
            .append(" * and without one a predicate's parameter degrades to {@code Object}.\n")
            .append(" *\n")
            .append(" * <p>Generated from {@code PacketRegistry} and never hand-edited: a guard test"
                + " compares this\n")
            .append(" * file to what the generator emits, so an edit here fails the build.\n")
            .append(" *\n")
            .append(" * <p>Regeneration is manual, so a Hytale update that adds, removes or renames"
                + " a to-client packet\n")
            .append(" * arrives as a reviewable diff rather than as a silently different published"
                + " API.\n")
            .append(" *\n")
            .append(" * @param <T> the packet this token stands for\n")
            .append(" */\n")
            .append("public final class ToClient<T extends Packet> {\n\n");

        for (PacketRegistry.PacketInfo packet : packets) {
            out.append("    /** The {@code ").append(packet.name()).append("} packet. */\n")
                .append("    public static final ToClient<").append(packet.type().getName())
                .append("> ").append(constantName(packet)).append(" =\n")
                .append("        new ToClient<>(").append(packet.type().getName())
                .append(".class, \"").append(packet.name()).append("\");\n\n");
        }

        out.append("    private final Class<T> type;\n")
            .append("    private final String name;\n\n")
            .append("    private ToClient(Class<T> type, String name) {\n")
            .append("        this.type = type;\n")
            .append("        this.name = name;\n")
            .append("    }\n\n")
            .append("    /**\n")
            .append("     * The packet class this token stands for.\n")
            .append("     *\n")
            .append("     * @return the packet class\n")
            .append("     */\n")
            .append("    public Class<T> type() {\n")
            .append("        return type;\n")
            .append("    }\n\n")
            .append("    /**\n")
            .append("     * The packet's name, as the registry spells it.\n")
            .append("     *\n")
            .append("     * @return the packet name\n")
            .append("     */\n")
            .append("    public String name() {\n")
            .append("        return name;\n")
            .append("    }\n")
            .append("}\n");
        return out.toString();
    }

    private static String constantName(PacketRegistry.PacketInfo info) {
        String simple = info.type().getSimpleName();
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < simple.length(); i++) {
            char c = simple.charAt(i);
            if (i > 0 && Character.isUpperCase(c) && !Character.isUpperCase(simple.charAt(i - 1))) {
                out.append('_');
            }
            out.append(Character.toUpperCase(c));
        }
        return out.toString();
    }
}
