package dev.fweigel.mobutils.core.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelSubmitContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.LightCoordsUtil;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class WorldTextRenderer {

    private static final float NAMETAG_SCALE = 0.025F;
    private static final int BACKGROUND_COLOR = 0xA0000000;

    private static final Set<String> TEXTS_AWAITING_GLYPH_BAKE = ConcurrentHashMap.newKeySet();

    private WorldTextRenderer() {}

    public static void renderFloatingText(LevelSubmitContext context, String text, double x, double y, double z, int color) {
        if (text == null || text.isEmpty()) return;
        CameraRenderState camera = context.levelState().cameraRenderState;
        PoseStack poseStack = context.poseStack();
        SubmitNodeCollector collector = context.submitNodeCollector();
        Font font = Minecraft.getInstance().font;
        if (camera == null || camera.pos == null || camera.orientation == null
                || poseStack == null || collector == null || font == null) {
            return;
        }

        Component component = Component.literal(text);
        poseStack.pushPose();
        try {
            float width = font.width(component);
            poseStack.translate(x - camera.pos.x, y - camera.pos.y, z - camera.pos.z);
            poseStack.rotate(camera.orientation);
            poseStack.scale(NAMETAG_SCALE, -NAMETAG_SCALE, NAMETAG_SCALE);
            collector.submitText(poseStack, -width / 2.0F, -font.lineHeight / 2.0F,
                    component.getVisualOrderText(), false, Font.DisplayMode.SEE_THROUGH,
                    LightCoordsUtil.FULL_BRIGHT, color, BACKGROUND_COLOR, 0);
        } catch (IllegalStateException glyphBakeInsideRenderPass) {
            TEXTS_AWAITING_GLYPH_BAKE.add(text);
        } finally {
            poseStack.popPose();
        }
    }

    public static void bakePendingGlyphs() {
        if (TEXTS_AWAITING_GLYPH_BAKE.isEmpty()) return;
        Font font = Minecraft.getInstance().font;
        if (font == null) return;
        for (String text : TEXTS_AWAITING_GLYPH_BAKE.toArray(new String[0])) {
            try {
                font.width(Component.literal(text));
                TEXTS_AWAITING_GLYPH_BAKE.remove(text);
            } catch (IllegalStateException ignored) {
            }
        }
    }
}
