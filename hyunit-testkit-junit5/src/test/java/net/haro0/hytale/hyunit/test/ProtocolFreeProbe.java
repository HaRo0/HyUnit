package net.haro0.hytale.hyunit.test;

import net.haro0.hytale.hyunit.testkit.assertions.BotAssert;
import net.haro0.hytale.hyunit.testkit.player.Inbox;
import net.haro0.hytale.hyunit.testkit.player.TestPlayer;
import net.haro0.hytale.hyunit.testkit.player.ToClient;
import net.haro0.hytale.hyunit.testkit.player.UiValue;
import net.haro0.hytale.hyunit.testkit.units.AssetRef;
import net.haro0.hytale.hyunit.testkit.units.ButtonState;
import net.haro0.hytale.hyunit.testkit.units.DisconnectKind;
import net.haro0.hytale.hyunit.testkit.units.Host;
import net.haro0.hytale.hyunit.testkit.units.LeaveReason;
import net.haro0.hytale.hyunit.testkit.units.MouseButton;
import net.haro0.hytale.hyunit.testkit.units.PageEvent;
import net.haro0.hytale.hyunit.testkit.units.PongKind;
import net.haro0.hytale.hyunit.testkit.units.QuarterTurn;
import net.haro0.hytale.hyunit.testkit.units.Rgb;
import net.haro0.hytale.hyunit.testkit.units.RotationSteps;
import net.haro0.hytale.hyunit.testkit.units.SceneUpdate;
import net.haro0.hytale.hyunit.testkit.units.Skin;
import net.haro0.hytale.hyunit.testkit.units.SmartMove;
import net.haro0.hytale.hyunit.testkit.units.StackAction;
import net.haro0.hytale.hyunit.testkit.units.StreamKind;
import net.haro0.hytale.hyunit.testkit.units.Visibility;
import net.haro0.hytale.hyunit.testkit.units.WindowKind;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static net.haro0.hytale.hyunit.testkit.assertions.HyUnitAssertions.assertOnBot;
import static net.haro0.hytale.hyunit.testkit.assertions.HyUnitAssertions.assertOnServer;

/**
 * What a modder can write without importing anything from {@code com.hypixel}.
 *
 * <p>This is the only artefact that carries the change's actual promise. The leak allow-list is a
 * ratchet that keeps score over signatures, and no rendering of a signature can answer the question
 * that matters — whether a caller can supply an argument without naming a protocol type.
 * {@code PacketAssert.satisfies} mentions {@code Packet} in a type-parameter bound and is perfectly
 * usable; {@code has(Class)} mentions it too and is not. Only compiling real call sites tells them
 * apart.
 *
 * <p>Nothing here runs. Compilation is the assertion, so the methods sit behind a condition that is
 * never true and no server is ever booted. A companion test reads this file's source text and fails
 * if a {@code com.hypixel} reference ever appears, because otherwise the probe could not fail after
 * its first commit.
 */
final class ProtocolFreeProbe {

    private ProtocolFreeProbe() {
    }

    static void everyRetypedSend(TestPlayer bot) throws Exception {
        if (bot == null) {
            return;
        }
        bot.interaction().click(MouseButton.LEFT, ButtonState.PRESSED, null);
        bot.interaction().clickBlock(1, 2, 3, MouseButton.RIGHT, ButtonState.RELEASED);
        bot.inventory().inventoryAction(-1, StackAction.SORT, 0);
        bot.inventory().smartGiveCreativeItem("stone", 1, SmartMove.EQUIP_OR_MERGE_STACK);
        bot.inventory().smartMoveItem(-1, 0, 1, SmartMove.PUT_IN_HOTBAR_OR_BACKPACK);
        bot.media().cameraSequenceComplete(3);
        bot.media().openStream(StreamKind.VOICE);
        bot.media().requestCameraSequenceKeyframes(3, 0, 16);
        bot.media().updateMachinimaScene("p", "scene", 0f, SceneUpdate.SAVE, new byte[0]);
        bot.movement().requestNoClip(true, false);
        bot.session().configureIcePeer("session", "lu", "lp", "ru", "rp", false,
            new Host("example.net", 25599));
        bot.session().pong(1, Instant.now(), PongKind.TICK, 0);
        bot.session().pong(1, null, PongKind.RAW, 0);
        bot.session().sendDisconnect(LeaveReason.PLAYER_LEAVE, DisconnectKind.DISCONNECT);
        bot.session().setServerAccess(Visibility.FRIEND, "secret");
        bot.session().updateServerAccess(Visibility.OPEN, new Host("example.net", 25599));
        bot.session().requestAssets(new AssetRef("hash", "name"));
        bot.ui().customPageEvent(PageEvent.DISMISS, "data");
        bot.ui().openWindow(WindowKind.BASIC_CRAFTING);
        bot.ui().executePageCommand("page", "command", UiValue.of(1));
        bot.ui().executePageCommand("page", "command", UiValue.ofList("T", UiValue.of("x")));
        bot.ui().executePageCommand("page", "command",
            UiValue.ofObject("O", Map.of("k", UiValue.ofByte(255))));
        bot.worldMap().createMapMarker(1f, 2f, "name", "image", new Rgb(255, 0, 0), true);

        Skin skin = Skin.builder().haircut("Witch.Black").build();
        bot.session().skin(skin);
        bot.session().skin(skin.toBuilder().cape("Cape.Red").build());
    }

    static void everySkinReader(UUID uuid) {
        Skin cached = net.haro0.hytale.hyunit.testkit.player.BotSession.cachedSkin(uuid)
            .orElseGet(net.haro0.hytale.hyunit.testkit.player.BotSession::defaultSkin);
        String haircut = cached.haircut();
        if (haircut == null) {
            throw new IllegalStateException();
        }
    }

    static void everyTokenForm(TestPlayer bot) {
        if (bot == null) {
            return;
        }
        Inbox inbox = bot.inbox();
        inbox.of(ToClient.PING);
        inbox.has(ToClient.PING);
        inbox.last(ToClient.PING);
        inbox.await(ToClient.PING, Duration.ofSeconds(1));
        inbox.await(ToClient.PING, packet -> packet.id == 1, Duration.ofSeconds(1));
        inbox.awaitCount(ToClient.PING, 2, Duration.ofSeconds(1));

        BotAssert assertion = assertOnBot(bot);
        assertion.received(ToClient.PING)
            .receivedExactly(ToClient.PING, 1)
            .neverReceived(ToClient.SERVER_DISCONNECT)
            .received(ToClient.PING, packet -> packet.id == 1);
        assertion.lastReceived(ToClient.PING).satisfies(packet -> packet.id == 1);
    }

    static void theReadSide(TestPlayer bot) {
        if (bot == null) {
            return;
        }
        assertOnServer(bot).joined();
        assertOnServer(TestPlayerWorld.world())
            .block(1, 2, 3)
            .hasRotation(RotationSteps.yaw(QuarterTurn.NINETY));
        assertOnServer(TestPlayerWorld.world())
            .block(1, 2, 3)
            .hasRotation(RotationSteps.of(QuarterTurn.NONE, QuarterTurn.NONE, QuarterTurn.NONE));
    }

    private static final class TestPlayerWorld {
        private static net.haro0.hytale.hyunit.testkit.world.TestWorld world() {
            return null;
        }
    }
}
