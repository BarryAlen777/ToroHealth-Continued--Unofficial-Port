/* Forge client port of ToroHealth-Continued, GPL-3.0-only. */
package net.kairost.torohealth;

import java.util.IdentityHashMap;
import java.util.Map;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.*;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

final class ClientHooks {
    private final Map<LivingEntity, BarState> states = new IdentityHashMap<>();
    private ClientLevel level;
    private LivingEntity target, hudTarget;
    private int hudAge;

    static void initialize() {
        var hooks = new ClientHooks();
        var loading = ModLoadingContext.get();
        loading.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        loading.registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new SettingsScreen(parent)));
        FMLJavaModLoadingContext.get().getModEventBus().addListener(hooks::registerOverlay);
        MinecraftForge.EVENT_BUS.addListener(hooks::tick);
        MinecraftForge.EVENT_BUS.addListener(hooks::renderBar);
    }

    private void registerOverlay(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("target", (gui, graphics, partial, width, height) -> {
            var mc = Minecraft.getInstance();
            if (!active(mc) || mc.options.hideGui || mc.options.renderDebug || !ClientConfig.HUD.get()) return;
            var entity = hudTarget;
            if (entity != null && !entity.isRemoved() && visible(entity, mc)
                    && (!ClientConfig.HUD_HURT.get() || entity.getHealth() < entity.getMaxHealth())) {
                HealthDisplay.drawHud(graphics, width, height, partial, entity, states.get(entity));
            }
        });
    }

    private void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getInstance();
        if (!active(mc)) {
            if (level != null) clear(null);
            return;
        }
        if (level != mc.level) clear(mc.level);
        if (mc.isPaused()) return;
        boolean floating = ClientConfig.PARTICLES.get();
        boolean hud = ClientConfig.HUD.get();
        var mode = ClientConfig.WORLD.get();
        boolean bars = mode != ClientConfig.Visibility.NONE;
        target = hud || bars && ClientConfig.WORLD_TARGET.get() ? findTarget(mc) : null;
        if (target != null) {
            hudTarget = target;
            hudAge = 0;
        } else if (hudTarget != null && (hudTarget.isRemoved() || ++hudAge > ClientConfig.HUD_DELAY.get())) {
            hudTarget = null;
        }
        var camera = mc.getCameraEntity();
        if (camera == null) return;
        int particleDistance = floating ? ClientConfig.PARTICLE_DISTANCE.get() : 0;
        int barDistance = bars ? ClientConfig.WORLD_DISTANCE.get() : 0;
        int range = Math.max(particleDistance, barDistance);
        if (range > 0) {
            double limit = range * range;
            for (Entity entity : level.entitiesForRendering()) {
                if (entity instanceof LivingEntity living && living != camera && eligible(living, mc)
                        && !living.isRemoved() && camera.distanceToSqr(living) <= limit) {
                    update(living, mc, particleDistance, camera);
                }
            }
        }
        states.keySet().removeIf(entity -> entity.isRemoved() || !eligible(entity, mc)
                || entity != hudTarget && (entity == camera || range == 0 || camera.distanceToSqr(entity) > range * range));
        if (hudTarget != null && eligible(hudTarget, mc)
                && (range == 0 || camera.distanceToSqr(hudTarget) > range * range || hudTarget == camera)) {
            update(hudTarget, mc, 0, camera);
        }
    }

    private void update(LivingEntity entity, Minecraft mc, int distance, Entity camera) {
        float health = Math.min(entity.getHealth(), entity.getMaxHealth());
        int delta = states.computeIfAbsent(entity, ignored -> new BarState(health)).tick(health);
        if (delta != 0 && distance > 0 && camera.distanceToSqr(entity) <= distance * distance) {
            mc.particleEngine.add(new HealthChangeParticle(level, entity, delta));
        }
    }

    private void clear(ClientLevel newLevel) {
        states.clear();
        target = hudTarget = null;
        hudAge = 0;
        level = newLevel;
    }

    static boolean active(Minecraft mc) {
        return mc.player != null && mc.level != null && ClientConfig.SPEC.isLoaded() && ClientConfig.ENABLED.get();
    }

    static boolean visible(Entity entity, Minecraft mc) {
        return !entity.isSpectator() && (!entity.isInvisibleTo(mc.player) || entity.isCurrentlyGlowing()
                || entity.isOnFire() || entity instanceof LivingEntity living && living.getArmorCoverPercentage() > 0);
    }

    private static boolean eligible(LivingEntity entity, Minecraft mc) {
        return !(entity instanceof ArmorStand) && visible(entity, mc);
    }

    private LivingEntity findTarget(Minecraft mc) {
        var camera = mc.getCameraEntity();
        if (camera == null) return null;
        int distance = ClientConfig.HUD_DISTANCE.get();
        Vec3 start = camera.getEyePosition();
        Vec3 ray = camera.getViewVector(1f).scale(distance);
        Vec3 end = start.add(ray);
        var context = new ClipContext(start, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, camera);
        var block = BlockGetter.traverseBlocks(start, end, context, (clip, pos) -> {
            if (!mc.level.hasChunk(pos.getX() >> 4, pos.getZ() >> 4)) {
                return net.minecraft.world.phys.BlockHitResult.miss(Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP, pos);
            }
            var state = mc.level.getBlockState(pos);
            if (!state.canOcclude()) return null;
            return mc.level.clipWithInteractionOverride(start, end, pos, clip.getBlockShape(state, mc.level, pos), state);
        }, clip -> null);
        double limit = block == null ? (double) distance * distance : Math.min((double) distance * distance, start.distanceToSqr(block.getLocation()));
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(camera, start, end,
                camera.getBoundingBox().expandTowards(ray).inflate(1),
                entity -> entity.isPickable() && (entity instanceof LivingEntity living && eligible(living, mc)
                        || entity instanceof EnderDragonPart part && visible(part.parentMob, mc)), limit);
        if (hit == null) return null;
        Entity entity = hit.getEntity();
        return entity instanceof EnderDragonPart part ? part.parentMob : (LivingEntity) entity;
    }

    private void renderBar(RenderLivingEvent.Post<?, ?> event) {
        var mc = Minecraft.getInstance();
        if (!active(mc) || mc.options.hideGui || mc.getCameraEntity() == null || HealthDisplay.renderingPortrait) return;
        var mode = ClientConfig.WORLD.get();
        if (mode == ClientConfig.Visibility.NONE || mode == ClientConfig.Visibility.WHEN_HOLDING_WEAPON
                && !weapon(mc.player.getMainHandItem()) && !weapon(mc.player.getOffhandItem())) return;
        var entity = event.getEntity();
        int distance = ClientConfig.WORLD_DISTANCE.get();
        if (entity == mc.player || entity == mc.getCameraEntity() || !entity.isAlive() || !eligible(entity, mc)
                || entity.isVehicle() || mc.getCameraEntity().distanceToSqr(entity) > distance * distance
                || ClientConfig.WORLD_TARGET.get() && target != entity
                || ClientConfig.WORLD_HURT.get() && entity.getHealth() >= entity.getMaxHealth()) return;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        try {
            pose.translate(0, entity.getBbHeight() + 0.5, 0);
            pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
            pose.scale(-0.025f, -0.025f, 0.025f);
            var buffer = event.getMultiBufferSource().getBuffer(RenderType.text(HealthDisplay.BARS));
            var matrix = pose.last().pose();
            int light = ClientConfig.WORLD_BRIGHT.get() ? LightTexture.FULL_BRIGHT : event.getPackedLight();
            var health = HealthDisplay.layers(entity, states.get(entity), event.getPartialTick(), 40);
            int trailEnd = Math.max(health.current(), health.trail());
            quad(buffer, matrix, 0, health.current(), health.color(), light);
            quad(buffer, matrix, health.current(), trailEnd, health.trailColor(), light);
            quad(buffer, matrix, trailEnd, 40, 0x808080, light);
        } finally {
            pose.popPose();
        }
    }

    private static void quad(com.mojang.blaze3d.vertex.VertexConsumer b, org.joml.Matrix4f matrix,
                             int start, int end, int rgb, int light) {
        if (start >= end) return;
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, blue = rgb & 255;
        float x0 = -20 + start, x1 = -20 + end, u0 = start / 256f, u1 = end / 256f;
        b.vertex(matrix, x0, 5, 0).color(r, g, blue, 255).uv(u0, 140 / 256f).uv2(light).endVertex();
        b.vertex(matrix, x1, 5, 0).color(r, g, blue, 255).uv(u1, 140 / 256f).uv2(light).endVertex();
        b.vertex(matrix, x1, 0, 0).color(r, g, blue, 255).uv(u1, 135 / 256f).uv2(light).endVertex();
        b.vertex(matrix, x0, 0, 0).color(r, g, blue, 255).uv(u0, 135 / 256f).uv2(light).endVertex();
    }

    private static boolean weapon(ItemStack stack) {
        Item item = stack.getItem();
        return item instanceof SwordItem || item instanceof AxeItem || item instanceof BowItem
                || item instanceof CrossbowItem || item instanceof TridentItem
                || item instanceof ThrowablePotionItem || item instanceof EndCrystalItem;
    }
}
