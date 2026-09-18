package net.haro0.hytale.hyunit.test;

import com.hypixel.hytale.protocol.packets.player.PointToolEquip;
import net.haro0.hytale.hyunit.testkit.TestServer;
import net.haro0.hytale.hyunit.testkit.player.TestPlayer;
import net.haro0.hytale.hyunit.testkit.world.TestWorld;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Covers the sends the 2026-09-01 protocol update added, to the only depth calibration allows:
 * the server accepts them and does not hang up.
 *
 * <p>That is a weaker claim than it looks, and deliberately so — none of these is calibrated, so
 * nothing here says the wire shape matches what a real client sends. What it does catch is the
 * failure these sends are actually exposed to: a field the server rejects, or a packet id that
 * moved, either of which disconnects the bot rather than failing quietly. It caught one on the first
 * run: {@code configureIcePeer} disconnects the bot whatever it carries, which is recorded on the
 * send itself and is not provoked here — deliberately raising a server-side exception would be a
 * poor neighbour in a suite that shares one server.
 *
 * <p>{@code pointTools()} is represented by one packet rather than all nine. The other eight carry
 * ids for points that do not exist on a fresh world, so sending them would assert against invented
 * state; {@code PointToolEquip} carries a single boolean and needs none.
 */
class UpdatedSendsTest extends HytaleServerTest {

    @Test
    void theNewCoreSendsAreAcceptedByTheServer(TestServer server, TestWorld world) throws Exception {
        try (TestPlayer player = server.join("Updater")) {
            player.movement().requestNoClip(true, false);
            player.movement().requestNoClip(false, false);
            player.media().cameraSequenceComplete(0);
            player.media().requestCameraSequenceKeyframes(0, 0, 8);
            world.step(20);

            assertTrue(player.onServer().joined(),
                "the sends added by the protocol update should not disconnect the player; inbound="
                    + player.inbox().names());
        }
    }

    @Test
    void thePointToolFacadeReachesTheWire(TestServer server, TestWorld world) throws Exception {
        try (TestPlayer player = server.join("Pointer")) {
            PointToolEquip equip = new PointToolEquip();
            equip.active = true;
            player.pointTools().equip(equip);

            equip.active = false;
            player.pointTools().equip(equip);
            world.step(20);

            assertTrue(player.onServer().joined(),
                "the point tool facade should not disconnect the player; inbound="
                    + player.inbox().names());
        }
    }
}
