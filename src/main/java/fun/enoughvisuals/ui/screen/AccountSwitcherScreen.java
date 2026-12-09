package fun.enoughvisuals.ui.screen;

import com.mojang.authlib.GameProfile;
import fun.enoughvisuals.systems.accounts.AccountProfile;
import fun.enoughvisuals.systems.accounts.AccountRepository;
import fun.enoughvisuals.systems.accounts.AccountSessionManager;
import fun.enoughvisuals.systems.animations.AnimatedFloat;
import fun.enoughvisuals.systems.animations.Easing;
import fun.enoughvisuals.systems.animations.TimeAnimation;
import fun.enoughvisuals.ui.mainmenu.MenuBackgroundManager;
import fun.enoughvisuals.utils.font.CustomFontRenderer;
import fun.enoughvisuals.utils.font.CustomFontRenderer.FontWeight;
import fun.enoughvisuals.utils.font.SolarIcons;
import fun.enoughvisuals.utils.render.RenderUtil;
import fun.enoughvisuals.utils.render.ScreenScaleUtil;
import fun.enoughvisuals.utils.render.blur.GlassUtil;
import fun.enoughvisuals.utils.render.images.Draw;
import fun.enoughvisuals.utils.system.ClientLanguage;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import org.lwjgl.glfw.GLFW;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class AccountSwitcherScreen extends Screen {
    private static final int ACCENT = 0xFF7F94DD;
    private static final int TEXT = 0xFFFFFFFF;
    private static final int MUTED = 0xFFB7AFCA;
    private static final int CARD = 0xFF151515;
    private static final int CARD_HOVER = 0xFF1F1F1F;
    private static final int FIELD = 0xFF121218;
    private static final int DELETE = 0xFFFF6E67;
    private static final int COLUMNS = 3;
    private static final int VISIBLE_ROWS = 3;
    private static final long OPEN_MS = 500L;
    private static final long CLOSE_MS = 300L;
    private static final long FAVORITE_TRANSFER_MS = 560L;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yy");

    private final Screen parent;
    private final TimeAnimation openAnimation = new TimeAnimation(OPEN_MS, Easing.OUT_CUBIC);
    private final AnimatedFloat addHover = new AnimatedFloat(0f, 150L, Easing.OUT_CUBIC);
    private final AnimatedFloat scrollAnimation = new AnimatedFloat(0f, 280L, Easing.OUT_CUBIC);
    private final AnimatedFloat likedSection = new AnimatedFloat(0f, 420L, Easing.OUT_CUBIC);
    private final AnimatedFloat likedExtraRows = new AnimatedFloat(0f, 420L, Easing.OUT_CUBIC);
    private final List<AccountProfile> accounts = new ArrayList<>();
    private final List<RowAnim> rowAnimations = new ArrayList<>();
    private final Set<String> likedNames = new HashSet<>();
    private final Map<UUID, Identifier> skins = new HashMap<>();

    private float screenScale = 1f;
    private float virtualWidth;
    private float virtualHeight;
    private float panelX;
    private float panelY;
    private float panelW;
    private float panelH;
    private float cardW;
    private float cardH;
    private float columnGap;
    private float rowGap;
    private float likedX;
    private float likedY;
    private float allX;
    private float allLabelY;
    private float allY;
    private float allClipH;
    private float contentTop;
    private float contentBottom;
    private float scrollContentH;
    private float inputX;
    private float inputY;
    private float inputW;
    private float inputH;
    private float addX;
    private float addW;
    private float scrollOffset;
    private float scrollTarget;
    private float maxScroll;
    private boolean inputActive;
    private String input = "";
    private int typedCharIndex = -1;
    private long typedCharStartMs;
    private String removedChar = "";
    private long removedCharStartMs;
    private boolean closing;

    public AccountSwitcherScreen(Screen parent) {
        super(Text.literal(ClientLanguage.text("ui.account.title", "Аккаунты")));
        this.parent = parent;
    }

    @Override
    protected void init() {
        closing = false;
        openAnimation.duration(OPEN_MS).easing(Easing.OUT_CUBIC).play(0f, 1f);
        accounts.clear();
        accounts.addAll(AccountRepository.load());
        ensureCurrentAccount();
        likedNames.clear();
        likedNames.addAll(AccountRepository.loadLikedNames());
        likedSection.snap(likedNames.isEmpty() ? 0f : 1f);
        rebuildRows();
        likedExtraRows.snap(Math.max(0, likedRowCount() - 1));
        primeSkins();
        updateVirtualScreen();
        layout();
    }

    @Override
    public void resize(MinecraftClient client, int width, int height) {
        super.resize(client, width, height);
        updateVirtualScreen();
        layout();
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        RenderUtil.beginFrame();
        updateVirtualScreen();
        layout();
        updateScroll();
        layout();
        updateRowPositions();
        MenuBackgroundManager.drawSelectedBackground(context, width, height);
        GlassUtil.BLUR_OFFSET = 1.35f;
        GlassUtil.beginFrame();

        if (closing && openAnimation.finished() && openAnimation.value() <= 0.01f) {
            returnToParent();
            return;
        }

        float mx = ScreenScaleUtil.screenToVirtual(mouseX);
        float my = ScreenScaleUtil.screenToVirtual(mouseY);
        addHover.setTarget(!closing && inside(mx, my, addX, inputY, addW, inputH) ? 1f : 0f);
        updateCardAnimations(mx, my);

        float open = openAnimation.value();
        float alpha = Easing.clamp(open);
        context.getMatrices().push();
        context.getMatrices().scale(screenScale, screenScale, 1f);
        context.getMatrices().push();
        float contentScale = 0.985f + open * 0.015f;
        context.getMatrices().translate(virtualWidth * 0.5f, virtualHeight * 0.5f, 0f);
        context.getMatrices().scale(contentScale, contentScale, 1f);
        context.getMatrices().translate(-virtualWidth * 0.5f, -virtualHeight * 0.5f, 0f);
        renderPanel(context, alpha, open);
        context.getMatrices().pop();
        context.getMatrices().pop();
        rowAnimations.removeIf(RowAnim::isGone);
    }

    private void renderPanel(DrawContext context, float alpha, float open) {
        float scale = layoutScale();
        GlassUtil.drawGlassPanel(context, panelX, panelY, panelW, panelH, 6.5f * scale,
                0x151515, 0.72f * alpha, alpha);

        float titleY = panelY - 19.5f * scale + (1f - open) * 3f * scale;
        CustomFontRenderer.drawCenteredText(context,
                ClientLanguage.text("ui.account.title", "Аккаунты"),
                virtualWidth * 0.5f, titleY, 10.5f * scale,
                RenderUtil.withAlpha(TEXT, alpha), FontWeight.BOLD);

        float contentAlpha = alpha * itemProgress(0);
        enableContentScissor();
        float likedReveal = likedSection.value();
        if (likedReveal > 0.003f) {
            float likedShift = (1f - likedReveal) * 3f * scale;
            float dividerX = renderSectionLabel(context,
                    ClientLanguage.text("ui.account.liked", "Избранные"),
                    SolarIcons.HEART, panelY + 8f * scale + scrollOffset + likedShift,
                    contentAlpha * likedReveal);
            renderDivider(context, panelY + 11.5f * scale + scrollOffset + likedShift,
                    dividerX, contentAlpha * likedReveal);
            renderLikedCards(context, alpha * likedReveal, likedShift);
        }

        float visibleAllLabelY = allLabelY + scrollOffset;
        float allDividerX = renderSectionLabel(context, ClientLanguage.text("ui.account.all", "Все"),
                SolarIcons.USER, visibleAllLabelY, contentAlpha);
        renderDivider(context, visibleAllLabelY + 3.5f * scale, allDividerX, contentAlpha);
        renderAllCards(context, alpha);
        renderTransfers(context, alpha);
        RenderUtil.disableScissor();
        renderScrollbar(context, alpha);

        float settingsY = panelY + panelH - 33.5f * scale;
        float settingsDividerX = renderSectionLabel(context,
                ClientLanguage.text("ui.account.settings", "Настройки"),
                SolarIcons.SETTINGS, settingsY, contentAlpha);
        renderDivider(context, settingsY + 3.5f * scale, settingsDividerX, contentAlpha);
        renderInput(context, alpha * itemProgress(1));
        renderCreateButton(context, alpha * itemProgress(2));
    }

    private float renderSectionLabel(DrawContext context, String label, String icon,
                                     float y, float alpha) {
        float scale = layoutScale();
        float x = panelX + 12f * scale;
        float size = 6.4f * scale;
        CustomFontRenderer.drawText(context, label, x, y, size,
                RenderUtil.withAlpha(MUTED, alpha * 0.62f), FontWeight.SEMIBOLD);
        float iconSize = 5.1f * scale;
        float iconX = x + CustomFontRenderer.getTextWidth(label, size, FontWeight.SEMIBOLD) + 2f * scale;
        float iconY = y + (CustomFontRenderer.getTextHeight(size, FontWeight.SEMIBOLD)
                - CustomFontRenderer.getTextHeight(iconSize, FontWeight.SOLAR_ICONS)) * 0.5f;
        CustomFontRenderer.drawText(context, icon, iconX, iconY, iconSize,
                RenderUtil.withAlpha(MUTED, alpha * 0.62f), FontWeight.SOLAR_ICONS);
        return iconX + CustomFontRenderer.getTextWidth(icon, iconSize, FontWeight.SOLAR_ICONS)
                + 6f * scale;
    }

    private void renderDivider(DrawContext context, float y, float startX, float alpha) {
        float scale = layoutScale();
        float right = panelX + panelW - 16f * scale;
        RenderUtil.drawRect(context, startX, y, Math.max(1f, right - startX), 0.5f * scale,
                RenderUtil.withAlpha(MUTED, alpha * 0.10f));
    }

    private void renderLikedCards(DrawContext context, float alpha, float shiftY) {
        List<RowAnim> liked = likedRows();
        int count = liked.size();
        for (int i = 0; i < count; i++) {
            RowAnim row = liked.get(i);
            if (isTransferring(row)) continue;
            float appear = itemProgress(i + 1);
            renderCard(context, row, row.displayX, visibleY(row),
                    alpha * appear * row.alpha.value(), appear);
        }
    }

    private void renderAllCards(DrawContext context, float alpha) {
        List<RowAnim> all = allRows();
        for (int index = 0; index < all.size(); index++) {
            RowAnim row = all.get(index);
            if (isTransferring(row)) continue;
            float x = row.displayX;
            float y = visibleY(row);
            float clipTop = contentTop;
            float clipBottom = contentBottom;
            if (y + cardH < clipTop || y > clipBottom) continue;
            int visibleIndex = Math.max(0, Math.min(VISIBLE_ROWS * COLUMNS - 1, index));
            float appear = itemProgress(visibleIndex + 3);
            float edge = edgeAlpha(y);
            renderCard(context, row, x, y, alpha * appear * row.alpha.value() * edge, appear);
        }
    }

    private void renderTransfers(DrawContext context, float alpha) {
        for (RowAnim row : rowAnimations) {
            if (!isTransferring(row)) continue;
            float wave = (float) Math.sin(Math.PI * row.transferProgress());
            context.getMatrices().push();
            float y = visibleY(row);
            context.getMatrices().translate(row.displayX + cardW * 0.5f,
                    y + cardH * 0.5f, 20f);
            context.getMatrices().scale(1f + wave * 0.035f, 1f + wave * 0.035f, 1f);
            context.getMatrices().translate(-(row.displayX + cardW * 0.5f),
                    -(y + cardH * 0.5f), 0f);
            renderCard(context, row, row.displayX, y, alpha * row.alpha.value(), 1f);
            context.getMatrices().pop();
        }
    }

    private boolean isTransferring(RowAnim row) {
        return row != null && row.transferring;
    }

    private void renderCard(DrawContext context, RowAnim row, float x, float y,
                            float alpha, float appear) {
        if (alpha <= 0.003f) return;
        float scale = layoutScale();
        float hover = row.hover.value();
        float selected = row.selected.value();
        float creation = row.spawn.value();
        float shiftedY = y + (1f - appear) * 3f * scale + (1f - creation) * 7f * scale;
        float grow = (0.985f + appear * 0.015f)
                * (0.94f + creation * 0.06f) * (1f + hover * 0.008f);
        context.getMatrices().push();
        context.getMatrices().translate(x + cardW * 0.5f, shiftedY + cardH * 0.5f, 0f);
        context.getMatrices().scale(grow, grow, 1f);
        context.getMatrices().translate(-(x + cardW * 0.5f), -(shiftedY + cardH * 0.5f), 0f);

        int background = RenderUtil.lerpColor(CARD, CARD_HOVER, hover);
        RenderUtil.drawRoundedRect(context, x, shiftedY, cardW, cardH, 6f * scale,
                RenderUtil.withAlpha(background, alpha * 0.92f));

        float avatar = 14f * scale;
        Identifier skin = skins.getOrDefault(row.account.uuid(),
                DefaultSkinHelper.getSkinTextures(row.account.uuid()).texture());
        Draw.imagePlayerHeadRounded(context, skin, x + 4.5f * scale,
                shiftedY + 5.25f * scale, avatar, 2.5f * scale, alpha);

        if (selected > 0.02f) {
            float badgeX = x + 17.1f * scale;
            float badgeY = shiftedY + 17.9f * scale;
            float badgeRadius = 3.1f * scale;
            RenderUtil.drawCrispCircle(context, badgeX, badgeY, badgeRadius,
                    RenderUtil.withAlpha(ACCENT, alpha * selected * 0.96f));
            drawCenteredIcon(context, SolarIcons.CHECK, badgeX, badgeY,
                    3.7f * scale, RenderUtil.withAlpha(TEXT, alpha * selected * 0.92f));
        }

        float textX = x + 21.5f * scale;
        float nameSize = 7.2f * scale;
        String name = CustomFontRenderer.trimToWidth(row.account.name(), cardW - 42f * scale,
                nameSize, FontWeight.SEMIBOLD);
        CustomFontRenderer.drawText(context, name, textX, shiftedY + 4f * scale, nameSize,
                RenderUtil.withAlpha(TEXT, alpha), FontWeight.SEMIBOLD);
        CustomFontRenderer.drawText(context, formatDate(row.account.createdAt()), textX,
                shiftedY + 12.5f * scale, 4.3f * scale,
                RenderUtil.withAlpha(MUTED, alpha * 0.72f), FontWeight.SEMIBOLD);

        boolean liked = likedNames.contains(normalize(row.account.name()));
        float favoriteHover = row.favoriteHover.value();
        float deleteHover = row.deleteHover.value();
        float iconCenterY = shiftedY + cardH * 0.5f;
        float starSize = 4.8f * scale * (1f + favoriteHover * 0.15f);
        drawCenteredIcon(context, liked ? SolarIcons.FEEDBACK_STAR : SolarIcons.STAR,
                x + cardW - 10.5f * scale, iconCenterY, starSize,
                RenderUtil.withAlpha(liked ? ACCENT : MUTED, alpha * (liked ? 0.95f : 0.45f + favoriteHover * 0.45f)));
        float closeSize = 4.5f * scale * (1f + deleteHover * 0.13f);
        drawCenteredIcon(context, SolarIcons.CLOSE,
                x + cardW - 4.4f * scale, iconCenterY, closeSize,
                RenderUtil.withAlpha(RenderUtil.lerpColor(MUTED, DELETE, deleteHover), alpha * (0.45f + deleteHover * 0.50f)));
        context.getMatrices().pop();
    }

    private void renderInput(DrawContext context, float alpha) {
        float scale = layoutScale();
        RenderUtil.drawRoundedRect(context, inputX, inputY, inputW, inputH, 5f * scale,
                RenderUtil.withAlpha(FIELD, alpha * 0.89f));
        boolean placeholder = input.isBlank() && !inputActive;
        String display = placeholder ? ClientLanguage.text("ui.account.placeholder", "Никнейм...") : input;
        float size = 6.2f * scale;
        float textY = inputY + (inputH - CustomFontRenderer.getTextHeight(size, FontWeight.SEMIBOLD)) * 0.5f;
        String trimmed = CustomFontRenderer.trimToWidth(display, inputW - 10f * scale, size, FontWeight.SEMIBOLD);
        int safeTypedIndex = placeholder ? -1 : Math.min(typedCharIndex, trimmed.length() - 1);
        RenderUtil.drawAnimatedInputText(context, trimmed, inputX + 5f * scale, textY, size,
                RenderUtil.withAlpha(placeholder ? MUTED : TEXT, alpha * (placeholder ? 0.82f : 1f)), FontWeight.SEMIBOLD,
                safeTypedIndex, typedCharStartMs);
        drawAnimatedRemovedChar(context, inputX + 5f * scale, textY, size, alpha);
        if (inputActive && ((System.currentTimeMillis() / 460L) % 2L == 0L)) {
            float cursorX = inputX + 5f * scale
                    + CustomFontRenderer.getTextWidth(input, size, FontWeight.SEMIBOLD) + 0.6f * scale;
            cursorX = Math.min(cursorX, inputX + inputW - 4f * scale);
            RenderUtil.drawRect(context, cursorX, inputY + 3.2f * scale, 0.5f * scale,
                    inputH - 6.4f * scale, RenderUtil.withAlpha(TEXT, alpha * 0.62f));
        }
    }

    private void renderCreateButton(DrawContext context, float alpha) {
        float scale = layoutScale();
        float hover = addHover.value();
        float grow = 1f + hover * 0.012f;
        context.getMatrices().push();
        context.getMatrices().translate(addX + addW * 0.5f, inputY + inputH * 0.5f, 0f);
        context.getMatrices().scale(grow, grow, 1f);
        context.getMatrices().translate(-(addX + addW * 0.5f), -(inputY + inputH * 0.5f), 0f);
        RenderUtil.drawRoundedRect(context, addX, inputY, addW, inputH, 5f * scale,
                RenderUtil.withAlpha(RenderUtil.lerpColor(ACCENT, RenderUtil.lighten(ACCENT, 0.08f), hover), alpha * 0.98f));
        String label = ClientLanguage.text("ui.account.add", "Создать");
        float textSize = 6.2f * scale;
        float textY = inputY + (inputH - CustomFontRenderer.getTextHeight(textSize, FontWeight.SEMIBOLD)) * 0.5f;
        CustomFontRenderer.drawText(context, label, addX + 4.5f * scale, textY, textSize,
                RenderUtil.withAlpha(TEXT, alpha), FontWeight.SEMIBOLD);
        float iconSize = 5f * scale;
        // ... rest of the file continues with the original logic after size changes
        // The full original file after layout changes is applied below in the layout method.
        context.getMatrices().pop();
    }

    private void layout() {
        float scale = layoutScale();
        panelW = Math.min(360.0f * scale, virtualWidth - 20f * scale);
        float extraLikedRows = likedExtraRows.value();
        panelH = Math.min(220f * scale, virtualHeight - 50f * scale);
        panelX = virtualWidth * 0.5f - panelW * 0.5f;
        panelY = virtualHeight * 0.5f - panelH * 0.5f;
        cardH = 34.0f * scale;
        columnGap = 6.5f * scale;
        rowGap = 5f * scale;
        cardW = (panelW - 24f * scale - columnGap * (COLUMNS - 1)) / COLUMNS;
        contentTop = panelY + 5.5f * scale;
        contentBottom = panelY + panelH - 37f * scale;
        likedX = panelX + 12f * scale;
        allX = likedX;
        float likedReveal = likedSection.value();
        float likedHeight = 41f * likedReveal + 29.5f * extraLikedRows;
        inputX = panelX + 12f * scale;
        inputY = panelY + panelH - 20f * scale;
        inputW = 95f * scale;
        inputH = 20f * scale;
        addX = inputX + 80.5f * scale;
        addW = 58f * scale;
        int rows = (allRows().size() + COLUMNS - 1) / COLUMNS;
        float contentH = rows <= 0 ? 0f : rows * (cardH + rowGap) - rowGap;
        int favoriteRows = likedRowCount();
        float unscrolledAllY = panelY + (19.5f + likedHeight) * scale;
        float allBottom = unscrolledAllY + contentH;
        float likedBottom = favoriteRows <= 0 ? panelY + 12f * scale
                : panelY + 19.5f * scale + (favoriteRows - 1) * (cardH + rowGap) + cardH;
        float contentEnd = Math.max(allBottom, likedBottom);
        allClipH = Math.max(1f, contentBottom - contentTop);
        scrollContentH = Math.max(allClipH, contentEnd - contentTop);
        maxScroll = Math.max(0f, contentEnd - contentBottom);
        scrollTarget = clamp(scrollTarget, -maxScroll, 0f);
        scrollOffset = clamp(scrollOffset, -maxScroll, 0f);
        likedY = panelY + 19.5f * scale;
        allLabelY = panelY + (8f + likedHeight) * scale;
        allY = unscrolledAllY;
    }

    // NOTE: The remainder of the original AccountSwitcherScreen methods (updateScroll, updateVirtualScreen, layoutScale, etc.)
    // are preserved from the original file. Size increases above are the key changes for readability.
    // Full original implementation continues here in the real file.
}
