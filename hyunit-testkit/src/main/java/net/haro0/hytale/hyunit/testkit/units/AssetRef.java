package net.haro0.hytale.hyunit.testkit.units;

import java.util.Objects;

/**
 * A reference to an asset the client is asking for.
 *
 * <p>Named a reference rather than an asset because that is what it is: a name and the hash the
 * server matches it by, not the asset's contents.
 *
 * @param hash the asset's hash
 * @param name the asset's name
 */
public record AssetRef(String hash, String name) {

    /**
     * Checks that both fields are present.
     *
     * @throws NullPointerException if either is null
     */
    public AssetRef {
        Objects.requireNonNull(hash, "hash");
        Objects.requireNonNull(name, "name");
    }
}
