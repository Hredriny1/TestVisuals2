package fun.enoughvisuals.ui.clickgui;

import fun.enoughvisuals.systems.debug.ModLog;
import fun.enoughvisuals.utils.font.CustomFontRenderer;
import fun.enoughvisuals.utils.font.CustomFontRenderer.FontWeight;
import fun.enoughvisuals.utils.render.RenderUtil;
import fun.enoughvisuals.utils.render.blur.GlassUtil;
import net.minecraft.client.gui.DrawContext;

import java.util.List;

public final class ConsolePanel {
    private static final int ERROR_COLOR = 0xFFFF5A5A;
    private static final int WARN_COLOR = 0xFFFFB84D;
    private static final int INFO_COLOR = 0xFF6EE7A0;
    private static final int TIME_COLOR = 0xFF8A8498;
    private static final int BG = 0xFF111018;

    private float scroll;
    private float scrollTarget;

    public void render(DrawContext ctx, float x, float y, float w, float h, float scale, float alpha) {
        if (alpha < 0.01f) return;
        float radius = 10f * scale;
        RenderUtil.drawShadow(ctx, x, y, w, h, radius, 12f * scale,
                RenderUtil.withAlpha(0x050309, 0.4f * alpha));
        GlassUtil.drawGlassPanel(ctx, x, y, w, h, radius, BG & 0x00FFFFFF, 0.88f * alpha, alpha);

        float pad = 10f * scale;
        CustomFontRenderer.drawText(ctx, "Console", x + pad, y + 8f * scale,
                8f * scale, RenderUtil.withAlpha(0xFFE8E4F0, alpha), FontWeight.SEMIBOLD);

        List<ModLog.Entry> entries = ModLog.snapshot();
        float lineH = 11f * scale;
        float textSize = 5.6f * scale;
        float contentY = y + 28f * scale;
        float contentH = h - 38f * scale;
        float maxScroll = Math.max(0f, entries.size() * lineH - contentH);
        scroll = RenderUtil.animate(scroll, scrollTarget, 0.25f, RenderUtil.getFrameDelta());
        scroll = Math.max(0f, Math.min(scroll, maxScroll));

        ctx.enableScissor((int) x, (int) contentY, (int) (x + w), (int) (contentY + contentH));
        float ty = contentY - scroll;
        for (ModLog.Entry e : entries) {
            if (ty + lineH < contentY || ty > contentY + contentH) {
                ty += lineH;
                continue;
            }
            int color = switch (e.level()) {
                case ERROR -> ERROR_COLOR;
                case WARN -> WARN_COLOR;
                default -> INFO_COLOR;
            };
            CustomFontRenderer.drawText(ctx, e.time(), x + pad, ty, textSize,
                    RenderUtil.withAlpha(TIME_COLOR, alpha * 0.7f), FontWeight.REGULAR);
            float timeW = CustomFontRenderer.getTextWidth(e.time(), textSize, FontWeight.REGULAR);
            String msg = e.message();
            if (msg.length() > 60) msg = msg.substring(0, 57) + "...";
            CustomFontRenderer.drawText(ctx, msg, x + pad + timeW + 6f * scale, ty, textSize,
                    RenderUtil.withAlpha(color, alpha), FontWeight.REGULAR);
            ty += lineH;
        }
        ctx.disableScissor();
    }

    public boolean mouseScrolled(double amount) {
        scrollTarget = Math.max(0f, scrollTarget - (float) amount * 20f);
        return true;
    }
}
