package net.haro0.hytale.hyunit.commands;

import com.hypixel.hytale.server.core.command.system.AbstractCommand;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import net.haro0.hytale.hyunit.world.WorldTickers;
import org.checkerframework.checker.nullness.compatqual.NonNullDecl;
import org.checkerframework.checker.nullness.compatqual.NullableDecl;

import java.util.concurrent.CompletableFuture;

public class Speedup extends AbstractCommand {

    private static final int TICKS = 30 * 60 * 5;

    protected Speedup() {
        super("speedup", "");
    }

    @NullableDecl
    @Override
    protected CompletableFuture<Void> execute(@NonNullDecl CommandContext var1) {
        var world = var1.senderAsPlayerRef().getStore().getExternalData().getWorld();

        WorldTickers.of(world).stepTicks(TICKS);

        return null;
    }
}
