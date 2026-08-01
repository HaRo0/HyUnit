package net.haro0.hytale.hyunit.testkit.units;

import java.util.Objects;
import java.util.StringJoiner;

/**
 * A player's cosmetics, as the twenty named slots the wire carries.
 *
 * <p>Not called {@code PlayerSkin}: "player" is the most overloaded word in the engine, and the
 * facade that sends this already scopes it. Every slot is optional — a slot left unset renders
 * nothing rather than a default.
 *
 * <p>Immutable. Build one with {@link #builder()}, or vary a slot of an existing one with
 * {@link #toBuilder()}.
 */
public final class Skin {

    private final String bodyCharacteristic;
    private final String underwear;
    private final String face;
    private final String eyes;
    private final String ears;
    private final String mouth;
    private final String facialHair;
    private final String haircut;
    private final String eyebrows;
    private final String pants;
    private final String overpants;
    private final String undertop;
    private final String overtop;
    private final String shoes;
    private final String headAccessory;
    private final String faceAccessory;
    private final String earAccessory;
    private final String skinFeature;
    private final String gloves;
    private final String cape;

    private Skin(Builder builder) {
        this.bodyCharacteristic = builder.bodyCharacteristic;
        this.underwear = builder.underwear;
        this.face = builder.face;
        this.eyes = builder.eyes;
        this.ears = builder.ears;
        this.mouth = builder.mouth;
        this.facialHair = builder.facialHair;
        this.haircut = builder.haircut;
        this.eyebrows = builder.eyebrows;
        this.pants = builder.pants;
        this.overpants = builder.overpants;
        this.undertop = builder.undertop;
        this.overtop = builder.overtop;
        this.shoes = builder.shoes;
        this.headAccessory = builder.headAccessory;
        this.faceAccessory = builder.faceAccessory;
        this.earAccessory = builder.earAccessory;
        this.skinFeature = builder.skinFeature;
        this.gloves = builder.gloves;
        this.cape = builder.cape;
    }

    /**
     * A skin with every slot unset.
     *
     * @return a fresh builder
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * A builder holding this skin's slots, for varying one without restating the rest.
     *
     * @return a builder primed with these slots
     */
    public Builder toBuilder() {
        Builder builder = new Builder();
        builder.bodyCharacteristic = bodyCharacteristic;
        builder.underwear = underwear;
        builder.face = face;
        builder.eyes = eyes;
        builder.ears = ears;
        builder.mouth = mouth;
        builder.facialHair = facialHair;
        builder.haircut = haircut;
        builder.eyebrows = eyebrows;
        builder.pants = pants;
        builder.overpants = overpants;
        builder.undertop = undertop;
        builder.overtop = overtop;
        builder.shoes = shoes;
        builder.headAccessory = headAccessory;
        builder.faceAccessory = faceAccessory;
        builder.earAccessory = earAccessory;
        builder.skinFeature = skinFeature;
        builder.gloves = gloves;
        builder.cape = cape;
        return builder;
    }

    /**
     * The body characteristic slot.
     *
     * @return the slot, or null when unset
     */
    public String bodyCharacteristic() {
        return bodyCharacteristic;
    }

    /**
     * The underwear slot.
     *
     * @return the slot, or null when unset
     */
    public String underwear() {
        return underwear;
    }

    /**
     * The face slot.
     *
     * @return the slot, or null when unset
     */
    public String face() {
        return face;
    }

    /**
     * The eyes slot.
     *
     * @return the slot, or null when unset
     */
    public String eyes() {
        return eyes;
    }

    /**
     * The ears slot.
     *
     * @return the slot, or null when unset
     */
    public String ears() {
        return ears;
    }

    /**
     * The mouth slot.
     *
     * @return the slot, or null when unset
     */
    public String mouth() {
        return mouth;
    }

    /**
     * The facial hair slot.
     *
     * @return the slot, or null when unset
     */
    public String facialHair() {
        return facialHair;
    }

    /**
     * The haircut slot.
     *
     * @return the slot, or null when unset
     */
    public String haircut() {
        return haircut;
    }

    /**
     * The eyebrows slot.
     *
     * @return the slot, or null when unset
     */
    public String eyebrows() {
        return eyebrows;
    }

    /**
     * The pants slot.
     *
     * @return the slot, or null when unset
     */
    public String pants() {
        return pants;
    }

    /**
     * The overpants slot.
     *
     * @return the slot, or null when unset
     */
    public String overpants() {
        return overpants;
    }

    /**
     * The undertop slot.
     *
     * @return the slot, or null when unset
     */
    public String undertop() {
        return undertop;
    }

    /**
     * The overtop slot.
     *
     * @return the slot, or null when unset
     */
    public String overtop() {
        return overtop;
    }

    /**
     * The shoes slot.
     *
     * @return the slot, or null when unset
     */
    public String shoes() {
        return shoes;
    }

    /**
     * The head accessory slot.
     *
     * @return the slot, or null when unset
     */
    public String headAccessory() {
        return headAccessory;
    }

    /**
     * The face accessory slot.
     *
     * @return the slot, or null when unset
     */
    public String faceAccessory() {
        return faceAccessory;
    }

    /**
     * The ear accessory slot.
     *
     * @return the slot, or null when unset
     */
    public String earAccessory() {
        return earAccessory;
    }

    /**
     * The skin feature slot.
     *
     * @return the slot, or null when unset
     */
    public String skinFeature() {
        return skinFeature;
    }

    /**
     * The gloves slot.
     *
     * @return the slot, or null when unset
     */
    public String gloves() {
        return gloves;
    }

    /**
     * The cape slot.
     *
     * @return the slot, or null when unset
     */
    public String cape() {
        return cape;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Skin skin)) {
            return false;
        }
        return Objects.equals(bodyCharacteristic, skin.bodyCharacteristic)
            && Objects.equals(underwear, skin.underwear)
            && Objects.equals(face, skin.face)
            && Objects.equals(eyes, skin.eyes)
            && Objects.equals(ears, skin.ears)
            && Objects.equals(mouth, skin.mouth)
            && Objects.equals(facialHair, skin.facialHair)
            && Objects.equals(haircut, skin.haircut)
            && Objects.equals(eyebrows, skin.eyebrows)
            && Objects.equals(pants, skin.pants)
            && Objects.equals(overpants, skin.overpants)
            && Objects.equals(undertop, skin.undertop)
            && Objects.equals(overtop, skin.overtop)
            && Objects.equals(shoes, skin.shoes)
            && Objects.equals(headAccessory, skin.headAccessory)
            && Objects.equals(faceAccessory, skin.faceAccessory)
            && Objects.equals(earAccessory, skin.earAccessory)
            && Objects.equals(skinFeature, skin.skinFeature)
            && Objects.equals(gloves, skin.gloves)
            && Objects.equals(cape, skin.cape);
    }

    @Override
    public int hashCode() {
        return Objects.hash(bodyCharacteristic, underwear, face, eyes, ears, mouth, facialHair, haircut, eyebrows, pants, overpants, undertop, overtop, shoes, headAccessory, faceAccessory, earAccessory, skinFeature, gloves, cape);
    }

    @Override
    public String toString() {
        StringJoiner joiner = new StringJoiner(", ", "Skin[", "]");
        add(joiner, "bodyCharacteristic", bodyCharacteristic);
        add(joiner, "underwear", underwear);
        add(joiner, "face", face);
        add(joiner, "eyes", eyes);
        add(joiner, "ears", ears);
        add(joiner, "mouth", mouth);
        add(joiner, "facialHair", facialHair);
        add(joiner, "haircut", haircut);
        add(joiner, "eyebrows", eyebrows);
        add(joiner, "pants", pants);
        add(joiner, "overpants", overpants);
        add(joiner, "undertop", undertop);
        add(joiner, "overtop", overtop);
        add(joiner, "shoes", shoes);
        add(joiner, "headAccessory", headAccessory);
        add(joiner, "faceAccessory", faceAccessory);
        add(joiner, "earAccessory", earAccessory);
        add(joiner, "skinFeature", skinFeature);
        add(joiner, "gloves", gloves);
        add(joiner, "cape", cape);
        return joiner.toString();
    }

    private static void add(StringJoiner joiner, String name, String value) {
        if (value != null) {
            joiner.add(name + "=" + value);
        }
    }

    /** Collects the slots of a {@link Skin}. */
    public static final class Builder {

        private String bodyCharacteristic;
        private String underwear;
        private String face;
        private String eyes;
        private String ears;
        private String mouth;
        private String facialHair;
        private String haircut;
        private String eyebrows;
        private String pants;
        private String overpants;
        private String undertop;
        private String overtop;
        private String shoes;
        private String headAccessory;
        private String faceAccessory;
        private String earAccessory;
        private String skinFeature;
        private String gloves;
        private String cape;

        private Builder() {
        }

        /**
         * Sets the body characteristic slot.
         *
         * @param bodyCharacteristic the asset to wear, or null to wear nothing
         * @return this builder
         */
        public Builder bodyCharacteristic(String bodyCharacteristic) {
            this.bodyCharacteristic = bodyCharacteristic;
            return this;
        }

        /**
         * Sets the underwear slot.
         *
         * @param underwear the asset to wear, or null to wear nothing
         * @return this builder
         */
        public Builder underwear(String underwear) {
            this.underwear = underwear;
            return this;
        }

        /**
         * Sets the face slot.
         *
         * @param face the asset to wear, or null to wear nothing
         * @return this builder
         */
        public Builder face(String face) {
            this.face = face;
            return this;
        }

        /**
         * Sets the eyes slot.
         *
         * @param eyes the asset to wear, or null to wear nothing
         * @return this builder
         */
        public Builder eyes(String eyes) {
            this.eyes = eyes;
            return this;
        }

        /**
         * Sets the ears slot.
         *
         * @param ears the asset to wear, or null to wear nothing
         * @return this builder
         */
        public Builder ears(String ears) {
            this.ears = ears;
            return this;
        }

        /**
         * Sets the mouth slot.
         *
         * @param mouth the asset to wear, or null to wear nothing
         * @return this builder
         */
        public Builder mouth(String mouth) {
            this.mouth = mouth;
            return this;
        }

        /**
         * Sets the facial hair slot.
         *
         * @param facialHair the asset to wear, or null to wear nothing
         * @return this builder
         */
        public Builder facialHair(String facialHair) {
            this.facialHair = facialHair;
            return this;
        }

        /**
         * Sets the haircut slot.
         *
         * @param haircut the asset to wear, or null to wear nothing
         * @return this builder
         */
        public Builder haircut(String haircut) {
            this.haircut = haircut;
            return this;
        }

        /**
         * Sets the eyebrows slot.
         *
         * @param eyebrows the asset to wear, or null to wear nothing
         * @return this builder
         */
        public Builder eyebrows(String eyebrows) {
            this.eyebrows = eyebrows;
            return this;
        }

        /**
         * Sets the pants slot.
         *
         * @param pants the asset to wear, or null to wear nothing
         * @return this builder
         */
        public Builder pants(String pants) {
            this.pants = pants;
            return this;
        }

        /**
         * Sets the overpants slot.
         *
         * @param overpants the asset to wear, or null to wear nothing
         * @return this builder
         */
        public Builder overpants(String overpants) {
            this.overpants = overpants;
            return this;
        }

        /**
         * Sets the undertop slot.
         *
         * @param undertop the asset to wear, or null to wear nothing
         * @return this builder
         */
        public Builder undertop(String undertop) {
            this.undertop = undertop;
            return this;
        }

        /**
         * Sets the overtop slot.
         *
         * @param overtop the asset to wear, or null to wear nothing
         * @return this builder
         */
        public Builder overtop(String overtop) {
            this.overtop = overtop;
            return this;
        }

        /**
         * Sets the shoes slot.
         *
         * @param shoes the asset to wear, or null to wear nothing
         * @return this builder
         */
        public Builder shoes(String shoes) {
            this.shoes = shoes;
            return this;
        }

        /**
         * Sets the head accessory slot.
         *
         * @param headAccessory the asset to wear, or null to wear nothing
         * @return this builder
         */
        public Builder headAccessory(String headAccessory) {
            this.headAccessory = headAccessory;
            return this;
        }

        /**
         * Sets the face accessory slot.
         *
         * @param faceAccessory the asset to wear, or null to wear nothing
         * @return this builder
         */
        public Builder faceAccessory(String faceAccessory) {
            this.faceAccessory = faceAccessory;
            return this;
        }

        /**
         * Sets the ear accessory slot.
         *
         * @param earAccessory the asset to wear, or null to wear nothing
         * @return this builder
         */
        public Builder earAccessory(String earAccessory) {
            this.earAccessory = earAccessory;
            return this;
        }

        /**
         * Sets the skin feature slot.
         *
         * @param skinFeature the asset to wear, or null to wear nothing
         * @return this builder
         */
        public Builder skinFeature(String skinFeature) {
            this.skinFeature = skinFeature;
            return this;
        }

        /**
         * Sets the gloves slot.
         *
         * @param gloves the asset to wear, or null to wear nothing
         * @return this builder
         */
        public Builder gloves(String gloves) {
            this.gloves = gloves;
            return this;
        }

        /**
         * Sets the cape slot.
         *
         * @param cape the asset to wear, or null to wear nothing
         * @return this builder
         */
        public Builder cape(String cape) {
            this.cape = cape;
            return this;
        }

        /**
         * The skin these slots describe.
         *
         * @return the skin
         */
        public Skin build() {
            return new Skin(this);
        }
    }
}
