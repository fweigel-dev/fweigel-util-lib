package dev.fweigel.mobutils.core.client.ui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.fweigel.mobutils.core.client.sound.SoundVolumes;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;

import java.util.function.Function;

/**
 * Volume slider bound to one {@link SoundVolumes} key, from 0% to 200% with 100% in the middle.
 * Snaps to 5% steps and sticks to 100%. Right-click resets to 100%.
 * Always shows the shared value, so two mods editing the same key stay in sync.
 */
public class SoundVolumeSlider extends AbstractSliderButton {

    private static final float STEP = 0.05f;

    private final String key;
    private final Function<Component, Component> label;
    private boolean dragging;

    /** @param label wraps the percentage text, e.g. {@code pct -> Component.literal("Ghast: ").append(pct)} */
    public SoundVolumeSlider(int x, int y, int width, int height, String key, Function<Component, Component> label) {
        super(x, y, width, height, Component.empty(), toSlider(SoundVolumes.get(key)));
        this.key = key;
        this.label = label;
        setTooltip(Tooltip.create(Component.translatable("fweigel-util-lib.volume.reset_hint")));
        updateMessage();
    }

    public SoundVolumeSlider(int width, String key) {
        this(0, 0, width, 20, key, pct -> pct);
    }

    public String key() {
        return key;
    }

    /** Colored percentage: gray when muted, yellow when lowered, aqua when boosted. */
    public static MutableComponent percentText(float volume) {
        int pct = Math.round(volume * 100);
        if (pct <= 0) return Component.translatable("fweigel-util-lib.volume.muted").withStyle(ChatFormatting.GRAY);
        MutableComponent c = Component.literal(pct + "%");
        if (pct < 100) return c.withStyle(ChatFormatting.YELLOW);
        if (pct > 100) return c.withStyle(ChatFormatting.AQUA);
        return c;
    }

    @Override
    protected void updateMessage() {
        setMessage(label.apply(percentText(toVolume(value))));
    }

    @Override
    protected void applyValue() {
        SoundVolumes.set(key, toVolume(value));
    }

    @Override
    public void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
        // Pick up changes made elsewhere (mute button, another mod) unless the player is dragging.
        if (!dragging) {
            double shared = toSlider(SoundVolumes.get(key));
            if (Math.abs(shared - value) > 1.0E-4) {
                value = shared;
                updateMessage();
            }
        }
        super.extractWidgetRenderState(graphics);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT && active && isMouseOver(event.x(), event.y())) {
            SoundVolumes.reset(key);
            value = toSlider(SoundVolumes.DEFAULT);
            updateMessage();
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        dragging = true;
        super.onClick(event, doubleClick);
    }

    @Override
    public void onRelease(MouseButtonEvent event) {
        dragging = false;
        super.onRelease(event);
    }

    @Override
    public void setFocused(boolean focused) {
        super.setFocused(focused);
        if (!focused) dragging = false;
    }

    public static double toSlider(float volume) {
        return SoundVolumes.clamp(volume) / SoundVolumes.MAX;
    }

    public static float toVolume(double slider) {
        float raw = (float) slider * SoundVolumes.MAX;
        float snapped = Math.round(raw / STEP) * STEP;
        // A little magnet at 100% so "normal" is easy to hit.
        if (Math.abs(raw - SoundVolumes.DEFAULT) < 0.04f) snapped = SoundVolumes.DEFAULT;
        return SoundVolumes.clamp(snapped);
    }
}
