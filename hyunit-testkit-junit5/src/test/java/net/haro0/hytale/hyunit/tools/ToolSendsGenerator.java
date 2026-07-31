package net.haro0.hytale.hyunit.tools;

import com.hypixel.hytale.protocol.Packet;
import com.hypixel.hytale.protocol.PacketRegistry;
import com.hypixel.hytale.protocol.ToServerPacket;

import javax.lang.model.SourceVersion;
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
import java.util.function.Predicate;

/**
 * Emits the generated halves of the three tooling facades from {@code PacketRegistry}.
 *
 * <p>Hytale's tooling packets are a large, flat, undocumented set that changes wholesale with the
 * game. Hand-writing 71 passthrough sends invites a stale list; generating them at build time would
 * make the published API a function of whichever Hytale jar happens to be on the classpath. So this
 * runs by hand, its output is committed, and {@code GeneratedSendsUpToDateTest} fails when the two
 * disagree — a Hytale update shows up as a diff a human reads and approves.
 *
 * <p>Run it with {@code ./gradlew :hyunit-testkit-junit5:generateToolSends}.
 */
public final class ToolSendsGenerator {

    private static final String PACKAGE = "net.haro0.hytale.hyunit.testkit.player.tools";

    private static final String ASSET_EDITOR_PACKAGE =
        "com.hypixel.hytale.protocol.packets.asseteditor";

    private static final String BUILDER_TOOLS_PACKAGE =
        "com.hypixel.hytale.protocol.packets.buildertools";

    /**
     * The trigger volume tool is the one facade with no package of its own: its packets sit among
     * the ordinary player packets and are identified by name. Everything else in that package is
     * core play and belongs on {@code TestPlayer} itself.
     */
    private static final String TRIGGER_VOLUME_PREFIX = "TriggerVolumeTool";

    private static final int MAX_LINE = 100;

    /** Names a generated method may not take, because the base class or {@code Object} owns them. */
    private static final Set<String> RESERVED = Set.of(
        "send", "player", "clone", "equals", "finalize", "getClass", "hashCode", "notify",
        "notifyAll", "toString", "wait");

    private static final List<Facade> FACADES = List.of(
        new Facade("AssetEditorTool", "assetEditor", "asset-editor", "asset editor",
            List.of("AssetEditor"),
            type -> type.getPackageName().equals(ASSET_EDITOR_PACKAGE)),
        new Facade("BuilderTool", "builderTools", "builder-tools", "builder tools",
            List.of("BuilderTools", "BuilderTool"),
            type -> type.getPackageName().equals(BUILDER_TOOLS_PACKAGE)),
        new Facade("TriggerVolumeTool", "triggerVolumes", "trigger-volumes",
            "trigger volume tool", List.of(TRIGGER_VOLUME_PREFIX),
            type -> type.getSimpleName().startsWith(TRIGGER_VOLUME_PREFIX)));

    private ToolSendsGenerator() {
    }

    /**
     * Rewrites the committed facades in place.
     *
     * @param args the output directory; defaults to the {@code hyunit.generatedDir} property
     * @throws IOException if a file cannot be written
     */
    public static void main(String[] args) throws IOException {
        String target = args.length > 0 ? args[0] : System.getProperty("hyunit.generatedDir");
        if (target == null || target.isBlank()) {
            throw new IllegalArgumentException("Pass the output directory, or set"
                + " -Dhyunit.generatedDir. This writes published source, so it never guesses.");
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
     * Renders every generated facade.
     *
     * @return file name to source text, in the order the facades are declared
     */
    public static Map<String, String> generate() {
        Map<String, String> files = new LinkedHashMap<>();
        Set<String> claimed = new TreeSet<>();
        for (Facade facade : FACADES) {
            List<PacketRegistry.PacketInfo> packets = select(facade);
            if (packets.isEmpty()) {
                throw new IllegalStateException("No to-server packets matched " + facade.type()
                    + ". The protocol has been reorganised; re-read it before regenerating.");
            }
            for (PacketRegistry.PacketInfo packet : packets) {
                if (!claimed.add(packet.type().getName())) {
                    throw new IllegalStateException(packet.type().getName()
                        + " matches more than one facade. The facades must partition the tooling"
                        + " packets, or a packet gains two names that send the same thing.");
                }
            }
            files.put(facade.type() + "Sends.java", render(facade, packets));
        }
        return files;
    }

    private static List<PacketRegistry.PacketInfo> select(Facade facade) {
        List<PacketRegistry.PacketInfo> matched = new ArrayList<>();
        for (PacketRegistry.PacketInfo info : PacketRegistry.all().values()) {
            if (ToServerPacket.class.isAssignableFrom(info.type()) && facade.selects().test(info.type())) {
                matched.add(info);
            }
        }
        matched.sort(Comparator.comparing(info -> info.type().getSimpleName()));
        return matched;
    }

    private static String render(Facade facade, List<PacketRegistry.PacketInfo> packets) {
        StringBuilder out = new StringBuilder();
        out.append("package ").append(PACKAGE).append(";\n\n");

        Set<String> imports = new TreeSet<>();
        imports.add(Packet.class.getName());
        imports.add("net.haro0.hytale.hyunit.testkit.Sends");
        imports.add("net.haro0.hytale.hyunit.testkit.player.TestPlayer");
        imports.add("net.haro0.hytale.hyunit.testkit.Uncalibrated");
        for (PacketRegistry.PacketInfo packet : packets) {
            imports.add(packet.type().getName());
        }
        for (String each : imports) {
            out.append("import ").append(each).append(";\n");
        }

        out.append("\n/**\n")
            .append(" * The ").append(packets.size()).append(" ").append(facade.subject())
            .append(" packets this build's server accepts, one typed send each.\n")
            .append(" *\n")
            .append(" * <p>Reached from {@code TestPlayer.").append(facade.accessor())
            .append("()}.\n")
            .append(" *\n")
            .append(" * <p>Generated from {@code PacketRegistry} and never hand-edited — see\n")
            .append(" * {@link ").append(facade.type()).append("} for the half that is. Regeneration is manual, so a\n")
            .append(" * Hytale update that adds, removes or renames a ").append(facade.subject())
            .append(" packet arrives as a\n")
            .append(" * reviewable diff rather than as a silently different published API.\n")
            .append(" *\n")
            .append(" * <p>Every method names a packet <em>type</em> and never a field. When Hytale renames or drops\n")
            .append(" * a field, the caller's own packet construction stops compiling, which is where that breakage\n")
            .append(" * belongs; the testkit does not quietly keep sending something else.\n")
            .append(" */\n");

        out.append("public abstract class ").append(facade.type()).append("Sends {\n\n");

        out.append("    /** The player whose connection these sends are written to. */\n")
            .append("    protected final TestPlayer player;\n\n");

        out.append("    /**\n")
            .append("     * Binds the ").append(facade.subject()).append("'s sends to a player.\n")
            .append("     *\n")
            .append("     * @param player the player the packets are sent as\n")
            .append("     */\n")
            .append("    protected ").append(facade.type()).append("Sends(TestPlayer player) {\n")
            .append("        this.player = player;\n")
            .append("    }\n\n");

        out.append("    /**\n")
            .append("     * Writes a packet and hands the player back, so a hand-written addition on\n")
            .append("     * {@link ").append(facade.type()).append("} chains exactly like a generated send.\n")
            .append("     *\n")
            .append("     * @param packet a populated to-server packet\n")
            .append("     * @return the player, for chaining\n")
            .append("     * @throws Exception if the connection write fails\n")
            .append("     */\n")
            .append("    protected final TestPlayer send(Packet packet) throws Exception {\n")
            .append("        player.send(packet);\n")
            .append("        return player;\n")
            .append("    }\n");

        Set<String> names = new TreeSet<>();
        for (PacketRegistry.PacketInfo packet : packets) {
            String simple = packet.type().getSimpleName();
            String name = methodName(facade, simple);
            if (!names.add(name)) {
                throw new IllegalStateException("Two " + facade.type() + " packets both map to "
                    + name + "(). Adjust the prefixes this facade strips.");
            }
            out.append('\n');
            appendMethod(out, facade, name, simple, packet.id());
        }

        out.append("}\n");
        return out.toString();
    }

    private static void appendMethod(StringBuilder out, Facade facade, String name, String simple,
                                     int id) {
        out.append("    /**\n")
            .append("     * Sends {@code ").append(simple).append("} (to-server id ").append(id)
            .append(") as this player.\n")
            .append("     *\n")
            .append("     * <p>The packet is passed through untouched. Nothing here has been checked against a\n")
            .append("     * recording of a real client, so which fields the ").append(facade.subject())
            .append(" actually\n")
            .append("     * populates, and in what order it sends them, is the caller's to work out.\n")
            .append("     *\n")
            .append("     * @param packet a populated {@code ").append(simple).append("}\n")
            .append("     * @return the player, for chaining\n")
            .append("     * @throws Exception if the connection write fails\n")
            .append("     */\n")
            .append("    @Sends(").append(simple).append(".class)\n")
            .append("    @Uncalibrated(area = \"").append(facade.area()).append("\")\n");

        String signature = "    public TestPlayer " + name + "(" + simple + " packet) throws Exception {";
        if (signature.length() <= MAX_LINE) {
            out.append(signature).append('\n');
        } else {
            out.append("    public TestPlayer ").append(name).append("(\n")
                .append("            ").append(simple).append(" packet) throws Exception {\n");
        }
        out.append("        return send(packet);\n")
            .append("    }\n");
    }

    private static String methodName(Facade facade, String simple) {
        String stripped = simple;
        for (String prefix : facade.prefixes()) {
            if (simple.startsWith(prefix) && simple.length() > prefix.length()) {
                stripped = simple.substring(prefix.length());
                break;
            }
        }
        String name = Character.toLowerCase(stripped.charAt(0)) + stripped.substring(1);
        if (RESERVED.contains(name) || SourceVersion.isKeyword(name) || !SourceVersion.isName(name)) {
            throw new IllegalStateException(simple + " maps to the unusable method name " + name
                + ". Give this facade an explicit name for it before regenerating.");
        }
        return name;
    }

    private record Facade(String type, String accessor, String area, String subject,
                          List<String> prefixes, Predicate<Class<?>> selects) {
    }
}
