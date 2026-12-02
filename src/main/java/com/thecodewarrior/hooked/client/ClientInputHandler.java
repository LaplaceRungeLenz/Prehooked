package com.thecodewarrior.hooked.client;

import java.util.UUID;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import com.thecodewarrior.hooked.common.HookData;
import com.thecodewarrior.hooked.common.HookStatus;
import com.thecodewarrior.hooked.common.HookType;
import com.thecodewarrior.hooked.common.Vec3;
import com.thecodewarrior.hooked.item.ItemHook;
import com.thecodewarrior.hooked.network.HookNetwork;
import com.thecodewarrior.hooked.network.MessageFireHook;
import com.thecodewarrior.hooked.network.MessageRetractAll;
import com.thecodewarrior.hooked.network.MessageRetractHook;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.InputEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

public final class ClientInputHandler {

    private static final ClientInputHandler INSTANCE = new ClientInputHandler();
    private static final KeyBinding FIRE = new SharedKey("key.hooked.fire", Keyboard.KEY_C);
    private static final KeyBinding RETRACT = new SharedKey("key.hooked.retract", Keyboard.KEY_C);
    private static final KeyBinding RELEASE = new SharedKey("key.hooked.release", Keyboard.KEY_SPACE);
    private boolean firePressed;
    private boolean retractPressed;
    private boolean releasePressed;
    private int fireCooldown;

    private ClientInputHandler() {}

    public static void register() {
        ClientRegistry.registerKeyBinding(FIRE);
        ClientRegistry.registerKeyBinding(RETRACT);
        ClientRegistry.registerKeyBinding(RELEASE);
        FMLCommonHandler.instance()
            .bus()
            .register(INSTANCE);
    }

    public static String getFireKeyName() {
        return GameSettings.getKeyDisplayString(FIRE.getKeyCode());
    }

    public static String getRetractKeyName() {
        return GameSettings.getKeyDisplayString(RETRACT.getKeyCode());
    }

    public static String getReleaseKeyName() {
        return GameSettings.getKeyDisplayString(RELEASE.getKeyCode());
    }

    @SubscribeEvent
    public void onKeyInput(InputEvent.KeyInputEvent event) {
        if (Keyboard.getEventKeyState() && !Keyboard.isRepeatEvent()) {
            queuePress(Keyboard.getEventKey(), shiftDown());
        }
    }

    @SubscribeEvent
    public void onMouseInput(InputEvent.MouseInputEvent event) {
        if (Mouse.getEventButton() >= 0 && Mouse.getEventButtonState()) {
            queuePress(Mouse.getEventButton() - 100, shiftDown());
        }
    }

    private static boolean shiftDown() {
        return Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT);
    }

    private void queuePress(int code, boolean shift) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (code == Keyboard.KEY_NONE || minecraft.currentScreen != null
            || minecraft.thePlayer == null
            || !minecraft.inGameHasFocus) {
            return;
        }
        if (shift && code == RETRACT.getKeyCode()) {
            retractPressed = true;
        } else if (code == FIRE.getKeyCode()) {
            firePressed = true;
        }
        if (code == RELEASE.getKeyCode()) {
            releasePressed = true;
        }
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) {
            return;
        }
        Minecraft minecraft = Minecraft.getMinecraft();
        EntityPlayer player = minecraft.thePlayer;
        if (fireCooldown > 0) {
            fireCooldown--;
        }
        if (minecraft.currentScreen == null && minecraft.inGameHasFocus && player != null) {
            ItemStack stack = ItemHook.findUsableHook(player);
            if (stack != null) {
                processPresses(minecraft, player, ItemHook.getType(stack));
            }
        }
        firePressed = false;
        retractPressed = false;
        releasePressed = false;
    }

    private void processPresses(Minecraft minecraft, EntityPlayer player, HookType type) {
        HookData data = HookData.get(player);
        if (firePressed && fireCooldown == 0 && minecraft.renderViewEntity != null) {
            Vec3 aim = Vec3.fromMinecraft(minecraft.renderViewEntity.getLookVec());
            HookNetwork.CHANNEL.sendToServer(new MessageFireHook(aim));
            fireCooldown = HookData.COOLDOWN_TICKS;
        }
        if (retractPressed) {
            UUID target = HookTarget
                .find(Vec3.eye(player), Vec3.waist(player), Vec3.fromMinecraft(player.getLookVec()), data.getHooks());
            if (target != null) {
                data.predictRetract(target);
                HookNetwork.CHANNEL.sendToServer(new MessageRetractHook(target));
            }
        }
        if (releasePressed && !type.usesFlight()
            && data.getHooks()
                .stream()
                .anyMatch(hook -> hook.getStatus() != HookStatus.RETRACTING)) {
            boolean boost = !player.isSneaking();
            data.predictRetractAll(boost);
            HookNetwork.CHANNEL.sendToServer(new MessageRetractAll(boost));
        }
    }

    /**
     * Vanilla 1.7.10 dispatches a physical key to only one binding. Keep the hook controls visible
     * and remappable, and consume physical input independently so Space still reaches vanilla jump.
     */
    private static final class SharedKey extends KeyBinding {

        private final int defaultCode;
        private int code;

        private SharedKey(String description, int defaultCode) {
            super(description, Keyboard.KEY_NONE, "key.categories.hooked");
            this.defaultCode = defaultCode;
            this.code = defaultCode;
        }

        @Override
        public int getKeyCodeDefault() {
            return defaultCode;
        }

        @Override
        public int getKeyCode() {
            return code;
        }

        @Override
        public void setKeyCode(int code) {
            this.code = code;
        }
    }
}
