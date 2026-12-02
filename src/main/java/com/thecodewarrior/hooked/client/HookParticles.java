package com.thecodewarrior.hooked.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import net.minecraftforge.client.event.TextureStitchEvent;

import com.thecodewarrior.hooked.common.HookAnchor;
import com.thecodewarrior.hooked.common.HookData;
import com.thecodewarrior.hooked.common.HookStatus;
import com.thecodewarrior.hooked.common.HookType;
import com.thecodewarrior.hooked.common.Vec3;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;

public final class HookParticles {

    private IIcon redSprite;
    private IIcon enderSprite;

    @SubscribeEvent
    public void stitch(TextureStitchEvent.Pre event) {
        if (event.map.getTextureType() == 1) {
            redSprite = event.map.registerIcon("hooked:particles/bar");
            enderSprite = event.map.registerIcon("hooked:particles/star");
        }
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side != Side.CLIENT) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer owner = event.player;
        HookData data = HookData.get(owner);
        HookType type = data.getHookType();
        if ((type != HookType.ENDER && type != HookType.RED) || mc.effectRenderer == null
            || mc.renderViewEntity == null) {
            return;
        }
        boolean red = type == HookType.RED;
        IIcon sprite = red ? redSprite : enderSprite;
        Vec3 waist = Vec3.waist(owner);
        Vec3 view = Vec3.eye(mc.renderViewEntity)
            .subtract(waist);
        Vec3 displacement = new Vec3(
            owner.posX - owner.lastTickPosX,
            owner.posY - owner.lastTickPosY,
            owner.posZ - owner.lastTickPosZ);
        Vec3 velocity = new Vec3(owner.motionX, owner.motionY, owner.motionZ).scale(-0.8D);
        double radius = red ? 0.1D : 0.2D;
        for (HookAnchor hook : data.getHooks()) {
            if (sprite == null || !type.usesFlight() && hook.getStatus() == HookStatus.PLANTED
                && displacement.lengthSquared() <= 0.04D) {
                continue;
            }
            Vec3 delta = hook.getPosition()
                .subtract(waist);
            double distance = delta.length() + 1.0D;
            // Only the part of a long tether near the camera can contribute visible particles.
            double nearestStep = view.dot(delta.normalize());
            int firstStep = (int) Math.max(0.0D, Math.floor(nearestStep - 34.0D));
            double lastStep = Math.min(distance, nearestStep + 34.0D);
            for (int step = firstStep; step < lastStep; step++) {
                int count = 1 + owner.worldObj.rand.nextInt(2);
                for (int i = 0; i < count; i++) {
                    Vec3 pos = waist.add(delta.scale((step + (double) i / count) / distance));
                    if (mc.renderViewEntity.getDistanceSq(pos.x, pos.y, pos.z) > 1024.0D) {
                        continue;
                    }
                    pos.x += radius * owner.worldObj.rand.nextDouble();
                    pos.y += radius * owner.worldObj.rand.nextDouble();
                    pos.z += radius * owner.worldObj.rand.nextDouble();
                    mc.effectRenderer.addEffect(new LinkParticle(owner.worldObj, pos, velocity, red, sprite));
                }
            }
        }
    }

    private static final class LinkParticle extends EntityFX {

        LinkParticle(World world, Vec3 pos, Vec3 velocity, boolean red, IIcon sprite) {
            super(world, pos.x, pos.y, pos.z);
            motionX = velocity.x;
            motionY = velocity.y;
            motionZ = velocity.z;
            prevPosX = pos.x;
            prevPosY = pos.y;
            prevPosZ = pos.z;
            particleScale *= 0.35F;
            particleMaxAge = red ? 1 : 45;
            particleGravity = red ? 0.0F : 0.6F;
            setRBGColorF(red ? 0.86F : 0.64F, 0.0F, red ? 0.0F : 1.0F);
            setAlphaF(red ? 0.5F : 0.6F);
            setParticleIcon(sprite);
        }

        @Override
        public void onUpdate() {
            super.onUpdate();
            // The reference particle uses zero friction: only the first tick inherits player movement.
            motionX = 0.0D;
            motionY = 0.0D;
            motionZ = 0.0D;
        }

        @Override
        public int getFXLayer() {
            return 2;
        }
    }
}
