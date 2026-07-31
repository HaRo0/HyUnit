package net.haro0.hytale.hyunit.testkit;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a method that expresses player intent rather than a packet.
 *
 * <p>A semantic action returns the player for chaining and takes world units — blocks, degrees,
 * world coordinates, places on the player's own hotbar, content ids, counts — never radians,
 * protocol types, or an identifier the server assigned. The marker makes that set enumerable, so
 * the rule is enforced by a test instead of by naming discipline: {@code SemanticActionsTest}
 * checks parameter names against a fixed world-unit vocabulary, because a window id and a distance
 * in blocks are both {@code int} and the type alone cannot tell them apart.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface SemanticAction {
}
