package net.haro0.hytale.hyunit.test;

import net.haro0.hytale.hyunit.testkit.SemanticAction;
import net.haro0.hytale.hyunit.testkit.TestPlayer;
import net.haro0.hytale.hyunit.testkit.internal.JumpStep;
import net.haro0.hytale.hyunit.testkit.internal.MovementSimulator;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Holds the semantic action layer to its contract: intent expressed in world units, never wire
 * types.
 *
 * <p>The physics assertions below are a <strong>regression lock on invented behaviour</strong>. No
 * recording of a real client jumping exists, so they prove only that the simulation still does what
 * it did yesterday. A green run here is not calibration and must not be read as evidence that
 * Hytale behaves this way.
 */
class SemanticActionsTest {

    @Test
    void everySemanticActionReturnsThePlayerAndTakesWorldUnits() {
        List<String> wrong = new ArrayList<>();

        for (Method method : semanticActions()) {
            if (!method.getReturnType().equals(TestPlayer.class)) {
                wrong.add(method + " returns " + method.getReturnType().getSimpleName()
                    + " rather than TestPlayer, so it cannot be chained.");
            }
            for (Class<?> parameter : method.getParameterTypes()) {
                if (parameter.getName().startsWith("com.hypixel.hytale.protocol")) {
                    wrong.add(method + " takes " + parameter.getName()
                        + ", which is a wire type. Semantic actions take blocks, degrees and slot"
                        + " indices.");
                }
            }
        }

        assertTrue(wrong.isEmpty(), "Semantic actions must express intent in world units: " + wrong);
    }

    @Test
    void theActionsTheApiPromisesAreAllPresent() {
        TreeSet<String> named = new TreeSet<>();
        for (Method method : semanticActions()) {
            named.add(method.getName());
        }

        List<String> promised = List.of("attack", "drop", "interact", "jump", "moveForward",
            "selectHotbarSlot", "sneak", "sprint", "strafe", "useHeldItem");
        List<String> missing = new ArrayList<>(promised);
        missing.removeAll(named);

        assertTrue(missing.isEmpty(),
            "These semantic actions are named in the plan's acceptance criteria but are not marked"
                + " @SemanticAction: " + missing + ". Present: " + named);
    }

    @Test
    void aHeadingRoundTripsThroughTheOffsetItImplies() {
        for (float heading = -180f; heading <= 180f; heading += 15f) {
            double[] offset = MovementSimulator.forwardOffset(heading, 5.0);
            assertEquals(5.0, Math.hypot(offset[0], offset[1]), 1e-9,
                "Travelling 5 blocks along " + heading + " degrees must cover 5 blocks.");
            assertEquals(heading, MovementSimulator.headingDegrees(offset[0], offset[1]), 1e-4,
                "forwardOffset must invert headingDegrees, or moveForward walks somewhere other"
                    + " than where the player is facing.");
        }
    }

    @Test
    void strafingLeavesTheHeadingAloneAndGoesSidewaysFromIt() {
        double[] forward = MovementSimulator.forwardOffset(0f, 1.0);
        double[] sideways = MovementSimulator.strafeOffset(0f, 1.0);

        assertEquals(0.0, forward[0] * sideways[0] + forward[1] * sideways[1], 1e-9,
            "A strafe must be perpendicular to the heading being faced.");

        double[] other = MovementSimulator.strafeOffset(0f, -1.0);
        assertEquals(-sideways[0], other[0], 1e-9, "Negative blocks must strafe the other way.");
        assertEquals(-sideways[1], other[1], 1e-9, "Negative blocks must strafe the other way.");
    }

    @Test
    void theJumpArcLeavesTheGroundRisesFallsAndLandsAgain() {
        List<JumpStep> arc = MovementSimulator.jumpArc();
        assertTrue(arc.size() > 2, "A jump spread over one update is not an arc: " + arc.size());

        assertFalse(arc.get(0).states().onGround,
            "The first update of a jump must report leaving the ground.");
        assertTrue(arc.get(arc.size() - 1).states().onGround,
            "A jump must end back on the ground.");
        assertEquals(0.0, arc.get(arc.size() - 1).heightAboveGround(), 1e-9,
            "A jump must end at the height it started from.");

        int apex = 0;
        for (int i = 1; i < arc.size(); i++) {
            if (arc.get(i).heightAboveGround() > arc.get(apex).heightAboveGround()) {
                apex = i;
            }
        }
        assertTrue(apex > 0 && apex < arc.size() - 1,
            "The high point of a jump must fall between take-off and landing, not at either end.");

        for (int i = 1; i <= apex; i++) {
            assertTrue(arc.get(i).heightAboveGround() > arc.get(i - 1).heightAboveGround(),
                "Height must rise on the way up, but step " + i + " did not.");
            assertTrue(arc.get(i - 1).states().jumping,
                "Steps before the apex must report jumping, but step " + (i - 1) + " did not.");
        }
        for (int i = apex + 1; i < arc.size() - 1; i++) {
            assertTrue(arc.get(i).heightAboveGround() < arc.get(i - 1).heightAboveGround(),
                "Height must fall on the way down, but step " + i + " did not.");
            assertTrue(arc.get(i).states().falling,
                "Steps after the apex must report falling, but step " + i + " did not.");
        }
    }

    private static List<Method> semanticActions() {
        List<Method> actions = new ArrayList<>();
        for (Class<?> type : GuardPaths.publishedClasses()) {
            for (Method method : type.getDeclaredMethods()) {
                if (method.isAnnotationPresent(SemanticAction.class)) {
                    assertTrue(Modifier.isPublic(method.getModifiers()),
                        method + " is marked @SemanticAction but is not callable.");
                    actions.add(method);
                }
            }
        }
        assertFalse(actions.isEmpty(), "No @SemanticAction methods were found at all, so every"
            + " other assertion in this class would pass vacuously.");
        return actions;
    }
}
