package net.kairost.torohealth.mixin;

import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.TickRateManager;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.Entity;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.util.LightCoordsUtil;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.kairost.torohealth.client.render.InWorldBarRenderer;
import net.kairost.torohealth.config.ModConfig;


@Mixin(LevelExtractor.class)
public abstract class LevelExtractorMixin {
    @Final
    @Shadow
    private Minecraft minecraft;

    @Final
    @Shadow
    private LevelRenderState levelRenderState;

    @Shadow
    private ClientLevel level;

    @Final
    @Shadow
    private LevelRenderer levelRenderer;

    @Shadow
    public abstract boolean isEntityVisible(
        final Entity entity, final Frustum frustum, final double camX, final double camY, final double camZ, final float partialTicks, final long chunkFadeDuration
    );

    @Inject(method = "extract", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/particle/ParticleEngine;extract(Lnet/minecraft/client/renderer/state/level/ParticlesRenderState;Lnet/minecraft/client/renderer/culling/Frustum;Lnet/minecraft/client/Camera;F)V"))
    private void torohealth$render_AddInWorldBarsToBatch(
        DeltaTracker deltaTracker,
        Camera camera,
        float deltaPaitialTick,
        CallbackInfo callbackInfo,
        @Local(ordinal = 0) Frustum frustum
    ) {
        Vec3 cameraPos = camera.position();
        double camX = cameraPos.x();
        double camY = cameraPos.y();
        double camZ = cameraPos.z();
        TickRateManager tickRateManager = this.minecraft.level.tickRateManager();
        Entity.setViewScale(Mth.clamp(this.minecraft.options.getEffectiveRenderDistance() / 8.0, 1.0, 2.5) * this.minecraft.options.entityDistanceScaling().get());
        long chunkFadeDuration = Util.toMillis(this.minecraft.options.chunkSectionFadeInTime().get());

        EntityRenderDispatcher entityRenderDispatcher = this.levelRenderer.entityRenderDispatcher();
        for (Entity entity : this.level.entitiesForRendering()) {
            int light = ModConfig.INSTANCE.inWorldBarOptions.inWorldBarLightMode.equals(ModConfig.InWorldBarLightMode.FULL_BRIGHT) ? LightCoordsUtil.FULL_BRIGHT : entityRenderDispatcher.getPackedLightCoords(entity, deltaPaitialTick);
            float entityPartialTicks = deltaTracker.getGameTimeDeltaPartialTick(!tickRateManager.isEntityFrozen(entity));
            if (this.isEntityVisible(entity, frustum, camX, camY, camZ, entityPartialTicks, chunkFadeDuration)
                && (entity != camera.entity() || camera.isDetached() || camera.entity() instanceof LivingEntity && ((LivingEntity)camera.entity()).isSleeping())
                && (!(entity instanceof LocalPlayer) || camera.entity() == entity)) {
                if (entity.tickCount == 0) {
                    entity.xOld = entity.getX();
                    entity.yOld = entity.getY();
                    entity.zOld = entity.getZ();
                }
                InWorldBarRenderer.render(entity, camera, deltaPaitialTick, light, entityRenderDispatcher);
            }
        }
        this.levelRenderState.particlesRenderState.add(InWorldBarRenderer.getSubmittable());
    }
}
