package net.haro0.hytale.hyunit.test;

import com.hypixel.hytale.protocol.InventoryActionType;
import com.hypixel.hytale.protocol.MouseButtonState;
import com.hypixel.hytale.protocol.MouseButtonType;
import com.hypixel.hytale.protocol.SmartMoveType;
import com.hypixel.hytale.protocol.packets.connection.ClientDisconnectReason;
import com.hypixel.hytale.protocol.packets.connection.DisconnectType;
import com.hypixel.hytale.protocol.packets.connection.PongType;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageEventType;
import com.hypixel.hytale.protocol.packets.machinima.SceneUpdateType;
import com.hypixel.hytale.protocol.packets.serveraccess.Access;
import com.hypixel.hytale.protocol.packets.stream.StreamType;
import com.hypixel.hytale.protocol.packets.window.WindowType;
import net.haro0.hytale.hyunit.testkit.units.ButtonState;
import net.haro0.hytale.hyunit.testkit.units.DisconnectKind;
import net.haro0.hytale.hyunit.testkit.units.LeaveReason;
import net.haro0.hytale.hyunit.testkit.units.MouseButton;
import net.haro0.hytale.hyunit.testkit.units.PageEvent;
import net.haro0.hytale.hyunit.testkit.units.PongKind;
import net.haro0.hytale.hyunit.testkit.units.QuarterTurn;
import net.haro0.hytale.hyunit.testkit.units.SceneUpdate;
import net.haro0.hytale.hyunit.testkit.units.SmartMove;
import net.haro0.hytale.hyunit.testkit.units.StackAction;
import net.haro0.hytale.hyunit.testkit.units.StreamKind;
import net.haro0.hytale.hyunit.testkit.units.Visibility;
import net.haro0.hytale.hyunit.testkit.units.WindowKind;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToIntFunction;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Holds every mirrored enum to the protocol enum it stands for.
 *
 * <p>The mirrors exist so a test names no packet type, which means the one fact a human types by
 * hand is the wire integer on each constant. This is what checks it. The mapping references protocol
 * constants <b>by reference</b> rather than by name, so a Hytale rename or removal is a compile
 * error here — the loudest failure available — while a reorder or a changed value trips an
 * assertion.
 *
 * <p>Both directions are asserted, not just the values. Checking values and counts alone would pass
 * a table that mapped two mirror constants onto one protocol constant while leaving a third
 * unmirrored, so the protocol side is compared as a set.
 *
 * <p>{@link QuarterTurn} is checked separately. It carries no wire value, being read-side only, so
 * what it guards instead is the engine's degrees and its ordinal — the latter because
 * {@code RotationTuple}'s index is ordinal-derived, and a silent reorder there would address the
 * wrong rotation with no other symptom.
 */
class MirroredEnumDriftTest {

    private record Pairing<M extends Enum<M>, P extends Enum<P>>(
        Class<M> mirror,
        Class<P> protocol,
        Map<M, P> mapping,
        ToIntFunction<M> wireValue) {
    }

    @Test
    void everyMirroredConstantCarriesItsProtocolWireValue() {
        for (Pairing<?, ?> pairing : pairings()) {
            assertWireValues(pairing);
        }
    }

    @Test
    void everyMirrorCoversItsProtocolEnumExactly() {
        for (Pairing<?, ?> pairing : pairings()) {
            assertCoverage(pairing);
        }
    }

    @Test
    void quarterTurnMatchesTheEngineRotation() {
        var engine = com.hypixel.hytale.server.core.asset.type.blocktype.config.Rotation.VALUES;
        assertEquals(engine.length, QuarterTurn.values().length,
            "QuarterTurn no longer has one constant per engine rotation.");
        for (QuarterTurn turn : QuarterTurn.values()) {
            var counterpart = engine[turn.ordinal()];
            assertEquals(counterpart.getDegrees(), turn.degrees(),
                "QuarterTurn." + turn + " reports the wrong angle for engine " + counterpart + "."
                    + " Its ordinal is load-bearing: RotationTuple's index is ordinal-derived, so a"
                    + " reorder addresses the wrong rotation with no other symptom.");
        }
    }

    private static <M extends Enum<M>, P extends Enum<P>> void assertWireValues(
            Pairing<M, P> pairing) {
        for (Map.Entry<M, P> entry : pairing.mapping().entrySet()) {
            assertEquals(protocolWireValue(entry.getValue()),
                pairing.wireValue().applyAsInt(entry.getKey()),
                pairing.mirror().getSimpleName() + "." + entry.getKey() + " carries the wrong wire"
                    + " value for " + pairing.protocol().getSimpleName() + "."
                    + entry.getValue() + ".");
        }
    }

    private static <M extends Enum<M>, P extends Enum<P>> void assertCoverage(
            Pairing<M, P> pairing) {
        assertEquals(EnumSet.allOf(pairing.mirror()), EnumSet.copyOf(pairing.mapping().keySet()),
            pairing.mirror().getSimpleName() + " has constants the mapping does not name.");
        Set<P> mapped = new LinkedHashSet<>(pairing.mapping().values());
        assertEquals(EnumSet.allOf(pairing.protocol()), EnumSet.copyOf(mapped),
            pairing.protocol().getSimpleName() + " has constants no mirror stands for, or two"
                + " mirrored constants map onto one of them.");
    }

    private static int protocolWireValue(Enum<?> constant) {
        try {
            return (int) constant.getClass().getMethod("getValue").invoke(constant);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Protocol enum " + constant.getClass()
                + " no longer exposes getValue().", e);
        }
    }

    private static <M extends Enum<M>, P extends Enum<P>> Map<M, P> map(Object... pairs) {
        Map<M, P> mapping = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            @SuppressWarnings("unchecked")
            M key = (M) pairs[i];
            @SuppressWarnings("unchecked")
            P value = (P) pairs[i + 1];
            mapping.put(key, value);
        }
        return mapping;
    }

    private static List<Pairing<?, ?>> pairings() {
        return List.of(
            new Pairing<>(MouseButton.class, MouseButtonType.class,
                map(MouseButton.LEFT, MouseButtonType.Left,
                    MouseButton.MIDDLE, MouseButtonType.Middle,
                    MouseButton.RIGHT, MouseButtonType.Right,
                    MouseButton.X1, MouseButtonType.X1,
                    MouseButton.X2, MouseButtonType.X2),
                MouseButton::wireValue),
            new Pairing<>(ButtonState.class, MouseButtonState.class,
                map(ButtonState.PRESSED, MouseButtonState.Pressed,
                    ButtonState.RELEASED, MouseButtonState.Released),
                ButtonState::wireValue),
            new Pairing<>(StackAction.class, InventoryActionType.class,
                map(StackAction.TAKE_ALL, InventoryActionType.TakeAll,
                    StackAction.PUT_ALL, InventoryActionType.PutAll,
                    StackAction.QUICK_STACK, InventoryActionType.QuickStack,
                    StackAction.SORT, InventoryActionType.Sort),
                StackAction::wireValue),
            new Pairing<>(SmartMove.class, SmartMoveType.class,
                map(SmartMove.EQUIP_OR_MERGE_STACK, SmartMoveType.EquipOrMergeStack,
                    SmartMove.PUT_IN_HOTBAR_OR_WINDOW, SmartMoveType.PutInHotbarOrWindow,
                    SmartMove.PUT_IN_HOTBAR_OR_BACKPACK, SmartMoveType.PutInHotbarOrBackpack),
                SmartMove::wireValue),
            new Pairing<>(StreamKind.class, StreamType.class,
                map(StreamKind.GAME, StreamType.Game,
                    StreamKind.VOICE, StreamType.Voice),
                StreamKind::wireValue),
            new Pairing<>(SceneUpdate.class, SceneUpdateType.class,
                map(SceneUpdate.UPDATE, SceneUpdateType.Update,
                    SceneUpdate.PLAY, SceneUpdateType.Play,
                    SceneUpdate.STOP, SceneUpdateType.Stop,
                    SceneUpdate.FRAME, SceneUpdateType.Frame,
                    SceneUpdate.SAVE, SceneUpdateType.Save),
                SceneUpdate::wireValue),
            new Pairing<>(PongKind.class, PongType.class,
                map(PongKind.RAW, PongType.Raw,
                    PongKind.DIRECT, PongType.Direct,
                    PongKind.TICK, PongType.Tick),
                PongKind::wireValue),
            new Pairing<>(LeaveReason.class, ClientDisconnectReason.class,
                map(LeaveReason.PLAYER_LEAVE, ClientDisconnectReason.PlayerLeave,
                    LeaveReason.PLAYER_ABORT, ClientDisconnectReason.PlayerAbort,
                    LeaveReason.USER_LEAVE, ClientDisconnectReason.UserLeave,
                    LeaveReason.CRASH, ClientDisconnectReason.Crash),
                LeaveReason::wireValue),
            new Pairing<>(DisconnectKind.class, DisconnectType.class,
                map(DisconnectKind.DISCONNECT, DisconnectType.Disconnect,
                    DisconnectKind.CRASH, DisconnectType.Crash),
                DisconnectKind::wireValue),
            new Pairing<>(Visibility.class, Access.class,
                map(Visibility.PRIVATE, Access.Private,
                    Visibility.LAN, Access.LAN,
                    Visibility.FRIEND, Access.Friend,
                    Visibility.OPEN, Access.Open),
                Visibility::wireValue),
            new Pairing<>(PageEvent.class, CustomPageEventType.class,
                map(PageEvent.ACKNOWLEDGE, CustomPageEventType.Acknowledge,
                    PageEvent.DATA, CustomPageEventType.Data,
                    PageEvent.DISMISS, CustomPageEventType.Dismiss),
                PageEvent::wireValue),
            new Pairing<>(WindowKind.class, WindowType.class,
                map(WindowKind.CONTAINER, WindowType.Container,
                    WindowKind.POCKET_CRAFTING, WindowType.PocketCrafting,
                    WindowKind.BASIC_CRAFTING, WindowType.BasicCrafting,
                    WindowKind.DIAGRAM_CRAFTING, WindowType.DiagramCrafting,
                    WindowKind.STRUCTURAL_CRAFTING, WindowType.StructuralCrafting,
                    WindowKind.PROCESSING, WindowType.Processing,
                    WindowKind.MEMORIES, WindowType.Memories,
                    WindowKind.ABILITY_BENCH, WindowType.AbilityBench),
                WindowKind::wireValue));
    }
}
