package net.haro0.hytale.hyunit.testkit.units;

/**
 * A colour, as the three channels the wire carries.
 *
 * <p>Named for its contents rather than {@code Color}, which collides both with the protocol struct
 * it stands for and with {@link java.awt.Color}. There is no alpha channel on the wire.
 *
 * <p><b>On the range.</b> The wire fields are signed {@code byte}s. Treating them as 0-255 is
 * HyUnit's reading of what an 8-bit colour channel means, not something a capture has shown — the
 * area is still uncalibrated. It is validated rather than narrowed silently because the alternative
 * is worse: accepting any {@code int} and casting would let {@code new Rgb(300, 0, 0)} send 44. If a
 * recording ever shows signed channels, this check is what fails, and it fails naming the value.
 *
 * @param red the red channel, 0-255
 * @param green the green channel, 0-255
 * @param blue the blue channel, 0-255
 */
public record Rgb(int red, int green, int blue) {

    /**
     * Checks that every channel is in range.
     *
     * @throws IllegalArgumentException if any channel is outside 0-255
     */
    public Rgb {
        check(red, "red");
        check(green, "green");
        check(blue, "blue");
    }

    private static void check(int channel, String name) {
        if (channel < 0 || channel > 255) {
            throw new IllegalArgumentException("Colour channel " + name + " is " + channel
                + ", outside 0-255.");
        }
    }
}
