package fun.enoughvisuals.systems.modules.modules.visual;

import fun.enoughvisuals.systems.modules.Module;
import fun.enoughvisuals.systems.modules.api.Category;
import fun.enoughvisuals.systems.modules.api.Register;
import fun.enoughvisuals.systems.modules.settings.BooleanSetting;
import fun.enoughvisuals.systems.modules.settings.ModeSetting;
import fun.enoughvisuals.systems.modules.settings.SliderSetting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;

@Register(name = "Custom Knife", id = "custom_knife", description = "Визуальные ножи вместо мечей (CS-стиль)", category = Category.VISUAL)
public class CustomKnife extends Module {

    public static CustomKnife INSTANCE;

    public final ModeSetting knife = add(new ModeSetting("Нож", "knife", "Тип ножа", "M9", "M9", "Karambit", "Butterfly", "Flip", "Skeleton", "Classic"));
    public final SliderSetting scale = add(new SliderSetting("Масштаб", "scale", "Общий масштаб модели", 0.85, 0.3, 2.0, 0.05));
    public final SliderSetting offsetX = add(new SliderSetting("Смещение X", "offset_x", "Смещение по X", 0.0, -1.5, 1.5, 0.05));
    public final SliderSetting offsetY = add(new SliderSetting("Смещение Y", "offset_y", "Смещение по Y", 0.0, -1.5, 1.5, 0.05));
    public final SliderSetting offsetZ = add(new SliderSetting("Смещение Z", "offset_z", "Смещение по Z", 0.0, -1.5, 1.5, 0.05));
    public final SliderSetting inspectSpeed = add(new SliderSetting("Скорость осмотра", "inspect_speed", "Скорость анимации осмотра", 1.0, 0.3, 3.0, 0.1));
    public final BooleanSetting idleSway = add(new BooleanSetting("Idle sway", "idle_sway", "Плавное покачивание в руке", true));

    public CustomKnife() {
        INSTANCE = this;
    }

    public boolean shouldReplace(ItemStack stack) {
        return isEnabled() && !stack.isEmpty() && stack.getItem() instanceof SwordItem;
    }
}
