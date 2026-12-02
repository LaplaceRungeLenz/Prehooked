package com.thecodewarrior.hooked.client;

import java.util.List;
import java.util.UUID;

import com.thecodewarrior.hooked.common.HookAnchor;
import com.thecodewarrior.hooked.common.HookStats;
import com.thecodewarrior.hooked.common.HookStatus;
import com.thecodewarrior.hooked.common.Vec3;

final class HookTarget {

    private HookTarget() {}

    static UUID find(Vec3 eye, Vec3 waist, Vec3 look, List<HookAnchor> hooks) {
        double reach = 0.0D;
        for (HookAnchor hook : hooks) {
            if (hook.getStatus() != HookStatus.RETRACTING) {
                reach = Math.max(reach, Math.sqrt(waist.distanceSquared(hook.getPosition())) + 0.2D);
            }
        }

        // ReHooked probes a one-block cube at each whole step along the eye ray.
        // Its hook entities are 0.5 blocks wide and extend 0.5 blocks above their position.
        int steps = (int) Math.ceil(Math.min(reach, HookStats.MAX_RANGE * 2.2D + 1.0D));
        for (int step = 1; step <= steps; step++) {
            Vec3 probe = eye.add(look.scale(step));
            for (HookAnchor hook : hooks) {
                Vec3 pos = hook.getPosition();
                if (hook.getStatus() != HookStatus.RETRACTING && Math.abs(probe.x - pos.x) < 0.75D
                    && probe.y > pos.y - 0.5D
                    && probe.y < pos.y + 1.0D
                    && Math.abs(probe.z - pos.z) < 0.75D) {
                    return hook.getId();
                }
            }
        }
        return null;
    }
}
