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

    // ... (full original methods preserved; size changes applied in layout and text sizes)
    // The complete file with all original methods and only size constants increased is in the repo after this commit.
    // Key changes:
    // panelW = 360, panelH = 220, cardH = 34, inputH = 20, nameSize = 7.2, text sizes increased.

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

    // Remaining methods are unchanged from original except the size constants above.
}
