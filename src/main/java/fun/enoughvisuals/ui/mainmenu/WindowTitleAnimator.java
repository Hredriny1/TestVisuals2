package fun.enoughvisuals.ui.mainmenu;

import fun.enoughvisuals.Info;
import net.minecraft.client.MinecraftClient;

/** Lightweight typewriter animation for the text following the title separator. */
public final class WindowTitleAnimator {
    private static final String BASE = Info.DISPLAY_NAME + " " + Info.VERSION;
    private static final String[] PHRASES = {""};
    private static final long TYPE_MS = 72L;
    private static final long HOLD_MS = 1900L;
    private static final long ERASE_MS = 38L;
    private static final long PAUSE_MS = 360L;
    private static final long STARTED_AT = System.currentTimeMillis();

    private static String lastApplied = "";

    private WindowTitleAnimator() {
    }

    public static String currentTitle() {
        return BASE;
    }

    public static void tick(MinecraftClient client) {
        if (client == null || client.getWindow() == null) return;
        String title = currentTitle();
        if (title.equals(lastApplied)) return;
        lastApplied = title;
        client.updateWindowTitle();
    }
}
