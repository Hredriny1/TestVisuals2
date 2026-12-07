package fun.enoughvisuals.systems.modules.modules.visual;

import fun.enoughvisuals.systems.modules.Module;
import fun.enoughvisuals.systems.modules.api.Category;
import fun.enoughvisuals.systems.modules.api.Register;
import fun.enoughvisuals.systems.modules.settings.BindSetting;
import fun.enoughvisuals.systems.modules.settings.ModeSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundEvents;
import org.lwjgl.glfw.GLFW;

/**
 * Client-side first-person custom knife visual.
 * Replaces any sword with a selected knife model (butterfly, karambit, M9 etc.).
 * Original implementation, not copied from external mods.
 */
@Register(
        name = "Custom Knife",
        id = "custom_knife",
        description = "Заменяет любой меч на выбранный нож в первом лице с анимациями",
        category = Category.VISUAL
)
public final class CustomKnife extends Module {
    private static final long INSPECT_DURATION_MS = 1_400L;
    private static CustomKnife instance;

    public final ModeSetting knifeType = add(new ModeSetting(
            "Нож",
            "knife_type",
            "Выбор модели ножа",
            "Butterfly",
            "Butterfly",
            "Karambit",
            "M9 Bayonet",
            "Flip Knife",
            "Skeleton",
            "Classic"
    ));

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
        if (!isEnabled() || stack == null || stack.isEmpty()) return false;
        return stack.isOf(Items.WOODEN_SWORD)
                || stack.isOf(Items.STONE_SWORD)
                || stack.isOf(Items.IRON_SWORD)
                || stack.isOf(Items.GOLDEN_SWORD)
                || stack.isOf(Items.DIAMOND_SWORD)
                || stack.isOf(Items.NETHERITE_SWORD);
    }

    public String getSelectedKnife() {
        return knifeType.get();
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
            client.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.55F, 1.85F);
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
        // Smooth ease in-out
        return progress < 0.5F
                ? 2.0F * progress * progress
                : 1.0F - (float) Math.pow(-2.0F * progress + 2.0F, 2.0F) / 2.0F;
    }

    /** Continuous idle bob progress 0..1 based on time */
    public float getIdleProgress() {
        return (System.currentTimeMillis() % 2400L) / 2400.0F;
    }
}
