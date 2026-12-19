/* Ported and modified from ToroHealth-Continued's HealthChangeParticle (GPL-3.0-only). */
package net.kairost.torohealth;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

final class HealthChangeParticle extends Particle {
    private static final MultiBufferSource.BufferSource TEXT = MultiBufferSource.immediate(new BufferBuilder(512));
    private final String text;
    private final int rgb;

    HealthChangeParticle(ClientLevel level, LivingEntity entity, int change) {
        super(level, entity.getX(), entity.getY() + entity.getBbHeight() + 0.35, entity.getZ());
        this.text = Integer.toString(Math.abs(change));
        this.rgb = change > 0 ? ClientConfig.HEAL_COLOR.get() : ClientConfig.DAMAGE_COLOR.get();
        hasPhysics = false;
        lifetime = 42;
        xd = random.nextGaussian() * 0.025;
        yd = 0.11 + random.nextGaussian() * 0.01;
        zd = random.nextGaussian() * 0.025;
        gravity = 0.055f;
        friction = 0.95f;
    }

    @Override
    public void render(VertexConsumer unused, Camera camera, float partialTick) {
        if (!ClientHooks.active(Minecraft.getInstance()) || !ClientConfig.PARTICLES.get()
                || Minecraft.getInstance().options.hideGui) return;
        int opacity = Mth.clamp((int) ((lifetime - age - partialTick) * 255 / 16), 0, 255);
        if (opacity < 8) return;
        var origin = camera.getPosition();
        var pose = new PoseStack();
        pose.translate(Mth.lerp(partialTick, xo, x) - origin.x, Mth.lerp(partialTick, yo, y) - origin.y,
                Mth.lerp(partialTick, zo, z) - origin.z);
        pose.mulPose(camera.rotation());
        pose.scale(-0.025f, -0.025f, 0.025f);
        var font = Minecraft.getInstance().font;
        int light = ClientConfig.PARTICLE_BRIGHT.get() ? LightTexture.FULL_BRIGHT : getLightColor(partialTick);
        font.drawInBatch(text, -font.width(text) / 2f, -font.lineHeight, (opacity << 24) | rgb,
                true, pose.last().pose(), TEXT, Font.DisplayMode.NORMAL, 0, light);
        TEXT.endBatch();
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.CUSTOM;
    }
}
