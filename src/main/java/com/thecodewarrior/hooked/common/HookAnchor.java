package com.thecodewarrior.hooked.common;

import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;

public final class HookAnchor {

    private final UUID id;
    private Vec3 previousPosition;
    private Vec3 position;
    private Vec3 direction;
    private boolean travelled;
    private HookStatus status;
    private int blockX;
    private int blockY;
    private int blockZ;
    private ForgeDirection side = ForgeDirection.UNKNOWN;

    public HookAnchor(UUID id, Vec3 position, Vec3 direction, HookStatus status) {
        this.id = id;
        this.previousPosition = position;
        this.position = position;
        this.direction = direction.normalize();
        this.status = status;
    }

    public UUID getId() {
        return id;
    }

    public Vec3 getPosition() {
        return position;
    }

    public void beginTick() {
        previousPosition = position;
    }

    public Vec3 getPreviousPosition() {
        return previousPosition;
    }

    public void setPreviousPosition(Vec3 previousPosition) {
        this.previousPosition = previousPosition;
    }

    public Vec3 interpolatePosition(double partial) {
        return previousPosition.add(
            position.subtract(previousPosition)
                .scale(partial));
    }

    public void setPosition(Vec3 position) {
        travelled = true;
        this.position = position;
    }

    public void setTravelled(boolean travelled) {
        this.travelled = travelled;
    }

    public boolean hasTravelled() {
        return travelled;
    }

    public Vec3 getDirection() {
        return direction;
    }

    public void setDirection(Vec3 direction) {
        this.direction = direction.normalize();
    }

    public HookStatus getStatus() {
        return status;
    }

    public void setStatus(HookStatus status) {
        this.status = status;
    }

    public void plant(int x, int y, int z, ForgeDirection side, Vec3 position) {
        blockX = x;
        blockY = y;
        blockZ = z;
        this.side = side == null ? ForgeDirection.UNKNOWN : side;
        this.position = position;
        this.status = HookStatus.PLANTED;
    }

    public int getBlockX() {
        return blockX;
    }

    public int getBlockY() {
        return blockY;
    }

    public int getBlockZ() {
        return blockZ;
    }

    public ForgeDirection getSide() {
        return side;
    }

    public NBTTagCompound writeToNBT() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setLong("idMost", id.getMostSignificantBits());
        tag.setLong("idLeast", id.getLeastSignificantBits());
        tag.setTag("position", position.writeToNBT());
        tag.setTag("direction", direction.writeToNBT());
        tag.setByte("status", (byte) status.ordinal());
        tag.setInteger("blockX", blockX);
        tag.setInteger("blockY", blockY);
        tag.setInteger("blockZ", blockZ);
        tag.setByte("side", (byte) side.ordinal());
        return tag;
    }

    public static HookAnchor readFromNBT(NBTTagCompound tag) {
        HookAnchor anchor = new HookAnchor(
            new UUID(tag.getLong("idMost"), tag.getLong("idLeast")),
            Vec3.readFromNBT(tag.getCompoundTag("position")),
            Vec3.readFromNBT(tag.getCompoundTag("direction")),
            HookStatus.byOrdinal(tag.getByte("status")));
        anchor.blockX = tag.getInteger("blockX");
        anchor.blockY = tag.getInteger("blockY");
        anchor.blockZ = tag.getInteger("blockZ");
        anchor.side = ForgeDirection.getOrientation(tag.getByte("side"));
        return anchor;
    }
}
