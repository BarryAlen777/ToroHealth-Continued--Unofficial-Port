/* Forge adaptation of ToroHealth-Continued's HUD and bars (GPL-3.0-only). */
package net.kairost.torohealth;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.monster.Enemy;

final class HealthDisplay {
    static final ResourceLocation BARS = ResourceLocation.fromNamespaceAndPath(ToroHealth.ID, "textures/gui/bars.png");
    private static final ResourceLocation FRAME = ResourceLocation.fromNamespaceAndPath(ToroHealth.ID, "textures/gui/frame.png");
    private static final ResourceLocation ICONS = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/gui/icons.png");
    private static final int BAR_WIDTH = 130, FRAME_SIZE = 42;
    static boolean renderingPortrait;

    record Layers(int current, int trail, int color, int trailColor) {}

    static Layers layers(LivingEntity entity, BarState state, float partial, int width) {
        float max = Math.max(1f, entity.getMaxHealth());
        int current = barWidth(entity.getHealth() / max, width);
        int trail = state == null ? current : barWidth(state.trail(partial) / max, width);
        boolean foe = entity instanceof Enemy;
        return new Layers(current, trail, foe ? ClientConfig.FOE.get() : ClientConfig.FRIEND.get(),
                foe ? ClientConfig.FOE_TRAIL.get() : ClientConfig.FRIEND_TRAIL.get());
    }

    private static int barWidth(float fraction, int width) {
        return Mth.ceil(Mth.clamp(fraction, 0f, 1f) * width);
    }

    static void drawHud(GuiGraphics gui, int width, int height, float partial, LivingEntity entity, BarState state) {
        var mc = Minecraft.getInstance();
        var font = mc.font;
        var anchor = ClientConfig.ANCHOR.get();
        boolean left = anchor == ClientConfig.Anchor.TOP_LEFT || anchor == ClientConfig.Anchor.BOTTOM_LEFT;
        boolean top = anchor == ClientConfig.Anchor.TOP_LEFT || anchor == ClientConfig.Anchor.TOP_RIGHT;
        boolean portrait = ClientConfig.PORTRAIT.get() && !(entity instanceof EnderDragon);
        boolean heavy = ClientConfig.FRAME.get() == ClientConfig.Frame.HEAVY;
        int panelWidth = BAR_WIDTH + (portrait ? 49 : 4);
        int panelHeight = portrait ? FRAME_SIZE : 34;
        float scale = (float) Math.min(ClientConfig.HUD_SCALE.get(), Math.min((double) width / panelWidth, (double) height / panelHeight));
        float dx = Mth.clamp((float) ClientConfig.HUD_X.get(), 0f, Math.max(0f, width - panelWidth * scale));
        float dy = Mth.clamp((float) ClientConfig.HUD_Y.get(), 0f, Math.max(0f, height - panelHeight * scale));
        float x = left ? dx : width - dx - scale * panelWidth;
        float y = top ? dy : height - dy - scale * panelHeight;
        gui.pose().pushPose();
        gui.pose().translate(x, y, 0);
        gui.pose().scale(scale, scale, 1f);
        try {
            int info = left && portrait ? 44 : 2;
            int frameX = left ? 0 : panelWidth - FRAME_SIZE;
            if (portrait) {
                int v = (top ? 0 : 42) + (left ? 0 : 84);
                RenderSystem.enableBlend();
                gui.blit(FRAME, heavy ? 0 : frameX, 0, heavy ? 42 : 0, v, heavy ? 179 : FRAME_SIZE, FRAME_SIZE);
                RenderSystem.disableBlend();
            }
            String name = entity.getDisplayName().getString();
            if (font.width(name) > BAR_WIDTH - 3) name = font.plainSubstrByWidth(name, BAR_WIDTH - font.width("…") - 3) + "…";
            gui.drawString(font, name, info + (left ? 2 : BAR_WIDTH - 2 - font.width(name)), 3, 0xFFFFFF);
            Layers health = layers(entity, state, partial, BAR_WIDTH);
            drawStrip(gui, info, 14, BAR_WIDTH, 0x808080, !left);
            if (health.trail > health.current) drawStrip(gui, info, 14, health.trail, health.trailColor, !left);
            if (health.current > 0) drawStrip(gui, info, 14, health.current, health.color, !left);

            int stats = info + 2;
            String hp = Mth.ceil(Math.min(entity.getHealth(), entity.getMaxHealth())) + "/" + Mth.ceil(entity.getMaxHealth());
            RenderSystem.enableBlend();
            gui.blit(ICONS, stats, 22, 16, 0, 9, 9);
            gui.blit(ICONS, stats, 22, 52, 0, 9, 9);
            RenderSystem.disableBlend();
            gui.drawString(font, hp, stats + 11, 23, 0xFFFFFF);
            stats += 15 + font.width(hp);
            if (entity.getArmorValue() > 0) {
                RenderSystem.enableBlend();
                gui.blit(ICONS, stats, 22, 34, 9, 9, 9);
                RenderSystem.disableBlend();
                gui.drawString(font, Integer.toString(entity.getArmorValue()), stats + 10, 23, 0xFFFFFF);
            }
            if (state != null) {
                int change = switch (ClientConfig.CHANGE.get()) {
                    case NONE -> 0;
                    case LAST -> state.lastChange;
                    case CUMULATIVE -> state.cumulativeChange;
                };
                if (change != 0) {
                    String text = (change > 0 ? "+" : "−") + Math.abs(change);
                    gui.drawString(font, text, info + BAR_WIDTH - 2 - font.width(text), 23,
                            change > 0 ? ClientConfig.HEAL_COLOR.get() : ClientConfig.DAMAGE_COLOR.get());
                }
            }
            if (portrait) {
                gui.enableScissor(Mth.floor(x + (frameX + 2) * scale), Mth.floor(y + 2 * scale),
                        Mth.ceil(x + (frameX + FRAME_SIZE - 2) * scale), Mth.ceil(y + (FRAME_SIZE - 2) * scale));
                renderingPortrait = true;
                try {
                    int size = Mth.clamp((int) Math.min(32 / Math.max(0.1f, entity.getBbHeight()),
                            26 / Math.max(0.1f, entity.getBbWidth())), 1, 32);
                    InventoryScreen.renderEntityInInventoryFollowsMouse(gui, frameX + 21, 20 + Math.round(entity.getBbHeight() * size / 2), size,
                            left ? -28f : 28f, -12f, entity);
                } finally {
                    renderingPortrait = false;
                    gui.disableScissor();
                }
            }
        } finally {
            gui.setColor(1f, 1f, 1f, 1f);
            gui.pose().popPose();
        }
    }

    private static void drawStrip(GuiGraphics gui, int x, int y, int width, int color, boolean mirrored) {
        int shift = mirrored ? BAR_WIDTH - width : 0;
        gui.setColor((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f, 1f);
        RenderSystem.enableBlend();
        gui.blit(BARS, x + shift, y, shift, 65, width, 5);
        RenderSystem.disableBlend();
        gui.setColor(1f, 1f, 1f, 1f);
    }

    private HealthDisplay() {}
}
