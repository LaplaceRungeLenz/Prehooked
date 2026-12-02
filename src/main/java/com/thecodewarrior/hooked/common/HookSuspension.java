package com.thecodewarrior.hooked.common;

import java.lang.reflect.Field;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;

import cpw.mods.fml.relauncher.ReflectionHelper;

/** Allows a planted rope to hold a survival player off the ground on servers with flight disabled. */
final class HookSuspension {

    private static final Field FLOATING_TICKS = ReflectionHelper
        .findField(NetHandlerPlayServer.class, "floatingTickCount", "field_147365_f");

    private HookSuspension() {}

    static void hold(EntityPlayerMP player) {
        try {
            FLOATING_TICKS.setInt(player.playerNetServerHandler, 0);
        } catch (IllegalAccessException exception) {
            throw new IllegalStateException("Cannot keep the suspended hook owner airborne", exception);
        }
    }
}
