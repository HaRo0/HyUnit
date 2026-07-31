package net.haro0.hytale.hyunit.calibration.auth;

import com.hypixel.hytale.plugin.early.ClassTransformer;
import lombok.SneakyThrows;
import org.checkerframework.checker.nullness.compatqual.NonNullDecl;
import org.checkerframework.checker.nullness.compatqual.NullableDecl;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Routes the two auth-mode decisions in {@code InitialPacketHandler} through
 * {@link BotConnections}, so a simulated player can complete the development login while a server
 * runs in {@code authenticated} mode for real clients.
 *
 * <p>Installed by {@link RealClientAccess}, never by the published agent. See
 * {@link BotConnections} for why it lives in this module.
 *
 * <p>{@code InitialPacketHandler} reads the mode once when it receives {@code Connect} and again
 * when it receives {@code InsecurePlayerOptions}; both reads are
 * {@code Options.getOptionSet().valueOf(Options.AUTH_MODE)}. This inserts a call directly after
 * each, taking the value the server would have used and returning the value it should use. Nothing
 * else about the login is altered.
 */
public class AuthModeTransformer implements ClassTransformer {

    private static final String TARGET_CLASS =
        "com/hypixel/hytale/server/core/io/handlers/InitialPacketHandler";
    private static final String OPTIONS = "com/hypixel/hytale/server/core/Options";
    private static final String AUTH_MODE_FIELD = "AUTH_MODE";
    private static final String VALUE_OF = "valueOf";

    private static final String HOOK =
        "net/haro0/hytale/hyunit/calibration/auth/BotConnections";
    private static final String ON_CONNECT = "onConnect";
    private static final String ON_CONNECT_DESC =
        "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;";
    private static final String ON_OPTIONS = "onInsecureOptions";
    private static final String ON_OPTIONS_DESC =
        "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;";

    private static final String HANDLE = "handle";
    private static final String CONNECT_DESC =
        "(Lcom/hypixel/hytale/protocol/packets/connection/Connect;)V";
    private static final String INSECURE_OPTIONS_DESC =
        "(Lcom/hypixel/hytale/protocol/packets/connection/InsecurePlayerOptions;)V";

    @SneakyThrows
    @NullableDecl
    @Override
    public byte[] transform(@NonNullDecl String name, @NonNullDecl String internalName,
                            @NonNullDecl byte[] classBytes) {
        if (!TARGET_CLASS.equals(internalName)) {
            return null;
        }

        ClassReader reader = new ClassReader(classBytes);
        ClassNode node = new ClassNode();
        reader.accept(node, 0);

        boolean modified = false;
        for (MethodNode method : node.methods) {
            if (!HANDLE.equals(method.name)) {
                continue;
            }
            boolean onConnect = CONNECT_DESC.equals(method.desc);
            if (!onConnect && !INSECURE_OPTIONS_DESC.equals(method.desc)) {
                continue;
            }

            MethodInsnNode read = findAuthModeRead(method);
            if (read == null) {
                continue;
            }

            // The value is on the stack here, ahead of the cast the original code applies to it.
            InsnList hook = new InsnList();
            hook.add(new VarInsnNode(Opcodes.ALOAD, 0));
            if (onConnect) {
                hook.add(new VarInsnNode(Opcodes.ALOAD, 1));
                hook.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOK, ON_CONNECT,
                    ON_CONNECT_DESC, false));
            } else {
                hook.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOK, ON_OPTIONS,
                    ON_OPTIONS_DESC, false));
            }
            method.instructions.insert(read, hook);
            modified = true;
        }

        if (!modified) {
            throw new IllegalStateException("HyUnit could not find the auth-mode reads in "
                + internalName + "; the server's login flow has changed and AuthModeTransformer "
                + "needs updating.");
        }

        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    /** Finds the {@code valueOf} call that reads {@code Options.AUTH_MODE}. */
    private static MethodInsnNode findAuthModeRead(MethodNode method) {
        for (AbstractInsnNode insn : method.instructions) {
            if (!(insn instanceof FieldInsnNode field)
                || field.getOpcode() != Opcodes.GETSTATIC
                || !OPTIONS.equals(field.owner)
                || !AUTH_MODE_FIELD.equals(field.name)) {
                continue;
            }
            for (AbstractInsnNode next = field.getNext(); next != null; next = next.getNext()) {
                if (next instanceof MethodInsnNode call && VALUE_OF.equals(call.name)) {
                    return call;
                }
            }
        }
        return null;
    }
}
