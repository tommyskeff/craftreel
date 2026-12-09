package dev.tommyjs.craftreel.replay.entity;

import com.github.retrooper.packetevents.util.Vector3d;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The velocity a virtual entity tells its viewers about.
 *
 * <p>Recorded velocity is an event: it only fires during forward playback, so the last value seen
 * can belong to a much earlier moment once the replay has been rewound or skipped. For entities the
 * client merely interpolates (players, mobs) the velocity is therefore a one-shot impulse that is
 * sent in the tick it fires and then forgotten; modern clients apply it to remote players, so
 * re-sending a stale knockback on resume or spawn pushes them away from where the recording has
 * them. Entities the client simulates itself (arrows, items, orbs) keep their last velocity, which
 * they need to keep flying when they are respawned or resumed.</p>
 */
final class EntityVelocity {

    static final Vector3d ZERO = new Vector3d();

    private final boolean retained;
    private Vector3d velocity = ZERO;
    private boolean dirty;
    private boolean stop;

    EntityVelocity(boolean retained) {
        this.retained = retained;
    }

    /** A velocity recorded at the current frame. */
    void set(@NotNull Vector3d velocity) {
        this.velocity = velocity;
        this.dirty = true;
    }

    /** Playback resumed after a pause. */
    void resume() {
        if (retained) {
            dirty = true;
        }
    }

    /** The entity was teleported instead of stepping forward, e.g. after a rewind or skip. */
    void jump() {
        if (!retained) {
            stop = true;
        }
    }

    /** The velocity to send with a fresh spawn of the entity. */
    @NotNull Vector3d forSpawn(boolean frozen) {
        return frozen ? ZERO : velocity;
    }

    /** The velocity to broadcast this tick, or {@code null} if nothing needs sending. */
    @Nullable Vector3d pending(boolean frozen) {
        if (frozen) {
            return null;
        }
        if (dirty) {
            return velocity;
        }
        return stop ? ZERO : null;
    }

    void endTick() {
        dirty = false;
        stop = false;
        if (!retained) {
            velocity = ZERO;
        }
    }

}
