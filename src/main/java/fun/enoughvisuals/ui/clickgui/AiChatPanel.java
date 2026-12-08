package fun.enoughvisuals.ui.clickgui;

import fun.enoughvisuals.systems.ai.AiAgentService;
import fun.enoughvisuals.utils.font.CustomFontRenderer;
import fun.enoughvisuals.utils.render.RenderUtil;
import net.minecraft.client.gui.DrawContext;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public final class AiChatPanel {
    private final List<ChatLine> lines = new ArrayList<>();
    private String input = "";
    private boolean focused;
    private boolean thinking;

    public AiChatPanel() {
        lines.add(new ChatLine(false, "Привет! Я Claude. Спроси про любой модуль или скажи что включить / настроить."));
    }

    public void render(DrawContext ctx, float x, float y, float w, float h, float scale, int mouseX, int mouseY, float alpha) {
        int bg = 0xCC111018;
        RenderUtil.drawRoundedRect(ctx.getMatrices(), x, y, w, h, 10f * scale, bg);

        CustomFontRenderer.drawString(ctx, "Claude", x + 12 * scale, y + 10 * scale, 0xFFFFFFFF, 1.1f * scale);
        CustomFontRenderer.drawString(ctx, "AI Assistant", x + 12 * scale, y + 22 * scale, 0xFFB9B3C7, 0.8f * scale);

        float msgY = y + 40 * scale;
        float maxH = h - 70 * scale;
        int start = Math.max(0, lines.size() - 7);
        for (int i = start; i < lines.size(); i++) {
            ChatLine line = lines.get(i);
            int color = line.fromAi ? 0xFFE8E4F0 : 0xFF7F94DD;
            String prefix = line.fromAi ? "Claude: " : "You: ";
            CustomFontRenderer.drawString(ctx, prefix + line.text, x + 10 * scale, msgY, color, 0.85f * scale);
            msgY += 14 * scale;
            if (msgY > y + maxH) break;
        }

        if (thinking) {
            CustomFontRenderer.drawString(ctx, "Claude is thinking...", x + 10 * scale, y + h - 52 * scale, 0xFF7D778A, 0.75f * scale);
        }

        float ix = x + 8 * scale;
        float iy = y + h - 32 * scale;
        float iw = w - 16 * scale;
        float ih = 22 * scale;
        RenderUtil.drawRoundedRect(ctx.getMatrices(), ix, iy, iw, ih, 6f * scale, focused ? 0xFF1C1924 : 0xFF15131C);
        String display = input.isEmpty() && !focused ? "Спросите Claude..." : input;
        int textColor = input.isEmpty() && !focused ? 0xFF7D778A : 0xFFFFFFFF;
        CustomFontRenderer.drawString(ctx, display, ix + 6 * scale, iy + 6 * scale, textColor, 0.9f * scale);
    }

    public boolean mouseClicked(float mx, float my, int button, float x, float y, float w, float h, float scale) {
        float ix = x + 8 * scale;
        float iy = y + h - 32 * scale;
        float iw = w - 16 * scale;
        float ih = 22 * scale;
        if (mx >= ix && mx <= ix + iw && my >= iy && my <= iy + ih) {
            focused = true;
            return true;
        }
        focused = false;
        return false;
    }

    public boolean keyPressed(int key, int scancode, int modifiers) {
        if (!focused) return false;
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            if (!input.trim().isEmpty()) {
                sendMessage(input.trim());
                input = "";
            }
            return true;
        }
        if (key == GLFW.GLFW_KEY_BACKSPACE && !input.isEmpty()) {
            input = input.substring(0, input.length() - 1);
            return true;
        }
        return false;
    }

    public boolean charTyped(char chr, int modifiers) {
        if (!focused) return false;
        if (chr >= 32) {
            input += chr;
            return true;
        }
        return false;
    }

    private void sendMessage(String text) {
        lines.add(new ChatLine(false, text));
        thinking = true;
        AiAgentService.get().send(text).thenAccept(reply -> {
            thinking = false;
            lines.add(new ChatLine(true, reply));
        });
    }

    private record ChatLine(boolean fromAi, String text) {}
}
