package net.haro0.hytale.hyunit.commands;

import com.hypixel.hytale.server.core.command.system.AbstractCommand;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import net.haro0.hytale.hyunit.world.WorldWrapper;
import org.checkerframework.checker.nullness.compatqual.NonNullDecl;
import org.checkerframework.checker.nullness.compatqual.NullableDecl;

import java.util.concurrent.CompletableFuture;

public class Speedup extends AbstractCommand {

    protected Speedup() {
        super("speedup", "");
    }

    @NullableDecl
    @Override
    protected CompletableFuture<Void> execute(@NonNullDecl CommandContext var1) {

        var wrapper = new WorldWrapper(var1.senderAsPlayerRef().getStore().getExternalData().getWorld());

        wrapper.speedup(30 * 60 * 5, 1f/30f);

        return null;
    }
}
