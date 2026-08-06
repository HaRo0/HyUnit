package net.haro0.hytale.hyunit.testkit.assertions;

import com.hypixel.hytale.assetstore.map.AssetMapWithIndexes;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.math.util.ChunkUtil;
import com.hypixel.hytale.server.core.modules.blockhealth.BlockHealth;
import com.hypixel.hytale.server.core.modules.blockhealth.BlockHealthModule;
import com.hypixel.hytale.server.core.modules.blockhealth.BlockHealthChunk;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;
import org.joml.Vector3i;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.RotationTuple;
import net.haro0.hytale.hyunit.testkit.units.QuarterTurn;
import net.haro0.hytale.hyunit.testkit.units.RotationSteps;
import com.hypixel.hytale.server.core.universe.world.chunk.BlockChunk;
import com.hypixel.hytale.server.core.universe.world.chunk.WorldChunk;
import com.hypixel.hytale.server.core.universe.world.chunk.section.BlockSection;

/**
 * Assertions about one block, reached from {@link WorldAssert#block}.
 *
 * <p>Whether the chunk is loaded and what the block is come from the same observation, because
 * they are one question. An unloaded chunk reads as {@code Empty} at every coordinate, so a check
 * that took them separately would report a never-generated chunk as air.
 *
 * <p>Block names are resolved through the asset map's index, never through
 * {@code BlockType.getBlockIdOrUnknown}: that call registers a placeholder asset for a name it
 * does not know, permanently, in a registry one server shares with every test in the JVM. A name
 * this world has never heard of fails naming the name instead.
 */
public final class BlockAssert {

    // The engine's pristine value. Health counts down from here to zero.
    private static final float FULL_HEALTH = 1.0f;

    private final WorldCheck check;
    private final int x;
    private final int y;
    private final int z;

    BlockAssert(WorldCheck check, int x, int y, int z) {
        this.check = check;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    /**
     * Asserts the block is the given type, waiting for it to become so.
     *
     * @param blockId the block type name, as the asset map spells it
     * @return this
     */
    public BlockAssert is(String blockId) {
        int expected = idOf(blockId);
        check.expect(this::observe,
            block -> block.chunkLoaded() && block.id() == expected,
            "Expected the block at " + at() + " to be '" + nameOf(expected) + "'.",
            this::describe);
        return this;
    }

    /**
     * Asserts the block is the given type by its numeric id, waiting for it to become so. The
     * failure message names the block either way, since an id is not something a test can read.
     *
     * @param blockTypeId the block type's index in the asset map
     * @return this
     */
    public BlockAssert is(int blockTypeId) {
        check.expect(this::observe,
            block -> block.chunkLoaded() && block.id() == blockTypeId,
            "Expected the block at " + at() + " to be '" + nameOf(blockTypeId) + "' (id "
                + blockTypeId + ").",
            this::describe);
        return this;
    }

    /**
     * Asserts the block is air, evaluated once and never waited on.
     *
     * <p>Air is an absence wearing a name, so waiting for it would pass on the first look while
     * whatever is there was still about to be cleared. The engine calls it {@code Empty}.
     *
     * @return this
     */
    public BlockAssert isAir() {
        check.expectOnce(".isAir()", this::observe,
            block -> block.chunkLoaded() && block.id() == BlockType.EMPTY_ID,
            "Expected the block at " + at() + " to be air ('" + BlockType.EMPTY_KEY + "').",
            this::describe);
        return this;
    }

    /**
     * Asserts the block is anything but the given type, evaluated once and never waited on.
     *
     * @param blockId the block type name this block must not be
     * @return this
     */
    public BlockAssert isNot(String blockId) {
        int rejected = idOf(blockId);
        check.expectOnce(".isNot()", this::observe,
            block -> block.chunkLoaded() && block.id() != rejected,
            "Expected the block at " + at() + " to be anything but '" + nameOf(rejected) + "'.",
            this::describe);
        return this;
    }

    /**
     * Asserts how the block is turned, waiting for it to become so.
     *
     * @param rotation the yaw, pitch and roll triple the block must carry
     * @return this
     */
    public BlockAssert hasRotation(RotationSteps rotation) {
        if (rotation == null) {
            throw new IllegalArgumentException("rotation is null");
        }
        check.expect(this::observe,
            block -> block.chunkLoaded() && rotation.equals(block.rotation()),
            "Expected the block at " + at() + " to be rotated " + rotation + ".",
            block -> block.chunkLoaded()
                ? "It is '" + block.name() + "' rotated " + block.rotation() + "."
                : describe(block));
        return this;
    }

    /**
     * Asserts the block has taken no damage, waiting for it to be repaired to pristine.
     *
     * <p>A block nothing has hit carries no damage entry at all, so this is also the answer for a
     * block that has never been touched.
     *
     * @return this
     */
    public BlockAssert isUndamaged() {
        check.expect(this::observeDamage,
            damage -> damage.chunkLoaded() && damage.health() >= FULL_HEALTH,
            "Expected the block at " + at() + " to be undamaged.", BlockAssert::describeDamage);
        return this;
    }

    /**
     * Asserts the block has taken some damage, waiting for it to be hit.
     *
     * @return this
     */
    public BlockAssert isDamaged() {
        check.expect(this::observeDamage,
            damage -> damage.chunkLoaded() && damage.health() < FULL_HEALTH,
            "Expected the block at " + at() + " to be damaged.", BlockAssert::describeDamage);
        return this;
    }

    /**
     * Asserts how much of the block's health is left, waiting for it to reach that.
     *
     * <p>Health runs from {@code 1.0} pristine down to {@code 0} destroyed, which is the engine's
     * own direction — a hit lowers it. Floats, so this takes a tolerance rather than pretending
     * equality is meaningful.
     *
     * @param health the health it must be left with, between 0 and 1
     * @param tolerance how far off still counts, which must not be negative
     * @return this
     */
    public BlockAssert healthIs(double health, double tolerance) {
        if (tolerance < 0) {
            throw new IllegalArgumentException("healthIs(" + health + ", " + tolerance + ") has a"
                + " negative tolerance, which no value can be within.");
        }
        check.expect(this::observeDamage,
            damage -> damage.chunkLoaded() && Math.abs(damage.health() - health) <= tolerance,
            "Expected the block at " + at() + " to be left with " + health + " health (±"
                + tolerance + ").", BlockAssert::describeDamage);
        return this;
    }

    /**
     * Asserts the block's health has run out, waiting for it to.
     *
     * <p>Destroyed is the engine's word and it means the health reached zero, not that the block
     * is gone: harvesting is what removes it, and the two are separate steps. Assert {@link #isAir}
     * for the block having actually been taken away.
     *
     * @return this
     */
    public BlockAssert isDestroyed() {
        check.expect(this::observeDamage,
            damage -> damage.chunkLoaded() && damage.destroyed(),
            "Expected the block at " + at() + " to have been destroyed.",
            BlockAssert::describeDamage);
        return this;
    }

    /**
     * The block's remaining health, which lives on the <em>chunk</em> rather than on any block
     * entity — so this reaches it through the chunk reference rather than through
     * {@code TestWorld.blockComponent}, which resolves a block entity and would find nothing.
     *
     * <p>The map is keyed by absolute block coordinates: {@code BlockHarvestUtils} passes the same
     * position as the key and to {@code updateBlockDamage}, which indexes the chunk from it.
     */
    private Damage observeDamage() {
        BlockHealthModule module = BlockHealthModule.get();
        if (module == null) {
            throw new AssertionError("The BlockHealth module is not loaded, so nothing is tracking"
                + " block damage and there is nothing to assert.");
        }
        World world = check.world().raw();
        ChunkStore chunkStore = world.getChunkStore();
        Ref<ChunkStore> chunkRef =
            chunkStore.getChunkReference(ChunkUtil.indexChunkFromBlock(x, z));
        if (chunkRef == null || !chunkRef.isValid()) {
            return new Damage(false, FULL_HEALTH, false);
        }
        BlockHealthChunk damaged = chunkStore.getStore()
            .getComponent(chunkRef, module.getBlockHealthChunkComponentType());
        if (damaged == null) {
            return new Damage(true, FULL_HEALTH, false);
        }
        // An entry exists only while the block is below full health: damageBlock drops it as soon
        // as health reaches 1.0 again. Absent therefore means pristine, not unknown.
        BlockHealth health = damaged.getBlockHealthMap().get(new Vector3i(x, y, z));
        return health == null
            ? new Damage(true, FULL_HEALTH, false)
            : new Damage(true, health.getHealth(), health.isDestroyed());
    }

    private static String describeDamage(Damage damage) {
        if (!damage.chunkLoaded()) {
            return "That chunk is not in memory, so nothing is known about the block.";
        }
        if (damage.health() >= FULL_HEALTH) {
            return "It is at full health.";
        }
        return "It has " + damage.health() + " health left"
            + (damage.destroyed() ? ", which counts as destroyed." : ".");
    }

    private Block observe() {
        WorldChunk chunk = check.world().raw()
            .getChunkIfInMemory(ChunkUtil.indexChunkFromBlock(x, z));
        if (chunk == null) {
            return new Block(false, BlockType.EMPTY_ID, BlockType.EMPTY_KEY, RotationSteps.NONE);
        }
        int id = chunk.getBlock(x, y, z);
        return new Block(true, id, nameOf(id), rotationOf(chunk));
    }

    private RotationSteps rotationOf(WorldChunk chunk) {
        if (y < ChunkUtil.MIN_Y || y >= ChunkUtil.HEIGHT) {
            return RotationSteps.NONE;
        }
        BlockChunk blocks = chunk.getBlockChunk();
        if (blocks == null) {
            return RotationSteps.NONE;
        }
        BlockSection section = blocks.getSectionAtBlockY(y);
        return section == null ? RotationSteps.NONE : steps(section.getRotation(x, y, z));
    }

    private String describe(Block block) {
        return block.chunkLoaded()
            ? "It is '" + block.name() + "'."
            : "The chunk containing it is not loaded, so no block there can be read at all.";
    }

    private String at() {
        return "(" + x + ", " + y + ", " + z + ")";
    }

    private static int idOf(String blockId) {
        if (blockId == null) {
            throw new IllegalArgumentException("blockId is null");
        }
        int index = BlockType.getAssetMap().getIndex(blockId);
        if (index == AssetMapWithIndexes.NOT_FOUND) {
            throw new AssertionError("There is no block type named '" + blockId + "'.");
        }
        return index;
    }

    private static String nameOf(int id) {
        return BlockType.getAssetMap().getAssetOrDefault(id, BlockType.UNKNOWN).getId();
    }

    private static RotationSteps steps(RotationTuple rotation) {
        return rotation == null ? RotationSteps.NONE : new RotationSteps(
            QuarterTurn.values()[rotation.yaw().ordinal()],
            QuarterTurn.values()[rotation.pitch().ordinal()],
            QuarterTurn.values()[rotation.roll().ordinal()]);
    }

    private record Damage(boolean chunkLoaded, float health, boolean destroyed) {
    }

    private record Block(boolean chunkLoaded, int id, String name, RotationSteps rotation) {
    }
}
