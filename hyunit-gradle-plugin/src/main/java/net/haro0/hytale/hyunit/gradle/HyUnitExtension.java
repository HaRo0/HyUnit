package net.haro0.hytale.hyunit.gradle;

import org.gradle.api.provider.Property;

/**
 * Configuration for the {@code hyunitTest} task, exposed as {@code hyunit { }}.
 *
 * <p>Every value has a working default, so applying the plugin is normally enough.
 */
public abstract class HyUnitExtension {

    /** Release channel used to locate the installed Hytale files. */
    public abstract Property<String> getPatchline();

    /** Absolute path to {@code Assets.zip}. Defaults to the local Hytale install. */
    public abstract Property<String> getAssets();

    /** Loopback port the test server binds. */
    public abstract Property<Integer> getPort();
}
