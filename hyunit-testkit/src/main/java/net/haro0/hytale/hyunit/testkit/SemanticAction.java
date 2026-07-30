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
 * slot indices — never radians or protocol types. The marker makes that set enumerable, so the rule
 * is enforced by a test instead of by naming discipline.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface SemanticAction {
}
