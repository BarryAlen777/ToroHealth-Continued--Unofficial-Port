/* Ported and modified from ToroHealth-Continued's BarState (GPL-3.0-only). */
package net.kairost.torohealth;

import net.minecraft.util.Mth;

final class BarState {
    private float health, trail, oldTrail, animationSpeed;
    private int trailDelay, changeDelay;
    int lastChange, cumulativeChange;

    BarState(float health) {
        this.health = trail = oldTrail = health;
    }

    int tick(float newHealth) {
        oldTrail = trail;
        if (changeDelay > 0 && --changeDelay == 0) {
            lastChange = cumulativeChange = 0;
        }
        int change = Mth.ceil(newHealth) - Mth.ceil(health);
        if (change != 0) {
            lastChange = change;
            cumulativeChange += change;
            changeDelay = 20;
        }
        if (newHealth != health) {
            if (newHealth < health && trail <= health) trailDelay = 5;
            trail = Math.max(Math.max(health, trail), newHealth);
            animationSpeed = (trail - newHealth) / 10f;
            health = newHealth;
        }
        if (trailDelay > 0) trailDelay--;
        else trail = Math.max(health, trail - animationSpeed);
        return change;
    }

    float trail(float partialTick) {
        return Mth.lerp(Mth.clamp(partialTick, 0f, 1f), oldTrail, trail);
    }
}
