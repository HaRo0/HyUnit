package net.haro0.hytale.hyunit.testkit.player;

import com.hypixel.hytale.protocol.Packet;
import com.hypixel.hytale.protocol.packets.player.PointToolCreate;
import com.hypixel.hytale.protocol.packets.player.PointToolDelete;
import com.hypixel.hytale.protocol.packets.player.PointToolDuplicate;
import com.hypixel.hytale.protocol.packets.player.PointToolEquip;
import com.hypixel.hytale.protocol.packets.player.PointToolMove;
import com.hypixel.hytale.protocol.packets.player.PointToolMultiMove;
import com.hypixel.hytale.protocol.packets.player.PointToolRotate;
import com.hypixel.hytale.protocol.packets.player.PointToolSelect;
import com.hypixel.hytale.protocol.packets.player.PointToolSetShape;
import lombok.RequiredArgsConstructor;
import net.haro0.hytale.hyunit.testkit.Sends;
import net.haro0.hytale.hyunit.testkit.Uncalibrated;

/**
 * The 9 point tool packets this build's server accepts, one typed send each.
 *
 * <p>Reached from {@code TestPlayer.pointTools()}.
 *
 * <p>Generated from {@code PacketRegistry} and never hand-edited: a guard test compares this
 * file to what the generator emits, so an edit here fails the build. Adding a modelled action
 * means teaching the generator to emit this class as an abstract {@code BotPointToolSends}
 * and hand-writing a {@code BotPointTool} subclass, which regeneration then leaves alone.
 *
 * <p>Regeneration is manual, so a Hytale update that adds, removes or renames a point tool
 * packet arrives as a reviewable diff rather than as a silently different published API.
 *
 * <p>Every method names a packet <em>type</em> and never a field. When Hytale renames or drops
 * a field, the caller's own packet construction stops compiling, which is where that breakage
 * belongs; the testkit does not quietly keep sending something else.
 */
@Uncalibrated(area = "point-tools")
@RequiredArgsConstructor
public final class BotPointTool {

    private final TestPlayer player;

    /**
     * Sends {@code PointToolCreate} (to-server id 510) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the point tool actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code PointToolCreate}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(PointToolCreate.class)
    @Uncalibrated(area = "point-tools")
    public TestPlayer create(PointToolCreate packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code PointToolDelete} (to-server id 515) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the point tool actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code PointToolDelete}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(PointToolDelete.class)
    @Uncalibrated(area = "point-tools")
    public TestPlayer delete(PointToolDelete packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code PointToolDuplicate} (to-server id 514) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the point tool actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code PointToolDuplicate}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(PointToolDuplicate.class)
    @Uncalibrated(area = "point-tools")
    public TestPlayer duplicate(PointToolDuplicate packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code PointToolEquip} (to-server id 516) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the point tool actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code PointToolEquip}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(PointToolEquip.class)
    @Uncalibrated(area = "point-tools")
    public TestPlayer equip(PointToolEquip packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code PointToolMove} (to-server id 511) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the point tool actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code PointToolMove}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(PointToolMove.class)
    @Uncalibrated(area = "point-tools")
    public TestPlayer move(PointToolMove packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code PointToolMultiMove} (to-server id 513) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the point tool actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code PointToolMultiMove}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(PointToolMultiMove.class)
    @Uncalibrated(area = "point-tools")
    public TestPlayer multiMove(PointToolMultiMove packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code PointToolRotate} (to-server id 512) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the point tool actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code PointToolRotate}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(PointToolRotate.class)
    @Uncalibrated(area = "point-tools")
    public TestPlayer rotate(PointToolRotate packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code PointToolSelect} (to-server id 517) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the point tool actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code PointToolSelect}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(PointToolSelect.class)
    @Uncalibrated(area = "point-tools")
    public TestPlayer select(PointToolSelect packet) throws Exception {
        return send(packet);
    }

    /**
     * Sends {@code PointToolSetShape} (to-server id 523) as this player.
     *
     * <p>The packet is passed through untouched. Nothing here has been checked against a
     * recording of a real client, so which fields the point tool actually
     * populates, and in what order it sends them, is the caller's to work out.
     *
     * @param packet a populated {@code PointToolSetShape}
     * @return the player, for chaining
     * @throws Exception if the connection write fails
     */
    @Sends(PointToolSetShape.class)
    @Uncalibrated(area = "point-tools")
    public TestPlayer setShape(PointToolSetShape packet) throws Exception {
        return send(packet);
    }

    private TestPlayer send(Packet packet) throws Exception {
        player.send(packet);
        return player;
    }
}
