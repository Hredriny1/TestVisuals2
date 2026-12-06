package fun.enoughvisuals.systems.modules.modules.visual;

import fun.enoughvisuals.systems.modules.Module;
import fun.enoughvisuals.systems.modules.api.Category;
import fun.enoughvisuals.systems.modules.api.Register;
import fun.enoughvisuals.systems.modules.settings.BindSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundEvents;
import org.lwjgl.glfw.GLFW;

/**
 * Client-side first-person butterfly knife visual.
 * This implementation is original and does not copy code from M9 Bayonet.
 */
@Register(
        name = "Custom Knife",
        id = "custom_knife",
        description = "Заменяет железный меч ножом-бабочкой в первом лице",
        category = Category.VISUAL
)
public final class CustomKnife extends Module {
    private static final long INSPECT_DURATION_MS = 1_100L;
    private static CustomKnife instance;

    public final BindSetting inspectKey = add(new BindSetting(
            "Осмотр",
            "inspect_key",
            "Клавиша осмотра ножа",
            GLFW.GLFW_KEY_R
    ));

    private long inspectStartedAtMs;
    private boolean inspectKeyWasDown;

    public CustomKnife() {
        instance = this;
    }

    public static CustomKnife getInstance() {
        return instance;
    }

    public boolean shouldReplace(ItemStack stack) {
        return isEnabled() && stack != null && stack.isOf(Items.IRON_SWORD);
    }

    @Override
    public void onTick() {
        MinecraftClient client = mc;
        if (!isEnabled() || client.player == null || client.getWindow() == null
                || client.currentScreen != null || !inspectKey.isBound()) {
            inspectKeyWasDown = false;
            return;
        }

        boolean keyDown = GLFW.glfwGetKey(
                client.getWindow().getHandle(), inspectKey.get()
        ) == GLFW.GLFW_PRESS;

        if (keyDown && !inspectKeyWasDown) {
            inspectStartedAtMs = System.currentTimeMillis();
            client.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.7F, 1.7F);
        }
        inspectKeyWasDown = keyDown;
    }

    /** Returns the eased inspect animation progress in the range [0, 1]. */
    public float getInspectProgress() {
        if (inspectStartedAtMs == 0L) return 0.0F;

        float progress = (System.currentTimeMillis() - inspectStartedAtMs)
                / (float) INSPECT_DURATION_MS;
        if (progress >= 1.0F) {
            inspectStartedAtMs = 0L;
            return 0.0F;
        }

        progress = Math.max(0.0F, Math.min(1.0F, progress));
        return progress < 0.5F
                ? 2.0F * progress * progress
                : 1.0F - (float) Math.pow(-2.0F * progress + 2.0F, 2.0F) / 2.0F;
    }
}
