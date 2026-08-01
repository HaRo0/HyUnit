package net.haro0.hytale.hyunit.testkit.player;

import com.hypixel.hytale.protocol.Color;
import com.hypixel.hytale.protocol.Packet;
import com.hypixel.hytale.protocol.packets.player.RemoveMapMarker;
import com.hypixel.hytale.protocol.packets.worldmap.CreateUserMarker;
import com.hypixel.hytale.protocol.packets.worldmap.TeleportToWorldMapMarker;
import com.hypixel.hytale.protocol.packets.worldmap.TeleportToWorldMapPosition;
import com.hypixel.hytale.protocol.packets.worldmap.UpdateWorldMapVisible;
import net.haro0.hytale.hyunit.testkit.Sends;
import net.haro0.hytale.hyunit.testkit.Uncalibrated;
import net.haro0.hytale.hyunit.testkit.units.Rgb;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;

/**
 * The typed world map sends, reached from {@link TestPlayer#worldMap()}.
 *
 * <p>The map is two-dimensional: its positions carry an x and a z and no height, which is why
 * {@link #removeMapMarker} deletes by id rather than by position and why the server resolves a
 * height itself when teleporting.
 *
 * <p>{@link #removeMapMarker} is grouped here by subject even though its calibration area is
 * {@code interaction}: an area names the capture that retires the annotation, and the packet was
 * marked before the map surface existed.
 */
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
public final class BotWorldMap {

    private final TestPlayer player;

    /**
     * Drops a marker on the world map.
     *
     * <p>The position is the map's two horizontal axes; the map carries no height, which is why
     * there is no y here and why {@link #removeMapMarker} deletes by id rather than by position.
     *
     * @param x map x
     * @param z map z
     * @param name the marker's label
     * @param markerImage the icon to draw it with
     * @param tintColor the icon's tint, or null for the default
     * @param shared whether other players see it
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(CreateUserMarker.class)
    @Uncalibrated(area = "worldmap")
    public TestPlayer createMapMarker(float x, float z, String name, String markerImage,
                                      Rgb tintColor, boolean shared) throws Exception {
        CreateUserMarker marker = new CreateUserMarker();
        marker.x = x;
        marker.z = z;
        marker.name = name;
        marker.markerImage = markerImage;
        marker.tintColor = tintColor == null ? null : new Color((byte) tintColor.red(),
            (byte) tintColor.green(), (byte) tintColor.blue());
        marker.shared = shared;
        return send(marker);
    }

    /**
     * Deletes one of this player's map markers.
     *
     * @param markerId the marker to remove
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(RemoveMapMarker.class)
    @Uncalibrated(area = "interaction")
    public TestPlayer removeMapMarker(String markerId) throws Exception {
        RemoveMapMarker remove = new RemoveMapMarker();
        remove.markerId = markerId;
        return send(remove);
    }

    /**
     * Asks to be teleported to one of the map's markers. The server decides whether the player may.
     *
     * @param markerId the marker to travel to
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(TeleportToWorldMapMarker.class)
    @Uncalibrated(area = "worldmap")
    public TestPlayer teleportToMapMarker(String markerId) throws Exception {
        TeleportToWorldMapMarker teleport = new TeleportToWorldMapMarker();
        teleport.id = markerId;
        return send(teleport);
    }

    /**
     * Asks to be teleported to a point on the map, which the server resolves to a height itself.
     *
     * @param x map x
     * @param y map y, which is the horizontal axis this API calls z elsewhere
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(TeleportToWorldMapPosition.class)
    @Uncalibrated(area = "worldmap")
    public TestPlayer teleportToMapPosition(int x, int y) throws Exception {
        TeleportToWorldMapPosition teleport = new TeleportToWorldMapPosition();
        teleport.x = x;
        teleport.y = y;
        return send(teleport);
    }

    /**
     * Reports whether the client is showing the world map, which is how the server knows to keep
     * its map data current.
     *
     * @param visible whether the map is on screen
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(UpdateWorldMapVisible.class)
    @Uncalibrated(area = "worldmap")
    public TestPlayer worldMapVisible(boolean visible) throws Exception {
        UpdateWorldMapVisible update = new UpdateWorldMapVisible();
        update.visible = visible;
        return send(update);
    }

    private TestPlayer send(Packet packet) throws Exception {
        player.send(packet);
        return player;
    }
}
