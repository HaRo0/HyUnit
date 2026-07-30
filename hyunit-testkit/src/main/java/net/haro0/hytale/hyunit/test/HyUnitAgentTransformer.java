package net.haro0.hytale.hyunit.test;

import com.hypixel.hytale.plugin.early.ClassTransformer;
import net.haro0.hytale.hyunit.transformer.AuthModeTransformer;
import net.haro0.hytale.hyunit.transformer.WorldTransformer;

import java.lang.instrument.ClassFileTransformer;
import java.security.ProtectionDomain;

/**
 * Bridges the production {@link WorldTransformer} (an early-plugin
 * {@code ClassTransformer}) onto the {@link java.lang.instrument} API so the
 * exact same World/WorldTicker bytecode rewrite can be applied in-process, on the
 * system classloader, during tests. Running on a single classloader is what lets
 * test code reference {@code World}/{@code WorldTicker} directly.
 */
public final class HyUnitAgentTransformer implements ClassFileTransformer {

    private final ClassTransformer[] delegates = {
        new WorldTransformer(),
        new AuthModeTransformer(),
    };

    @Override
    public byte[] transform(ClassLoader loader, String internalName, Class<?> classBeingRedefined,
                            ProtectionDomain protectionDomain, byte[] classfileBuffer) {
        if (internalName == null) {
            return null;
        }
        try {
            // The transformers key on the slashed internal name and return null when unchanged.
            String name = internalName.replace('/', '.');
            for (ClassTransformer delegate : delegates) {
                byte[] transformed = delegate.transform(name, internalName, classfileBuffer);
                if (transformed != null) {
                    return transformed;
                }
            }
            return null;
        } catch (Throwable t) {
            // A throwing ClassFileTransformer is silently ignored by the JVM (the class loads
            // untransformed), which is hard to diagnose — so surface it loudly.
            System.err.println("[HyUnit][agent] FAILED to transform " + internalName + ": " + t);
            t.printStackTrace();
            return null;
        }
    }
}
