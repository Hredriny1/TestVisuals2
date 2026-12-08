package fun.enoughvisuals.ui.clickgui;

import fun.enoughvisuals.systems.ai.AiAgentService;
import fun.enoughvisuals.systems.ai.AiAgentService.ChatMessage;
import fun.enoughvisuals.utils.font.CustomFontRenderer;
import fun.enoughvisuals.utils.font.CustomFontRenderer.FontWeight;
import fun.enoughvisuals.utils.render.RenderUtil;
import net.minecraft.client.gui.DrawContext;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class AiChatPanel {
    public final float x, y, w, h;
    private final List<Message> messages = new ArrayList<>();
    private final StringBuilder input = new StringBuilder();
    private boolean focused = false;
    private boolean thinking = false;
    private float scroll = 0f;
    private final List<ChatMessage> history = new ArrayList<>();

    public AiChatPanel(float x, float y, float w, float h) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
        messages.add(new Message(false, "Чем помочь?\nСпроси про любой модуль или скажи что включить/настроить."));
    }

    public void render(DrawContext context, int mx, int my, float alpha) {
        // Background
        int bg = 0xFF0F0E14;
        RenderUtil.drawRoundedRect(context, x, y, w, h, 12f, withAlpha(bg, alpha));

        // Header
        RenderUtil.drawRoundedRect(context, x, y, w, 36f, 12f, withAlpha(0xFF16141C, alpha));
        // Avatar (Claude star)
        float avX = x + 12f;
        float avY = y + 10f;
        RenderUtil.drawRoundedRect(context, avX, avY, 16f, 16f, 8f, withAlpha(0xFFFF6B35, alpha));
        CustomFontRenderer.drawCenteredText(context, "✦", avX + 8f, avY + 2.5f, 0.7f, FontWeight.MEDIUM, withAlpha(0xFFFFFFFF, alpha));
        CustomFontRenderer.drawText(context, "Claude", x + 34f, y + 10f, 0.85f, FontWeight.SEMIBOLD, withAlpha(0xFFF4F1FA, alpha));
        CustomFontRenderer.drawText(context, thinking ? "Думает..." : "Онлайн", x + 34f, y + 20f, 0.65f, FontWeight.REGULAR, withAlpha(0xFFAAA2BC, alpha));

        // Messages area
        float msgY = y + 44f;
        float msgH = h - 90f;
        RenderUtil.drawRoundedRect(context, x + 8f, msgY, w - 16f, msgH, 8f, withAlpha(0xFF0A090D, alpha));

        float textY = msgY + 8f - scroll;
        for (Message m : messages) {
            float bubbleW = Math.min(w - 40f, CustomFontRenderer.getTextWidth(m.text, 0.75f) + 16f);
            float bubbleX = m.fromUser ? x + w - bubbleW - 16f : x + 16f;
            int bubbleColor = m.fromUser ? 0xFF7F94DD : 0xFF1C1924;
            RenderUtil.drawRoundedRect(context, bubbleX, textY, bubbleW, 22f, 6f, withAlpha(bubbleColor, alpha));
            CustomFontRenderer.drawText(context, m.text, bubbleX + 8f, textY + 6f, 0.75f, FontWeight.REGULAR, withAlpha(0xFFF4F1FA, alpha));
            textY += 28f;
        }

        // Input
        float inputY = y + h - 40f;
        boolean hovered = mx >= x + 10f && mx <= x + w - 10f && my >= inputY && my <= inputY + 28f;
        int inputBg = focused || hovered ? 0xFF1E1A26 : 0xFF15131C;
        RenderUtil.drawRoundedRect(context, x + 10f, inputY, w - 20f, 28f, 8f, withAlpha(inputBg, alpha));
        String display = input.length() == 0 && !focused ? "Спросите про любой модуль..." : input.toString();
        int textColor = input.length() == 0 && !focused ? 0xFF7D778A : 0xFFF4F1FA;
        CustomFontRenderer.drawText(context, display, x + 18f, inputY + 8f, 0.75f, FontWeight.REGULAR, withAlpha(textColor, alpha));

        // Send button
        float sendX = x + w - 38f;
        boolean sendHover = mx >= sendX && mx <= sendX + 22f && my >= inputY + 3f && my <= inputY + 25f;
        RenderUtil.drawRoundedRect(context, sendX, inputY + 4f, 22f, 20f, 6f, withAlpha(sendHover ? 0xFF9699F0 : 0xFF7F94DD, alpha));
        CustomFontRenderer.drawCenteredText(context, "➤", sendX + 11f, inputY + 7f, 0.7f, FontWeight.MEDIUM, withAlpha(0xFFFFFFFF, alpha));
    }

    public boolean mouseClicked(double mx, double my, int button) {
        float inputY = y + h - 40f;
        if (mx >= x + 10f && mx <= x + w - 10f && my >= inputY && my <= inputY + 28f) {
            focused = true;
            return true;
        }
        float sendX = x + w - 38f;
        if (mx >= sendX && mx <= sendX + 22f && my >= inputY + 3f && my <= inputY + 25f) {
            send();
            return true;
        }
        focused = false;
        return false;
    }

    public boolean keyPressed(int key, int scan, int mods) {
        if (!focused) return false;
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            send();
            return true;
        }
        if (key == GLFW.GLFW_KEY_BACKSPACE && input.length() > 0) {
            input.deleteCharAt(input.length() - 1);
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            focused = false;
            return true;
        }
        return true;
    }

    public boolean charTyped(char chr, int mods) {
        if (!focused || thinking) return false;
        if (chr >= 32) {
            input.append(chr);
            return true;
        }
        return false;
    }

    private void send() {
        String text = input.toString().trim();
        if (text.isEmpty() || thinking) return;
        input.setLength(0);
        messages.add(new Message(true, text));
        history.add(new ChatMessage("user", text));
        thinking = true;

        AiAgentService.chat(history).thenAccept(raw -> {
            String reply = AiAgentService.executeActions(raw);
            messages.add(new Message(false, reply));
            history.add(new ChatMessage("assistant", reply));
            thinking = false;
        });
    }

    private static int withAlpha(int color, float alpha) {
        int a = Math.round(((color >> 24) & 255) * alpha);
        return (a << 24) | (color & 0x00FFFFFF);
    }

    private static class Message {
        final boolean fromUser;
        final String text;
        Message(boolean fromUser, String text) {
            this.fromUser = fromUser;
            this.text = text;
        }
    }
}
