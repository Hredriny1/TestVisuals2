package fun.enoughvisuals.ui.clickgui.components;

import fun.enoughvisuals.ui.clickgui.MenuScreen;
import fun.enoughvisuals.utils.font.CustomFontRenderer;
import fun.enoughvisuals.utils.font.CustomFontRenderer.FontWeight;
import fun.enoughvisuals.utils.render.RenderUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import org.lwjgl.glfw.GLFW;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Simple notes page rendered inside the main menu content area. */
public final class NotesToolPage {
    private static final int ACCENT = MenuScreen.ACCENT;
    private static final int TEXT = 0xFFF4F1FA;
    private static final int DIM = 0xFFB9B3C7;
    private static final int CARD = 0xFF181620;

    private final List<Note> notes = new ArrayList<>();
    private String titleInput = "";
    private String bodyInput = "";
    private boolean editingTitle;
    private boolean editingBody;
    private int editingIndex = -1;
    private float scroll;
    private long typedAt;

    public NotesToolPage() {
        load();
    }

    public void activate() {
        load();
        editingTitle = editingBody = false;
        editingIndex = -1;
        titleInput = "";
        bodyInput = "";
    }

    public void render(DrawContext ctx, float x, float y, float w, float h, float scale,
                       int mx, int my, float alpha) {
        float titleSize = 9f * scale;
        CustomFontRenderer.drawText(ctx, "Заметки", x + 8f * scale, y + 6f * scale,
                titleSize, RenderUtil.withAlpha(TEXT, alpha), FontWeight.SEMIBOLD);

        float inputY = y + 28f * scale;
        float inputH = 22f * scale;
        float inputW = (w - 24f * scale) * 0.42f;
        renderInput(ctx, x + 8f * scale, inputY, inputW, inputH, scale, alpha,
                "Название", titleInput, editingTitle);
        renderInput(ctx, x + 16f * scale + inputW, inputY, w - inputW - 32f * scale, inputH, scale, alpha,
                "Содержимое", bodyInput, editingBody);

        float btnX = x + w - 78f * scale;
        float btnY = inputY + inputH + 8f * scale;
        float btnW = 70f * scale;
        float btnH = 20f * scale;
        boolean addHover = inside(mx, my, btnX, btnY, btnW, btnH);
        RenderUtil.drawRoundedRect(ctx, btnX, btnY, btnW, btnH, 6f * scale,
                RenderUtil.withAlpha(addHover ? ACCENT : 0xFF2A2735, alpha));
        CustomFontRenderer.drawCenteredText(ctx, editingIndex >= 0 ? "Сохранить" : "Добавить",
                btnX + btnW * 0.5f, btnY + 4f * scale, 6.5f * scale,
                RenderUtil.withAlpha(TEXT, alpha), FontWeight.SEMIBOLD);

        float listY = btnY + btnH + 10f * scale;
        float listH = h - (listY - y) - 8f * scale;
        float itemH = 36f * scale;
        int maxVisible = Math.max(1, (int) (listH / itemH));
        int start = Math.max(0, (int) (scroll / itemH));
        for (int i = start; i < notes.size() && i < start + maxVisible + 1; i++) {
            Note n = notes.get(i);
            float iy = listY + (i - start) * itemH - (scroll % itemH);
            if (iy + itemH < listY || iy > listY + listH) continue;
            RenderUtil.drawRoundedRect(ctx, x + 8f * scale, iy, w - 16f * scale, itemH - 4f * scale,
                    6f * scale, RenderUtil.withAlpha(CARD, alpha * 0.9f));
            CustomFontRenderer.drawText(ctx, n.title, x + 16f * scale, iy + 4f * scale,
                    7f * scale, RenderUtil.withAlpha(TEXT, alpha), FontWeight.SEMIBOLD);
            String preview = n.body.length() > 40 ? n.body.substring(0, 37) + "..." : n.body;
            CustomFontRenderer.drawText(ctx, preview, x + 16f * scale, iy + 18f * scale,
                    5.5f * scale, RenderUtil.withAlpha(DIM, alpha), FontWeight.REGULAR);
            float delX = x + w - 28f * scale;
            CustomFontRenderer.drawText(ctx, "×", delX, iy + 10f * scale, 9f * scale,
                    RenderUtil.withAlpha(0xFFFF5A5A, alpha), FontWeight.SEMIBOLD);
        }
    }

    private void renderInput(DrawContext ctx, float x, float y, float w, float h, float scale,
                             float alpha, String placeholder, String value, boolean focused) {
        RenderUtil.drawRoundedRect(ctx, x, y, w, h, 6f * scale,
                RenderUtil.withAlpha(focused ? 0xFF1C1924 : 0xFF100E16, alpha));
        String show = value.isEmpty() && !focused ? placeholder : value;
        int color = value.isEmpty() && !focused ? DIM : TEXT;
        CustomFontRenderer.drawText(ctx, show, x + 8f * scale, y + 5f * scale,
                6.5f * scale, RenderUtil.withAlpha(color, alpha), FontWeight.REGULAR);
        if (focused && (System.currentTimeMillis() / 500L) % 2L == 0L) {
            float caret = x + 8f * scale + CustomFontRenderer.getTextWidth(value, 6.5f * scale, FontWeight.REGULAR);
            RenderUtil.drawRect(ctx, caret, y + 5f * scale, 0.7f, h - 10f * scale,
                    RenderUtil.withAlpha(TEXT, alpha));
        }
    }

    public boolean mouseClicked(double mx, double my, int button) {
        return false;
    }

    public boolean keyPressed(int key) {
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            editingTitle = editingBody = false;
            return true;
        }
        if (key == GLFW.GLFW_KEY_BACKSPACE) {
            if (editingTitle && !titleInput.isEmpty()) titleInput = titleInput.substring(0, titleInput.length() - 1);
            if (editingBody && !bodyInput.isEmpty()) bodyInput = bodyInput.substring(0, bodyInput.length() - 1);
            return true;
        }
        if (key == GLFW.GLFW_KEY_ENTER && editingTitle) {
            editingTitle = false;
            editingBody = true;
            return true;
        }
        return false;
    }

    public boolean charTyped(char chr) {
        if (editingTitle) {
            titleInput += chr;
            typedAt = System.currentTimeMillis();
            return true;
        }
        if (editingBody) {
            bodyInput += chr;
            typedAt = System.currentTimeMillis();
            return true;
        }
        return false;
    }

    private void load() {
        notes.clear();
        try {
            Path file = MinecraftClient.getInstance().runDirectory.toPath()
                    .resolve("enoughvisuals").resolve("notes.txt");
            if (Files.isRegularFile(file)) {
                for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                    int sep = line.indexOf('|');
                    if (sep > 0) notes.add(new Note(line.substring(0, sep), line.substring(sep + 1)));
                }
            }
        } catch (Exception ignored) {}
    }

    private void save() {
        try {
            Path dir = MinecraftClient.getInstance().runDirectory.toPath().resolve("enoughvisuals");
            Files.createDirectories(dir);
            List<String> lines = new ArrayList<>();
            for (Note n : notes) lines.add(n.title + "|" + n.body.replace("|", "/"));
            Files.write(dir.resolve("notes.txt"), lines, StandardCharsets.UTF_8);
        } catch (Exception ignored) {}
    }

    private static boolean inside(double mx, double my, float x, float y, float w, float h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private static final class Note {
        final String title;
        final String body;
        Note(String t, String b) { title = t; body = b; }
    }
}
