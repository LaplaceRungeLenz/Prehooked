package com.thecodewarrior.hooked.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;

import org.lwjgl.opengl.GL11;

import com.thecodewarrior.hooked.HookedMod;
import com.thecodewarrior.hooked.common.HookAnchor;
import com.thecodewarrior.hooked.common.HookData;
import com.thecodewarrior.hooked.common.HookType;
import com.thecodewarrior.hooked.common.Vec3;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

public final class HookRenderHandler {

    private static final double CHAIN_HALF_WIDTH = 0.5D;
    private static final HookHeadModel HOOK_HEAD_MODEL = new HookHeadModel();

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.theWorld == null || minecraft.renderViewEntity == null) {
            return;
        }
        double partial = event.partialTicks;
        double cameraX = interpolate(minecraft.renderViewEntity.lastTickPosX, minecraft.renderViewEntity.posX, partial);
        double cameraY = interpolate(minecraft.renderViewEntity.lastTickPosY, minecraft.renderViewEntity.posY, partial);
        double cameraZ = interpolate(minecraft.renderViewEntity.lastTickPosZ, minecraft.renderViewEntity.posZ, partial);

        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT
                | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_TEXTURE_BIT);
        GL11.glPushMatrix();
        GL11.glTranslated(-cameraX, -cameraY, -cameraZ);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        float previousLightX = OpenGlHelper.lastBrightnessX;
        float previousLightY = OpenGlHelper.lastBrightnessY;
        minecraft.entityRenderer.enableLightmap(partial);
        for (Object object : minecraft.theWorld.playerEntities) {
            renderPlayerHooks(minecraft, (EntityPlayer) object, partial);
        }
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, previousLightX, previousLightY);
        minecraft.entityRenderer.disableLightmap(partial);

        GL11.glPopMatrix();
        GL11.glPopAttrib();
    }

    private static void renderPlayerHooks(Minecraft minecraft, EntityPlayer player, double partial) {
        HookData data = HookData.get(player);
        HookType type = data.getHookType();
        if (type == null || data.getHooks()
            .isEmpty()) {
            return;
        }

        Vec3 waist = Vec3.waist(player)
            .add(
                new Vec3(
                    player.lastTickPosX - player.posX,
                    player.lastTickPosY - player.posY,
                    player.lastTickPosZ - player.posZ).scale(1.0D - partial));
        for (HookAnchor hook : data.getHooks()) {
            Vec3 position = hook.interpolatePosition(partial);
            if (type != HookType.RED && type != HookType.ENDER) {
                renderChain(minecraft, type, waist, position);
            }
            renderHookHead(minecraft, type, hook, position);
        }
    }

    private static void renderChain(Minecraft minecraft, HookType type, Vec3 start, Vec3 end) {
        Vec3 axis = end.subtract(start);
        double length = axis.length();
        if (length < 1.0E-5D) {
            return;
        }
        Vec3 normal = axis.scale(1.0D / length);
        Vec3 reference = Math.abs(normal.y) > 0.9D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 firstWidth = normal.cross(reference)
            .normalize()
            .scale(CHAIN_HALF_WIDTH);
        Vec3 secondWidth = normal.cross(firstWidth)
            .normalize()
            .scale(CHAIN_HALF_WIDTH);

        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        minecraft.getTextureManager()
            .bindTexture(texture(type, "chain1"));
        drawRibbon(minecraft.theWorld, start, end, firstWidth, length);
        minecraft.getTextureManager()
            .bindTexture(texture(type, "chain2"));
        drawRibbon(minecraft.theWorld, start, end, secondWidth, length);
    }

    private static void drawRibbon(World world, Vec3 start, Vec3 end, Vec3 width, double length) {
        Tessellator tessellator = Tessellator.instance;
        Vec3 direction = start.subtract(end)
            .scale(1.0D / length);
        // Sample successive chain links so a rope spans the same light gradient as the world.
        int segments = Math.max(1, Math.min(256, (int) Math.ceil(length)));
        tessellator.startDrawingQuads();
        Vec3 from = end;
        double u = 0.0D;
        for (int i = 1; i <= segments; i++) {
            double v = length * i / segments;
            Vec3 to = end.add(direction.scale(v));
            tessellator.setBrightness(lightAt(world, from));
            tessellator.addVertexWithUV(from.x + width.x, from.y + width.y, from.z + width.z, 0.0D, u);
            tessellator.addVertexWithUV(from.x - width.x, from.y - width.y, from.z - width.z, 1.0D, u);
            tessellator.addVertexWithUV(to.x - width.x, to.y - width.y, to.z - width.z, 1.0D, v);
            tessellator.addVertexWithUV(to.x + width.x, to.y + width.y, to.z + width.z, 0.0D, v);
            from = to;
            u = v;
        }
        tessellator.draw();
    }

    private static int lightAt(World world, Vec3 pos) {
        return world.getLightBrightnessForSkyBlocks(
            MathHelper.floor_double(pos.x),
            MathHelper.floor_double(pos.y),
            MathHelper.floor_double(pos.z),
            1);
    }

    private static void renderHookHead(Minecraft minecraft, HookType type, HookAnchor hook, Vec3 position) {
        int light = lightAt(minecraft.theWorld, position);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light & 0xFFFF, light >>> 16);
        minecraft.getTextureManager()
            .bindTexture(texture(type, "hook"));
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glPushMatrix();
        Vec3 direction = hook.getDirection()
            .normalize();
        GL11.glTranslated(position.x, position.y, position.z);
        GL11.glRotatef((float) Math.toDegrees(Math.atan2(direction.x, direction.z)), 0.0F, 1.0F, 0.0F);
        double clampedY = Math.max(-1.0D, Math.min(1.0D, direction.y));
        GL11.glRotatef((float) Math.toDegrees(Math.acos(clampedY)), 1.0F, 0.0F, 0.0F);
        HOOK_HEAD_MODEL.render();
        GL11.glPopMatrix();
    }

    private static ResourceLocation texture(HookType type, String name) {
        return new ResourceLocation(
            HookedMod.MODID,
            "textures/hooks/" + type.getSerializedName() + "/" + name + ".png");
    }

    private static double interpolate(double previous, double current, double partial) {
        return previous + (current - previous) * partial;
    }
}
