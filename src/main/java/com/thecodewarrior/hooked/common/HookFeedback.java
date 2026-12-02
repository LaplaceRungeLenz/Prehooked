package com.thecodewarrior.hooked.common;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;

/** Spatial, server-broadcast feedback for the hook state transitions. */
final class HookFeedback {

    private HookFeedback() {}

    static void shot(EntityPlayer player) {
        Vec3 eye = Vec3.eye(player);
        play(player, eye, "random.bow", 0.2F, 0.5F);
    }

    static void hit(EntityPlayer player, HookAnchor hook) {
        Vec3 pos = new Vec3(hook.getBlockX(), hook.getBlockY(), hook.getBlockZ());
        Block.SoundType sound = player.worldObj
            .getBlock(hook.getBlockX(), hook.getBlockY(), hook.getBlockZ()).stepSound;
        play(player, pos, sound.getStepResourcePath(), sound.getVolume(), sound.getPitch());
        play(player, pos, "hooked:hook_hit", 0.35F, 0.5F);
    }

    static void miss(EntityPlayer player) {
        play(player, Vec3.waist(player), "hooked:hook_miss", 0.5F, 1.0F);
    }

    static void retract(EntityPlayer player, HookAnchor hook) {
        play(player, hook.getPosition(), "random.bow", 1.0F, 1.0F);
    }

    private static void play(EntityPlayer player, Vec3 pos, String sound, float volume, float pitch) {
        if (!player.worldObj.isRemote) {
            player.worldObj.playSoundEffect(pos.x, pos.y, pos.z, sound, volume, pitch);
        }
    }
}
