package com.thecodewarrior.hooked.network;

import com.thecodewarrior.hooked.HookedMod;

import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;

public final class HookNetwork {

    public static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel(HookedMod.MODID);

    private HookNetwork() {}

    public static void init() {
        CHANNEL.registerMessage(MessageFireHook.Handler.class, MessageFireHook.class, 0, Side.SERVER);
        CHANNEL.registerMessage(MessageRetractHook.Handler.class, MessageRetractHook.class, 1, Side.SERVER);
        CHANNEL.registerMessage(MessageRetractAll.Handler.class, MessageRetractAll.class, 2, Side.SERVER);
        // 3 was the bounded-flight movement packet. Flight now uses vanilla movement.
        CHANNEL.registerMessage(MessageHookSync.Handler.class, MessageHookSync.class, 4, Side.CLIENT);
        CHANNEL.registerMessage(MessageConfigSync.Handler.class, MessageConfigSync.class, 5, Side.CLIENT);
    }
}
