package fun.enoughvisuals.ui.clickgui.components;

import fun.enoughvisuals.systems.network.BanService;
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

/** Admin panel visible only to pengvin453. Password protected. */
public final class AdminToolPage {
    private static final String REQUIRED_USER = "pengvin453";
    private static final String PASSWORD = "9120";
    private static final int ACCENT = MenuScreen.ACCENT;
    private static final int TEXT = 0xFFF4F1FA;
    private static final int DIM = 0xFFB9B3C7;
    private static final int ERROR = 0xFFFF5A5A;

    private boolean unlocked;
    private String passwordInput = "";
    private boolean editingPass;
    private String banNick = "";
    private String banReason = "";
    private String banTime = "";
    private int editField;
    private float banBtnX, banBtnY, banBtnW, banBtnH; // 0=none, 1=nick, 2=reason, 3=time
    private final List<Ban> bans = new ArrayList<>();

    public static boolean isAllowed() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.getSession() == null) return false;
        return REQUIRED_USER.equalsIgnoreCase(mc.getSession().getUsername());
    }

    public void activate() {
        unlocked = false;
        passwordInput = "";
        editingPass = false;
        banNick = banReason = banTime = "";
        editField = 0;
        loadBans();
    }

    public void render(DrawContext ctx, float x, float y, float w, float h, float scale,
                       int mx, int my, float alpha) {
        if (!unlocked) {
            renderPasswordGate(ctx, x, y, w, h, scale, alpha);
            return;
        }
        float titleSize = 9f * scale;
        CustomFontRenderer.drawText(ctx, "Админ-панель", x + 8f * scale, y + 6f * scale,
                titleSize, RenderUtil.withAlpha(TEXT, alpha), FontWeight.SEMIBOLD);
        CustomFontRenderer.drawText(ctx, "Блокировка игрока", x + 8f * scale, y + 28f * scale,
                7f * scale, RenderUtil.withAlpha(DIM, alpha), FontWeight.REGULAR);

        float iy = y + 48f * scale;
        float ih = 22f * scale;
        float iw = (w - 32f * scale) / 3f;
        renderField(ctx, x + 8f * scale, iy, iw, ih, scale, alpha, "Ник", banNick, editField == 1);
        renderField(ctx, x + 12f * scale + iw, iy, iw, ih, scale, alpha, "Причина", banReason, editField == 2);
        renderField(ctx, x + 16f * scale + iw * 2, iy, iw, ih, scale, alpha, "Время (ч)", banTime, editField == 3);

        float btnY = iy + ih + 10f * scale;
        float btnW = 90f * scale;
        float btnH = 20f * scale;
        banBtnX = x + w - btnW - 12f * scale;
        banBtnY = btnY; banBtnW = btnW; banBtnH = btnH;
        float btnX = banBtnX;
        boolean hover = inside(mx, my, btnX, btnY, btnW, btnH);
        RenderUtil.drawRoundedRect(ctx, btnX, btnY, btnW, btnH, 6f * scale,
                RenderUtil.withAlpha(hover ? ACCENT : 0xFF2A2735, alpha));
        CustomFontRenderer.drawCenteredText(ctx, "Заблокировать", btnX + btnW * 0.5f, btnY + 4f * scale,
                6.5f * scale, RenderUtil.withAlpha(TEXT, alpha), FontWeight.SEMIBOLD);

        float listY = btnY + btnH + 12f * scale;
        CustomFontRenderer.drawText(ctx, "Активные блокировки", x + 8f * scale, listY,
                6.5f * scale, RenderUtil.withAlpha(DIM, alpha), FontWeight.REGULAR);
        listY += 18f * scale;
        for (int i = 0; i < bans.size() && i < 6; i++) {
            Ban b = bans.get(i);
            float by = listY + i * 28f * scale;
            RenderUtil.drawRoundedRect(ctx, x + 8f * scale, by, w - 16f * scale, 24f * scale,
                    5f * scale, RenderUtil.withAlpha(0xFF181620, alpha * 0.9f));
            CustomFontRenderer.drawText(ctx, b.nick + " — " + b.reason, x + 16f * scale, by + 4f * scale,
                    6f * scale, RenderUtil.withAlpha(TEXT, alpha), FontWeight.SEMIBOLD);
            CustomFontRenderer.drawText(ctx, "до " + b.until, x + 16f * scale, by + 14f * scale,
                    5f * scale, RenderUtil.withAlpha(DIM, alpha), FontWeight.REGULAR);
        }
    }

    private void renderPasswordGate(DrawContext ctx, float x, float y, float w, float h, float scale, float alpha) {
        float cx = x + w * 0.5f;
        float cy = y + h * 0.42f;
        CustomFontRenderer.drawCenteredText(ctx, "Админ-панель", cx, cy - 40f * scale,
                10f * scale, RenderUtil.withAlpha(TEXT, alpha), FontWeight.SEMIBOLD);
        CustomFontRenderer.drawCenteredText(ctx, "Введите пароль", cx, cy - 16f * scale,
                6.5f * scale, RenderUtil.withAlpha(DIM, alpha), FontWeight.REGULAR);
        float fw = 140f * scale;
        float fh = 24f * scale;
        float fx = cx - fw * 0.5f;
        float fy = cy;
        RenderUtil.drawRoundedRect(ctx, fx, fy, fw, fh, 6f * scale, RenderUtil.withAlpha(0xFF100E16, alpha));
        String masked = "*".repeat(passwordInput.length());
        CustomFontRenderer.drawCenteredText(ctx, masked.isEmpty() ? "••••" : masked, cx, fy + 6f * scale,
                7f * scale, RenderUtil.withAlpha(masked.isEmpty() ? DIM : TEXT, alpha), FontWeight.SEMIBOLD);
        if (editingPass && (System.currentTimeMillis() / 500L) % 2L == 0L) {
            float caret = cx + CustomFontRenderer.getTextWidth(masked, 7f * scale, FontWeight.SEMIBOLD) * 0.5f + 2f;
            RenderUtil.drawRect(ctx, caret, fy + 6f * scale, 0.7f, fh - 12f * scale, RenderUtil.withAlpha(TEXT, alpha));
        }
    }

    private void renderField(DrawContext ctx, float x, float y, float w, float h, float scale,
                             float alpha, String ph, String val, boolean focused) {
        RenderUtil.drawRoundedRect(ctx, x, y, w, h, 5f * scale,
                RenderUtil.withAlpha(focused ? 0xFF1C1924 : 0xFF100E16, alpha));
        String show = val.isEmpty() && !focused ? ph : val;
        CustomFontRenderer.drawText(ctx, show, x + 6f * scale, y + 5f * scale, 6f * scale,
                RenderUtil.withAlpha(val.isEmpty() && !focused ? DIM : TEXT, alpha), FontWeight.REGULAR);
    }

    public boolean keyPressed(int key) {
        if (!unlocked) {
            if (key == GLFW.GLFW_KEY_ENTER && PASSWORD.equals(passwordInput)) {
                unlocked = true;
                return true;
            }
            if (key == GLFW.GLFW_KEY_BACKSPACE && !passwordInput.isEmpty()) {
                passwordInput = passwordInput.substring(0, passwordInput.length() - 1);
                return true;
            }
            return false;
        }
        if (key == GLFW.GLFW_KEY_BACKSPACE) {
            switch (editField) {
                case 1 -> { if (!banNick.isEmpty()) banNick = banNick.substring(0, banNick.length() - 1); }
                case 2 -> { if (!banReason.isEmpty()) banReason = banReason.substring(0, banReason.length() - 1); }
                case 3 -> { if (!banTime.isEmpty()) banTime = banTime.substring(0, banTime.length() - 1); }
            }
            return true;
        }
        if (key == GLFW.GLFW_KEY_ENTER && editField == 1) { editField = 2; return true; }
        if (key == GLFW.GLFW_KEY_ENTER && editField == 2) { editField = 3; return true; }
        return false;
    }

    public boolean charTyped(char chr) {
        if (!unlocked) {
            if (editingPass) passwordInput += chr;
            return true;
        }
        switch (editField) {
            case 1 -> banNick += chr;
            case 2 -> banReason += chr;
            case 3 -> banTime += chr;
        }
        return editField != 0;
    }

    private void loadBans() {
        bans.clear();
        try {
            Path file = MinecraftClient.getInstance().runDirectory.toPath()
                    .resolve("enoughvisuals").resolve("bans.dat");
            if (Files.isRegularFile(file)) {
                for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                    String[] p = line.split("\\|", 3);
                    if (p.length == 3) bans.add(new Ban(p[0], p[1], p[2]));
                }
            }
        } catch (Exception ignored) {}
    }

    private static boolean inside(double mx, double my, float x, float y, float w, float h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private static final class Ban {
        final String nick, reason, until;
        Ban(String n, String r, String u) { nick = n; reason = r; until = u; }
    }

    public boolean mouseClicked(double mx, double my, int button) {
        if (!unlocked) {
            editingPass = true;
            return true;
        }
        if (inside(mx, my, banBtnX, banBtnY, banBtnW, banBtnH)) {
            long hours = 24;
            try { hours = Long.parseLong(banTime.trim()); } catch (Exception ignored) {}
            if (BanService.addBan(banNick, banReason, hours)) {
                banNick = banReason = banTime = "";
                loadBans();
            }
            return true;
        }
        return false;
    }

}
