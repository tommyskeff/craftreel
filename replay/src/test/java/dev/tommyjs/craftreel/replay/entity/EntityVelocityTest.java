package dev.tommyjs.craftreel.replay.entity;

import com.github.retrooper.packetevents.util.Vector3d;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class EntityVelocityTest {

    private static final Vector3d KNOCKBACK = new Vector3d(0.4, 0.36, -0.2);

    @Test
    void impulseIsSentOnceInTheTickItFires() {
        EntityVelocity velocity = new EntityVelocity(false);
        velocity.set(KNOCKBACK);
        assertEquals(KNOCKBACK, velocity.pending(false));
        velocity.endTick();
        assertNull(velocity.pending(false));
    }

    @Test
    void impulseIsNotResentWhenResumed() {
        EntityVelocity velocity = new EntityVelocity(false);
        velocity.set(KNOCKBACK);
        velocity.endTick();
        velocity.resume();
        assertNull(velocity.pending(false));
    }

    @Test
    void staleImpulseIsNotSentWithSpawn() {
        EntityVelocity velocity = new EntityVelocity(false);
        velocity.set(KNOCKBACK);
        velocity.endTick();
        assertEquals(EntityVelocity.ZERO, velocity.forSpawn(false));
    }

    @Test
    void jumpStopsImpulseEntities() {
        EntityVelocity velocity = new EntityVelocity(false);
        velocity.jump();
        assertEquals(EntityVelocity.ZERO, velocity.pending(false));
        velocity.endTick();
        assertNull(velocity.pending(false));
    }

    @Test
    void impulseInTheSameTickAsAJumpWins() {
        EntityVelocity velocity = new EntityVelocity(false);
        velocity.jump();
        velocity.set(KNOCKBACK);
        assertEquals(KNOCKBACK, velocity.pending(false));
    }

    @Test
    void nothingIsSentWhileFrozen() {
        EntityVelocity velocity = new EntityVelocity(false);
        velocity.set(KNOCKBACK);
        velocity.jump();
        assertNull(velocity.pending(true));
        assertEquals(EntityVelocity.ZERO, velocity.forSpawn(true));
    }

    @Test
    void clientSimulatedEntitiesKeepTheirVelocity() {
        EntityVelocity velocity = new EntityVelocity(true);
        velocity.set(KNOCKBACK);
        velocity.endTick();
        assertEquals(KNOCKBACK, velocity.forSpawn(false));
        velocity.jump();
        assertNull(velocity.pending(false));
        velocity.resume();
        assertEquals(KNOCKBACK, velocity.pending(false));
    }

}
