package com.thecodewarrior.hooked.common;

/** Tick-based movement shared by the predicting client and the server. */
public final class HookMotion {

    private static final double STOP_DISTANCE = 0.2D;

    private HookMotion() {}

    static Vec3 pullVelocity(Vec3 displacement, double speed, boolean creative) {
        Vec3 pull = displacement.clampLength(speed);
        return !creative && pull.length() < STOP_DISTANCE ? Vec3.ZERO : pull;
    }

    static Vec3 releaseVelocity(Vec3 actualTravel) {
        return new Vec3(actualTravel.x, Math.max(0.75D, actualTravel.y), actualTravel.z);
    }

    static boolean hasMomentum(Vec3 momentum) {
        return momentum != null && (momentum.x * momentum.x + momentum.z * momentum.z >= STOP_DISTANCE * STOP_DISTANCE
            || momentum.y >= STOP_DISTANCE);
    }

    static Vec3 nextMomentum(Vec3 motion, boolean groundOrWater) {
        if (groundOrWater) {
            return motion.scale(0.75D);
        }
        return new Vec3(motion.x * 0.95D, motion.y * 0.9D - 0.08D, motion.z * 0.95D);
    }
}
