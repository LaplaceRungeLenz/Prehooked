package com.thecodewarrior.hooked.common;

import java.util.List;

/** The independently bounded X, Y and Z coordinates between planted red hooks. */
final class RedHookGeometry {

    private RedHookGeometry() {}

    static Vec3 closestPoint(List<HookAnchor> hooks, Vec3 waist) {
        double minX = Double.POSITIVE_INFINITY, minY = Double.POSITIVE_INFINITY, minZ = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY, maxY = Double.NEGATIVE_INFINITY, maxZ = Double.NEGATIVE_INFINITY;
        for (HookAnchor hook : hooks) {
            if (hook.getStatus() == HookStatus.PLANTED) {
                Vec3 point = hook.getPosition();
                minX = Math.min(minX, point.x);
                minY = Math.min(minY, point.y);
                minZ = Math.min(minZ, point.z);
                maxX = Math.max(maxX, point.x);
                maxY = Math.max(maxY, point.y);
                maxZ = Math.max(maxZ, point.z);
            }
        }
        return new Vec3(
            Math.max(minX, Math.min(maxX, waist.x)),
            Math.max(minY, Math.min(maxY, waist.y)),
            Math.max(minZ, Math.min(maxZ, waist.z)));
    }
}
