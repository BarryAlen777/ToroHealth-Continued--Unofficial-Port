package net.kairost.torohealth;

import java.util.List;
import java.util.Locale;
import java.util.function.IntFunction;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.common.ForgeConfigSpec.ConfigValue;
import static net.kairost.torohealth.ClientConfig.*;

final class SettingsScreen extends Screen {
    private final Screen parent;
    private int page;
    private int w, left, right, start;
    private EditBox[] colors;

    SettingsScreen(Screen parent) {
        super(text("title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        w = Math.min(154, (width - 18) / 2);
        left = width / 2 - w - 3;
        right = width / 2 + 3;
        start = 46;
        colors = null;
        if (!SPEC.isLoaded()) {
            addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
                    .bounds(width / 2 - 75, height - 26, 150, 20).build());
            return;
        }
        var pages = List.of("hud", "world", "colors");
        addRenderableWidget(CycleButton.builder((String value) -> text("page." + value)).withValues(pages)
                .withInitialValue(pages.get(page)).create(width / 2 - 90, 19, 180, 20, text("page"), (button, value) -> {
                    save();
                    page = pages.indexOf(value);
                    rebuildWidgets();
                }));
        switch (page) {
            case 0 -> {
                toggle("enabled", ENABLED, 0, false);
                toggle("hud", HUD, 0, true);
                toggle("portrait", PORTRAIT, 1, false);
                toggle("hurt", HUD_HURT, 1, true);
                cycle("frame", FRAME, Frame.values(), 2, false);
                cycle("change", CHANGE, Change.values(), 2, true);
                cycle("anchor", ANCHOR, Anchor.values(), 3, false);
                intSlider("hudDistance", HUD_DISTANCE, 4, 128, 3, true);
                intSlider("marginX", HUD_X, 0, 1000, 4, false);
                intSlider("marginY", HUD_Y, 0, 1000, 4, true);
                slider("scale", i -> String.format(Locale.ROOT, "%.1f", i / 10.0), 5, 30,
                        (int) Math.round(HUD_SCALE.get() * 10), i -> HUD_SCALE.set(i / 10.0), 5, false);
                intSlider("delay", HUD_DELAY, 0, 200, 5, true);
            }
            case 1 -> {
                cycle("visibility", WORLD, Visibility.values(), 0, false);
                toggle("hurt", WORLD_HURT, 0, true);
                toggle("target", WORLD_TARGET, 1, false);
                toggle("bright", WORLD_BRIGHT, 1, true);
                intSlider("distance", WORLD_DISTANCE, 4, 128, 2, false);
                toggle("particles", PARTICLES, 3, false);
                toggle("bright", PARTICLE_BRIGHT, 3, true);
                intSlider("distance", PARTICLE_DISTANCE, 4, 128, 4, false);
            }
            case 2 -> {
                colors = new EditBox[6];
                color("damage", DAMAGE_COLOR, 0);
                color("heal", HEAL_COLOR, 1);
                color("friend", FRIEND, 2);
                color("friendTrail", FRIEND_TRAIL, 3);
                color("foe", FOE, 4);
                color("foeTrail", FOE_TRAIL, 5);
            }
        }
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
                .bounds(width / 2 - 75, height - 26, 150, 20).build());
    }

    private int x(boolean second) { return second ? right : left; }
    private int y(int row) { return start + row * Math.min(23, Math.max(14, (height - start - 31) / 6)); }
    private int buttonHeight() { return Math.min(20, Math.max(13, (height - start - 33) / 6)); }
    private void toggle(String label, ConfigValue<Boolean> config, int row, boolean second) {
        addRenderableWidget(CycleButton.onOffBuilder(config.get()).create(x(second), y(row), w, buttonHeight(), text(label),
                (button, value) -> config.set(value)));
    }

    private <E extends Enum<E>> void cycle(String label, ConfigValue<E> config, E[] values, int row, boolean second) {
        addRenderableWidget(CycleButton.<E>builder(value -> text(value.name().toLowerCase(Locale.ROOT)))
                .withValues(values).withInitialValue(config.get()).create(x(second), y(row), w, buttonHeight(), text(label),
                        (button, value) -> config.set(value)));
    }

    private void intSlider(String label, ConfigValue<Integer> config, int min, int max, int row, boolean second) {
        slider(label, Integer::toString, min, max, config.get(), config::set, row, second);
    }

    private void slider(String label, IntFunction<String> format, int min, int max, int initial,
                        java.util.function.IntConsumer change, int row, boolean second) {
        addRenderableWidget(new AbstractSliderButton(x(second), y(row), w, buttonHeight(),
                sliderText(label, format.apply(initial)), (double) (initial - min) / (max - min)) {
            private int current() { return min + (int) Math.round(value * (max - min)); }
            @Override protected void updateMessage() { setMessage(sliderText(label, format.apply(current()))); }
            @Override protected void applyValue() { change.accept(current()); }
        });
    }

    private static Component sliderText(String label, String value) {
        return Component.translatable("options.generic_value", text(label), value);
    }

    private static final String[] COLOR_LABELS = {"damage", "heal", "friend", "friendTrail", "foe", "foeTrail"};

    private void color(String label, ConfigValue<Integer> config, int index) {
        int row = index / 2;
        int xpos = x(index % 2 == 1);
        EditBox input = new EditBox(font, xpos + w - 55, y(row) + 1, 55, 17, text(label));
        input.setMaxLength(7);
        input.setValue(String.format(Locale.ROOT, "#%06X", config.get()));
        input.setFilter(s -> s.matches("#?[0-9a-fA-F]{0,6}"));
        input.setResponder(s -> {
            String digits = s.startsWith("#") ? s.substring(1) : s;
            input.setTextColor(digits.length() == 6 ? 0xFFFFFF : 0xFF7777);
            if (digits.length() == 6) config.set(Integer.parseInt(digits, 16));
        });
        colors[index] = input;
        addRenderableWidget(input);
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partial) {
        renderBackground(gui);
        super.render(gui, mouseX, mouseY, partial);
        gui.drawCenteredString(font, title, width / 2, 6, 0xFFFFFF);
        if (colors != null) {
            for (int i = 0; i < colors.length; i++) {
                gui.drawString(font, text(COLOR_LABELS[i]), x(i % 2 == 1), y(i / 2) + 5, 0xFFFFFF);
            }
            gui.drawCenteredString(font, text("hex"), width / 2, y(3) + 4, 0xBBBBBB);
        }
    }

    private static void save() { if (SPEC.isLoaded()) SPEC.save(); }
    @Override public void removed() { save(); }
    @Override public void onClose() { minecraft.setScreen(parent); }
    private static Component text(String key) { return Component.translatable("torohealth.settings." + key); }
}
