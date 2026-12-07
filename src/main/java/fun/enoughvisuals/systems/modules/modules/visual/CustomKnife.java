package fun.enoughvisuals.systems.modules.modules.visual;

import fun.enoughvisuals.systems.modules.Module;
import fun.enoughvisuals.systems.modules.api.Category;
import fun.enoughvisuals.systems.modules.api.Register;
import fun.enoughvisuals.systems.modules.settings.BindSetting;
import fun.enoughvisuals.systems.modules.settings.BooleanSetting;
import fun.enoughvisuals.systems.modules.settings.ModeSetting;
import fun.enoughvisuals.systems.modules.settings.SliderSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundEvents;
import org.lwjgl.glfw.GLFW;

/**
 * Premium first-person custom knife visual.
 * Replaces any sword with a selected CS-style knife model and cinematic animations.
 * Original procedural implementation.
 */
@Register(
        name = "Custom Knife",
        id = "custom_knife",
        description = "Премиум-замена меча на нож (CS-style) с анимациями осмотра, idle и удара",
        category = Category.VISUAL
)
public final class CustomKnife extends Module {
    private static final long BASE_INSPECT_DURATION_MS = 1_600L;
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

    public final SliderSetting scale = add(new SliderSetting(
            "Масштаб",
            "scale",
            "Общий масштаб ножа",
            1.05,
            0.6,
            1.8,
            0.01
    ));

    public final SliderSetting offsetX = add(new SliderSetting(
            "Смещение X",
            "offset_x",
            "Горизонтальное смещение",
            0.12,
            -0.5,
            0.5,
            0.01
    ));

    public final SliderSetting offsetY = add(new SliderSetting(
            "Смещение Y",
            "offset_y",
            "Вертикальное смещение",
            -0.18,
            -0.6,
            0.3,
            0.01
    ));

    public final SliderSetting offsetZ = add(new SliderSetting(
            "Смещение Z",
            "offset_z",
            "Глубина (ближе/дальше)",
            0.08,
            -0.4,
            0.4,
            0.01
    ));

    public final SliderSetting inspectSpeed = add(new SliderSetting(
            "Скорость осмотра",
            "inspect_speed",
            "Множитель скорости анимации осмотра",
            1.0,
            0.4,
            2.2,
            0.05
    ));

    public final BooleanSetting idleSway = add(new BooleanSetting(
            "Idle покачивание",
            "idle_sway",
            "Плавное покачивание в руке",
            true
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

    public double getScale() { return scale.get(); }
    public double getOffsetX() { return offsetX.get(); }
    public double getOffsetY() { return offsetY.get(); }
    public double getOffsetZ() { return offsetZ.get(); }
    public boolean isIdleSwayEnabled() { return idleSway.get(); }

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
            client.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.45F, 1.9F);
        }
        inspectKeyWasDown = keyDown;
    }

    /** Eased inspect progress [0, 1], speed-aware. */
    public float getInspectProgress() {
        if (inspectStartedAtMs == 0L) return 0.0F;

        double speed = Math.max(0.4, inspectSpeed.get());
        long duration = (long) (BASE_INSPECT_DURATION_MS / speed);
        float progress = (System.currentTimeMillis() - inspectStartedAtMs) / (float) duration;
        if (progress >= 1.0F) {
            inspectStartedAtMs = 0L;
            return 0.0F;
        }

        progress = Math.max(0.0F, Math.min(1.0F, progress));
        // Smooth ease-in-out with slight overshoot feel
        return progress < 0.5F
                ? 2.0F * progress * progress
                : 1.0F - (float) Math.pow(-2.0F * progress + 2.0F, 2.0F) / 2.0F;
    }

    /** Continuous idle phase. */
    public float getIdleProgress() {
        return (System.currentTimeMillis() % 2800L) / 2800.0F;
    }

    /** Approximate hand swing progress from entity. */
    public float getSwingProgress(LivingEntity entity) {
        if (entity == null) return 0.0F;
        try {
            return Math.max(0.0F, Math.min(1.0F, entity.getHandSwingProgress(1.0F)));
        } catch (Exception ignored) {
            return 0.0F;
        }
    }
}
