package net.haro0.hytale.hyunit.testkit.player;

import com.hypixel.hytale.protocol.Packet;
import com.hypixel.hytale.protocol.packets.camera.CameraSequenceComplete;
import com.hypixel.hytale.protocol.packets.camera.RequestCameraSequenceKeyframes;
import com.hypixel.hytale.protocol.packets.camera.RequestFlyCameraMode;
import com.hypixel.hytale.protocol.packets.machinima.RequestMachinimaActorModel;
import com.hypixel.hytale.protocol.packets.machinima.SceneUpdateType;
import com.hypixel.hytale.protocol.packets.machinima.UpdateMachinimaScene;
import com.hypixel.hytale.protocol.packets.stream.StreamOpen;
import com.hypixel.hytale.protocol.packets.stream.StreamType;
import com.hypixel.hytale.protocol.packets.voice.VoiceData;
import net.haro0.hytale.hyunit.testkit.Sends;
import net.haro0.hytale.hyunit.testkit.Uncalibrated;
import net.haro0.hytale.hyunit.testkit.units.SceneUpdate;
import net.haro0.hytale.hyunit.testkit.units.StreamKind;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;

/**
 * The typed audio, video and machinima sends, reached from {@link TestPlayer#media()}.
 *
 * <p>These carry opaque payloads — Opus frames, encoded scenes — whose cadence and encoding nothing
 * observed describes. A test that sends one frame is not sending what a real client sends; that is
 * what {@code @Uncalibrated(area = "media")} on every method here records.
 */
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
public final class BotMedia {

    private final TestPlayer player;

    /**
     * Sends a frame of encoded voice chat.
     *
     * <p>The payload is Opus, and the sequence number and timestamp are the client's own — nothing
     * observed says at what cadence a client emits these or how it numbers them, so a test that
     * sends one frame is not sending what a talking player sends.
     *
     * @param sequenceNumber the frame's position in the stream
     * @param timestamp the client's timestamp for it
     * @param opusData the encoded audio
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(VoiceData.class)
    @Uncalibrated(area = "media")
    public TestPlayer voiceData(int sequenceNumber, int timestamp, byte[] opusData)
            throws Exception {
        VoiceData voice = new VoiceData();
        voice.sequenceNumber = (short) sequenceNumber;
        voice.timestamp = timestamp;
        voice.opusData = opusData;
        return send(voice);
    }

    /**
     * Opens an auxiliary stream of the given kind.
     *
     * @param type which kind of stream
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(StreamOpen.class)
    @Uncalibrated(area = "media")
    public TestPlayer openStream(StreamKind type) throws Exception {
        StreamOpen open = new StreamOpen();
        open.type = StreamType.fromValue(type.wireValue());
        return send(open);
    }

    /**
     * Asks for the model an actor in a machinima scene is played by.
     *
     * @param modelId the model wanted
     * @param sceneName the scene the actor belongs to
     * @param actorName the actor within it
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(RequestMachinimaActorModel.class)
    @Uncalibrated(area = "media")
    public TestPlayer requestMachinimaActorModel(String modelId, String sceneName, String actorName)
            throws Exception {
        RequestMachinimaActorModel request = new RequestMachinimaActorModel();
        request.modelId = modelId;
        request.sceneName = sceneName;
        request.actorName = actorName;
        return send(request);
    }

    /**
     * Reports an edit to a machinima scene.
     *
     * <p>The scene itself travels as an opaque blob whose encoding nothing observed describes, so
     * it is passed through rather than modelled.
     *
     * @param player the player the edit is attributed to
     * @param sceneName the scene being edited
     * @param frame the frame the edit sits on
     * @param updateType what kind of edit it is
     * @param scene the encoded scene
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(UpdateMachinimaScene.class)
    @Uncalibrated(area = "media")
    public TestPlayer updateMachinimaScene(String player, String sceneName, float frame,
                                           SceneUpdate updateType, byte[] scene)
            throws Exception {
        UpdateMachinimaScene update = new UpdateMachinimaScene();
        update.player = player;
        update.sceneName = sceneName;
        update.frame = frame;
        update.updateType = SceneUpdateType.fromValue(updateType.wireValue());
        update.scene = scene;
        return send(update);
    }

    /**
     * Asks to enter or leave the detached fly camera, which the server grants or refuses.
     *
     * @param entering true to ask for the camera, false to give it up
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(RequestFlyCameraMode.class)
    @Uncalibrated(area = "media")
    public TestPlayer requestFlyCameraMode(boolean entering) throws Exception {
        RequestFlyCameraMode request = new RequestFlyCameraMode();
        request.entering = entering;
        return send(request);
    }

    /**
     * Reports that a camera sequence the server started has finished playing.
     *
     * @param sequenceId the sequence the server named when it started it
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(CameraSequenceComplete.class)
    @Uncalibrated(area = "media")
    public TestPlayer cameraSequenceComplete(int sequenceId) throws Exception {
        CameraSequenceComplete complete = new CameraSequenceComplete();
        complete.sequenceId = (byte) sequenceId;
        return send(complete);
    }

    /**
     * Asks for a window of a camera sequence's keyframes, which the client streams rather than
     * receiving whole.
     *
     * @param sequenceId the sequence to read
     * @param fromIndex the first keyframe wanted
     * @param count how many keyframes to send
     * @return this player
     * @throws Exception if the write fails
     */
    @Sends(RequestCameraSequenceKeyframes.class)
    @Uncalibrated(area = "media")
    public TestPlayer requestCameraSequenceKeyframes(int sequenceId, int fromIndex, int count)
            throws Exception {
        RequestCameraSequenceKeyframes request = new RequestCameraSequenceKeyframes();
        request.sequenceId = (byte) sequenceId;
        request.fromIndex = fromIndex;
        request.count = count;
        return send(request);
    }
    private TestPlayer send(Packet packet) throws Exception {
        this.player.send(packet);
        return this.player;
    }
}
