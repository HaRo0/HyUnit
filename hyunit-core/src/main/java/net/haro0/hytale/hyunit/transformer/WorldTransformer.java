package net.haro0.hytale.hyunit.transformer;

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
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.nio.file.Files;
import java.nio.file.Path;


public class WorldTransformer implements ClassTransformer {

    private static final String TARGET_CLASS = "com/hypixel/hytale/server/core/universe/world/World";
    private static final String WORLDTICKER = "com/hypixel/hytale/server/core/universe/world/WorldTicker";
    private static final String WORLDTICKER_DESC = "L" + WORLDTICKER + ";";

    private static final String TICK = "tick";
    private static final String ORIGINAL_TICK = "originalTick";
    private static final String TICK_DESC = "(F)V";

    private static final String TICKER_FIELD = "worldTicker";
    private static final String CTOR = "<init>";

    @SneakyThrows
    @NullableDecl
    @Override
    public byte[] transform(@NonNullDecl String name, @NonNullDecl String internalName, @NonNullDecl byte[] classBytes) {
        boolean isWorld = TARGET_CLASS.equals(internalName);
        boolean isWorldTicker = WORLDTICKER.equals(internalName);

        // Nothing to do for any other class.
        if (!isWorld && !isWorldTicker) {
            return null;
        }

        ClassReader reader = new ClassReader(classBytes);
        ClassNode node = new ClassNode();
        reader.accept(node, 0);

        boolean modified = false;

        if (isWorld) {
            // Add a private WorldTicker field, initialized once per world in the constructor.
            node.fields.add(new FieldNode(Opcodes.ACC_PUBLIC, TICKER_FIELD, WORLDTICKER_DESC, null, null));
            for (MethodNode method : node.methods) {
                if (CTOR.equals(method.name)) {
                    initTickerFieldInConstructor(node, method);
                }
            }

            // Rename the existing World.tick(float) to originalTick(float), keeping its body,
            // then inject a new tick(float) that routes through the WorldTicker field.
            int originalAccess = Opcodes.ACC_PROTECTED;
            for (MethodNode method : node.methods) {
                if (TICK.equals(method.name) && TICK_DESC.equals(method.desc)) {
                    originalAccess = method.access;
                    method.name = ORIGINAL_TICK;
                    break;
                }
            }
            node.methods.add(buildInterceptTick(originalAccess));
            modified = true;
        }

        if (isWorldTicker) {
            // Inside WorldTicker only, redirect world.tick(dt) calls to world.originalTick(dt)
            // so it invokes the original logic instead of recursing through the new tick.
            for (MethodNode method : node.methods) {
                for (AbstractInsnNode insn : method.instructions) {
                    if (insn instanceof MethodInsnNode call
                            && TARGET_CLASS.equals(call.owner)
                            && TICK.equals(call.name)
                            && TICK_DESC.equals(call.desc)) {
                        call.name = ORIGINAL_TICK;
                        modified = true;
                    }
                }
            }
        }

        if (!modified) {
            return null;
        }

        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);

        return writer.toByteArray();
    }

    /**
     * Inserts {@code this.worldTicker = new WorldTicker(this);} immediately after the
     * {@code super(...)} call in the given constructor, where {@code this} is fully
     * constructed. Only constructors that chain to the superclass (not {@code this(...)})
     * are touched, so the field is initialized exactly once per construction.
     */
    private static void initTickerFieldInConstructor(ClassNode node, MethodNode ctor) {
        for (AbstractInsnNode insn : ctor.instructions) {
            if (insn instanceof MethodInsnNode call
                    && call.getOpcode() == Opcodes.INVOKESPECIAL
                    && CTOR.equals(call.name)
                    && node.superName.equals(call.owner)) {
                InsnList init = new InsnList();
                init.add(new VarInsnNode(Opcodes.ALOAD, 0)); // this (receiver for PUTFIELD)
                init.add(new TypeInsnNode(Opcodes.NEW, WORLDTICKER));
                init.add(new InsnNode(Opcodes.DUP));
                init.add(new VarInsnNode(Opcodes.ALOAD, 0)); // this (WorldTicker arg)
                init.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, WORLDTICKER, CTOR, "(L" + TARGET_CLASS + ";)V", false));
                init.add(new FieldInsnNode(Opcodes.PUTFIELD, TARGET_CLASS, TICKER_FIELD, WORLDTICKER_DESC));
                ctor.instructions.insert(call, init);
                return;
            }
        }
    }

    private static MethodNode buildInterceptTick(int access) {
        MethodNode method = new MethodNode(access, TICK, TICK_DESC, null, null);
        InsnList insns = method.instructions;

        // this.worldTicker.tick(dt);
        insns.add(new VarInsnNode(Opcodes.ALOAD, 0)); // this
        insns.add(new FieldInsnNode(Opcodes.GETFIELD, TARGET_CLASS, TICKER_FIELD, WORLDTICKER_DESC));
        insns.add(new VarInsnNode(Opcodes.FLOAD, 1)); // dt
        insns.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, WORLDTICKER, TICK, TICK_DESC, false));
        insns.add(new InsnNode(Opcodes.RETURN));

        return method;
    }
}
