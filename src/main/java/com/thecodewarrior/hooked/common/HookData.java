package com.thecodewarrior.hooked.common;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.common.IExtendedEntityProperties;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.common.util.ForgeDirection;

import com.thecodewarrior.hooked.HookedConfig;
import com.thecodewarrior.hooked.HookedMod;
import com.thecodewarrior.hooked.item.ItemHook;
import com.thecodewarrior.hooked.network.HookNetwork;
import com.thecodewarrior.hooked.network.MessageHookSync;

import cpw.mods.fml.common.network.NetworkRegistry.TargetPoint;

public final class HookData implements IExtendedEntityProperties {

    public static final String IDENTIFIER = HookedMod.MODID + ":hooks";
    public static final int COOLDOWN_TICKS = 6;
    public static final int MAX_VISIBLE_HOOKS = HookStats.MAX_ANCHORS * 2;
    private static final int SYNC_RANGE = 160;
    // ReHooked clips from the projectile position to its projected eye position (0.85 * its 0.5-block height).
    private static final Vec3 PROJECTILE_EYE_OFFSET = new Vec3(0.0D, 0.425D, 0.0D);

    private final List<HookAnchor> hooks = new ArrayList<HookAnchor>();
    private final Map<UUID, Integer> pendingRetractions = new HashMap<UUID, Integer>();
    private EntityPlayer player;
    private HookType hookType;
    private Vec3 center;
    private Vec3 lastPosition;
    private Vec3 momentum;
    private Vec3 lastPullBeforeRelease;
    private int cooldown;
    private int ticksSinceSync;
    private boolean boundedFlight;
    private boolean grantedPermission;
    private boolean startedFlying;
    private boolean dirty;

    public static HookData get(EntityPlayer player) {
        HookData data = (HookData) player.getExtendedProperties(IDENTIFIER);
        if (data == null) {
            data = new HookData();
            player.registerExtendedProperties(IDENTIFIER, data);
            data.init(player, player.worldObj);
        }
        return data;
    }

    @Override
    public void init(net.minecraft.entity.Entity entity, World world) {
        player = (EntityPlayer) entity;
    }

    public List<HookAnchor> getHooks() {
        return Collections.unmodifiableList(hooks);
    }

    public HookType getHookType() {
        return hookType;
    }

    public Vec3 getCenter() {
        return center;
    }

    public int getCooldown() {
        return cooldown;
    }

    public boolean hasPlantedHooks() {
        return countPlanted() > 0;
    }

    public void fire(Vec3 requestedDirection) {
        if (player == null || player.worldObj.isRemote || cooldown > 0) {
            return;
        }
        ItemStack stack = ItemHook.findUsableHook(player);
        HookType type = ItemHook.getType(stack);
        if (type == null) {
            clear();
            return;
        }
        if (hookType != type) {
            clear();
            hookType = type;
        }
        int maximum = ItemHook.isInhibited(stack) ? 1 : type.getCount();
        trimActive(maximum - 1);
        if (hooks.size() >= MAX_VISIBLE_HOOKS) {
            // Active hooks are capped at half the snapshot capacity.
            for (Iterator<HookAnchor> iterator = hooks.iterator(); iterator.hasNext();) {
                if (iterator.next()
                    .getStatus() == HookStatus.RETRACTING) {
                    iterator.remove();
                    break;
                }
            }
        }
        Vec3 direction = requestedDirection == null ? Vec3.ZERO : requestedDirection.normalize();
        if (direction.lengthSquared() < 0.99D) {
            direction = Vec3.fromMinecraft(player.getLookVec())
                .normalize();
        }
        hooks.add(new HookAnchor(UUID.randomUUID(), Vec3.eye(player), direction, HookStatus.EXTENDING));
        HookFeedback.shot(player);
        cooldown = COOLDOWN_TICKS;
        syncNow();
    }

    private void trimActive(int limit) {
        int active = 0;
        // Keep the newest active hooks when replacing an anchor or inhibiting a multi-hook item.
        for (int i = hooks.size() - 1; i >= 0; i--) {
            HookAnchor hook = hooks.get(i);
            if (hook.getStatus() != HookStatus.RETRACTING && ++active > limit) {
                startRetracting(hook, true);
            }
        }
    }

    private void startRetracting(HookAnchor hook, boolean manual) {
        if (hook.getStatus() == HookStatus.RETRACTING) {
            return;
        }
        hook.setStatus(HookStatus.RETRACTING);
        dirty = true;
        if (!player.worldObj.isRemote) {
            if (manual) {
                HookFeedback.retract(player, hook);
            } else {
                HookFeedback.miss(player);
            }
        }
    }

    public void retract(UUID id) {
        if (player == null || player.worldObj.isRemote) {
            return;
        }
        for (HookAnchor hook : hooks) {
            if (hook.getId()
                .equals(id)) {
                startRetracting(hook, true);
                updateCenter();
                syncNow();
                return;
            }
        }
    }

    public void predictRetract(UUID id) {
        for (HookAnchor hook : hooks) {
            if (hook.getId()
                .equals(id)) {
                predictRetraction(hook);
                updateCenter();
                return;
            }
        }
    }

    private void predictRetraction(HookAnchor hook) {
        if (hook.getStatus() != HookStatus.RETRACTING) {
            pendingRetractions.put(hook.getId(), player.ticksExisted + 20);
            startRetracting(hook, true);
        }
    }

    public void retractAll(boolean boost) {
        if (player != null && !player.worldObj.isRemote) {
            release(boost);
            syncNow();
        }
    }

    public void predictRetractAll(boolean boost) {
        if (player != null && player.worldObj.isRemote && HookedMod.proxy.isLocalPlayer(player)) {
            release(boost);
        }
    }

    private void release(boolean boost) {
        if (creativeHook() && boost) {
            return;
        }
        if (boost && hasPlantedHooks()) {
            // The release key runs after this tick's pull in ReHooked. Its momentum takes over next tick.
            lastPullBeforeRelease = pullVelocity();
            if (lastPullBeforeRelease != null) {
                Vec3 travelled = lastPosition == null ? Vec3.ZERO : position().subtract(lastPosition);
                momentum = reduceCollisions(HookMotion.releaseVelocity(travelled));
            }
        }
        for (HookAnchor hook : hooks) {
            if (player.worldObj.isRemote) {
                predictRetraction(hook);
            } else {
                startRetracting(hook, true);
            }
        }
        updateCenter();
    }

    private Vec3 position() {
        return new Vec3(player.posX, player.boundingBox.minY, player.posZ);
    }

    private boolean creativeHook() {
        return hookType != null && hookType.usesFlight();
    }

    public void tick() {
        if (player == null) {
            return;
        }
        boolean remoteObserver = player.worldObj.isRemote && !HookedMod.proxy.isLocalPlayer(player);
        if (!remoteObserver) {
            if (cooldown > 0) {
                cooldown--;
            }
            ItemStack stack = ItemHook.findUsableHook(player);
            HookType equipped = ItemHook.getType(stack);
            if (equipped != hookType) {
                clear();
                hookType = equipped;
            }
            if (hookType != null) {
                trimActive(ItemHook.isInhibited(stack) ? 1 : hookType.getCount());
            }
            updateCenter();
            applyMovement();
            lastPosition = position();
        }
        for (HookAnchor hook : hooks) {
            hook.beginTick();
        }
        if (hookType != null) {
            advanceHooks();
        }
        updateCenter();
        if (!player.worldObj.isRemote) {
            ticksSinceSync++;
            if (dirty || !hooks.isEmpty() && ticksSinceSync >= HookedConfig.getStateSyncInterval()) {
                syncNow();
            }
        }
    }

    private void advanceHooks() {
        Vec3 waist = Vec3.waist(player);
        double range = hookType.getRange();
        Iterator<HookAnchor> iterator = hooks.iterator();
        while (iterator.hasNext()) {
            HookAnchor hook = iterator.next();
            Vec3 pos = hook.getPosition();
            double distance = pos.subtract(waist)
                .length();
            switch (hook.getStatus()) {
                case EXTENDING:
                    double speed = hookType.getProjectileSpeed();
                    if (distance > range || hook.hasTravelled() && speed >= range) {
                        startRetracting(hook, false);
                        break;
                    }
                    Vec3 next = pos.add(
                        hook.getDirection()
                            .scale(Math.min(speed, range)));
                    MovingObjectPosition hit = rayTrace(pos, next.add(PROJECTILE_EYE_OFFSET));
                    if (hit == null) {
                        hook.setPosition(next);
                    } else {
                        Vec3 contact = Vec3.fromMinecraft(hit.hitVec);
                        Vec3 shot = contact.subtract(pos)
                            .normalize();
                        hook.setDirection(shot);
                        hook.plant(
                            hit.blockX,
                            hit.blockY,
                            hit.blockZ,
                            ForgeDirection.getOrientation(hit.sideHit),
                            contact.subtract(shot.scale(hookType.getHookLength())));
                        if (!player.worldObj.isRemote) {
                            HookFeedback.hit(player, hook);
                        }
                        dirty = true;
                    }
                    break;
                case PLANTED:
                    if (!player.worldObj.isRemote
                        && (!player.worldObj.blockExists(hook.getBlockX(), hook.getBlockY(), hook.getBlockZ())
                            || player.worldObj.isAirBlock(hook.getBlockX(), hook.getBlockY(), hook.getBlockZ())
                            || creativeHook() && distance > 2.2D * range)) {
                        startRetracting(hook, false);
                    }
                    break;
                case RETRACTING:
                    if (distance < 5.0D) {
                        iterator.remove();
                        dirty = true;
                    } else {
                        Vec3 toPlayer = waist.subtract(pos);
                        hook.setDirection(toPlayer);
                        double playerSpeed = new Vec3(player.motionX, player.motionY, player.motionZ).length();
                        hook.setPosition(pos.add(toPlayer.clampLength(hookType.getRetractSpeed() + playerSpeed)));
                    }
                    break;
                default:
                    break;
            }
        }
    }

    private MovingObjectPosition rayTrace(Vec3 start, Vec3 end) {
        // Ignore fluids and non-colliding decorative blocks, like ClipContext.Block.COLLIDER.
        MovingObjectPosition hit = player.worldObj
            .func_147447_a(start.toMinecraft(), end.toMinecraft(), false, true, false);
        return hit != null && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK ? hit : null;
    }

    private void updateCenter() {
        Vec3 sum = Vec3.ZERO;
        int planted = 0;
        for (HookAnchor hook : hooks) {
            if (hook.getStatus() == HookStatus.PLANTED) {
                sum = sum.add(hook.getPosition());
                planted++;
            }
        }
        center = planted == 0 ? null : sum.scale(1.0D / planted);
    }

    private int countPlanted() {
        int count = 0;
        for (HookAnchor hook : hooks) {
            if (hook.getStatus() == HookStatus.PLANTED) {
                count++;
            }
        }
        return count;
    }

    private Vec3 pullVelocity() {
        if (center == null) {
            return null;
        }
        Vec3 waist = Vec3.waist(player);
        boolean creative = creativeHook();
        Vec3 destination = creative ? RedHookGeometry.closestPoint(hooks, waist) : center;
        Vec3 displacement = destination.subtract(waist);
        if (creative && displacement.lengthSquared() == 0.0D) {
            return null;
        }
        return HookMotion.pullVelocity(
            reduceCollisions(displacement),
            hookType.getPullSpeed(),
            creative && player.worldObj.isRemote);
    }

    private Vec3 reduceCollisions(Vec3 travel) {
        Vec3 waist = Vec3.waist(player);
        Vec3 eye = Vec3.eye(player);
        return new Vec3(
            clipAxis(waist, eye.add(new Vec3(travel.x, 0.0D, 0.0D)), travel.x, 1.0D),
            clipAxis(waist, eye.add(new Vec3(0.0D, travel.y, 0.0D)), travel.y, 1.5D),
            clipAxis(waist, eye.add(new Vec3(0.0D, 0.0D, travel.z)), travel.z, 1.0D));
    }

    private double clipAxis(Vec3 waist, Vec3 end, double travel, double clearance) {
        if (travel == 0.0D) {
            return 0.0D;
        }
        MovingObjectPosition hit = rayTrace(waist, end);
        if (hit == null) {
            return travel;
        }
        double distance = Vec3.fromMinecraft(hit.hitVec)
            .subtract(waist)
            .length();
        return distance <= clearance ? 0.0D : Math.copySign(distance, travel);
    }

    private void applyMovement() {
        int planted = countPlanted();
        setBoundedFlight(creativeHook() && planted >= 2);
        if (planted > 0) {
            player.fallDistance = 0.0F;
            player.onGround = false;
            momentum = null;
            if (player instanceof EntityPlayerMP && ((EntityPlayerMP) player).playerNetServerHandler != null) {
                HookSuspension.hold((EntityPlayerMP) player);
            }
        }
        Vec3 velocity = pullVelocity();
        if (lastPullBeforeRelease != null) {
            velocity = lastPullBeforeRelease;
            lastPullBeforeRelease = null;
        } else if (HookMotion.hasMomentum(momentum) && !player.capabilities.isFlying) {
            velocity = reduceCollisions(momentum);
            momentum = HookMotion.nextMomentum(velocity, player.onGround || player.isInWater());
        } else {
            momentum = null;
        }
        if (velocity != null) {
            player.motionX = velocity.x;
            player.motionY = velocity.y;
            player.motionZ = velocity.z;
        }
    }

    private void setBoundedFlight(boolean enable) {
        // The server owns the ability packet. Keep creative mode and previously equipped flight items intact.
        if (!(player instanceof EntityPlayerMP)) {
            return;
        }
        if (boundedFlight == enable) {
            if (!enable || player.capabilities.allowFlying) {
                return;
            }
            // A removed GTNH flight item or a game-mode change revoked permission while the ropes still hold.
            // Reacquire only a lost permission; a player may deliberately toggle flight off inside the box.
        }
        boundedFlight = enable;
        if (enable) {
            grantedPermission = !player.capabilities.allowFlying;
            startedFlying = !player.capabilities.isFlying;
            player.capabilities.allowFlying = true;
            player.capabilities.isFlying = true;
        } else {
            if (!player.capabilities.isCreativeMode) {
                if (grantedPermission) {
                    player.capabilities.allowFlying = false;
                }
                if (startedFlying || grantedPermission) {
                    player.capabilities.isFlying = false;
                }
            }
            grantedPermission = false;
            startedFlying = false;
        }
        player.sendPlayerAbilities();
    }

    public void clear() {
        hooks.clear();
        pendingRetractions.clear();
        center = null;
        momentum = null;
        lastPullBeforeRelease = null;
        lastPosition = null;
        setBoundedFlight(false);
        dirty = true;
    }

    public void endFlight() {
        setBoundedFlight(false);
    }

    public void syncTo(EntityPlayerMP recipient) {
        HookNetwork.CHANNEL.sendTo(MessageHookSync.fromPlayer(player, this), recipient);
    }

    private void syncNow() {
        MessageHookSync packet = MessageHookSync.fromPlayer(player, this);
        HookNetwork.CHANNEL.sendToAllAround(
            packet,
            new TargetPoint(
                player.dimension,
                player.posX,
                player.posY,
                player.posZ,
                Math.max(SYNC_RANGE, HookedConfig.getMaximumRange() + 16.0D)));
        ticksSinceSync = 0;
        dirty = false;
    }

    public void applySnapshot(MessageHookSync snapshot) {
        Map<UUID, HookAnchor> previous = new HashMap<UUID, HookAnchor>();
        for (HookAnchor hook : hooks) {
            previous.put(hook.getId(), hook);
        }
        hookType = HookType.byOrdinal(snapshot.getHookTypeOrdinal());
        hooks.clear();
        Set<UUID> unconfirmed = new HashSet<UUID>();
        for (HookAnchor hook : snapshot.getHooks()) {
            HookAnchor old = previous.get(hook.getId());
            if (old != null) {
                hook.setPreviousPosition(old.getPreviousPosition());
            }
            Integer expiry = pendingRetractions.get(hook.getId());
            if (expiry != null && player.ticksExisted <= expiry && hook.getStatus() != HookStatus.RETRACTING) {
                hook.setStatus(HookStatus.RETRACTING);
                unconfirmed.add(hook.getId());
            }
            hooks.add(hook);
        }
        pendingRetractions.keySet()
            .retainAll(unconfirmed);
        updateCenter();
    }

    @Override
    public void saveNBTData(NBTTagCompound compound) {
        NBTTagCompound data = new NBTTagCompound();
        data.setByte("type", (byte) (hookType == null ? -1 : hookType.ordinal()));
        data.setBoolean("boundedFlight", boundedFlight);
        data.setBoolean("grantedPermission", grantedPermission);
        data.setBoolean("startedFlying", startedFlying);
        NBTTagList list = new NBTTagList();
        for (HookAnchor hook : hooks) {
            if (hook.getStatus() == HookStatus.PLANTED) {
                list.appendTag(hook.writeToNBT());
            }
        }
        data.setTag("anchors", list);
        compound.setTag(IDENTIFIER, data);
    }

    @Override
    public void loadNBTData(NBTTagCompound compound) {
        hooks.clear();
        if (!compound.hasKey(IDENTIFIER, Constants.NBT.TAG_COMPOUND)) {
            return;
        }
        NBTTagCompound data = compound.getCompoundTag(IDENTIFIER);
        hookType = HookType.byOrdinal(data.getByte("type"));
        boundedFlight = data.getBoolean("boundedFlight");
        grantedPermission = data.getBoolean("grantedPermission");
        startedFlying = data.getBoolean("startedFlying");
        NBTTagList list = data.getTagList("anchors", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < Math.min(list.tagCount(), HookStats.MAX_ANCHORS); i++) {
            HookAnchor anchor = HookAnchor.readFromNBT(list.getCompoundTagAt(i));
            if (anchor.getStatus() == HookStatus.PLANTED) {
                hooks.add(anchor);
            }
        }
        updateCenter();
    }
}
