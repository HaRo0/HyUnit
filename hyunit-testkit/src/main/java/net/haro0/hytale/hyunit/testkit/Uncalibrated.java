package net.haro0.hytale.hyunit.testkit;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a member whose wire shape has never been checked against a recording of a real client.
 *
 * <p>An annotated member sends something the server accepts, which is not the same as sending what
 * a client sends. Fields may be populated wrongly, left null when a client sets them, or sent at a
 * cadence no client uses — none of which the server complains about. Treat the behaviour as
 * plausible rather than known.
 *
 * <p><strong>API commitment:</strong> annotated members may change shape, including in a way that
 * breaks callers, without a major version. The annotation is dropped once a capture for the named
 * area is committed under {@code hyunit-testkit-junit5/src/test/resources/calibration}; from that
 * point the member is covered by the project's normal compatibility promise.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD, ElementType.TYPE})
public @interface Uncalibrated {

    /**
     * The calibration area this member belongs to, which is the file name of the capture that
     * would retire the annotation.
     *
     * @return the area name, e.g. {@code movement}
     */
    String area();
}
