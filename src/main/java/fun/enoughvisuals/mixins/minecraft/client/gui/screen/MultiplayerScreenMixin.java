package fun.enoughvisuals.mixins.minecraft.client.gui.screen;

import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.network.ServerInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiplayerScreen.class)
public abstract class MultiplayerScreenMixin {
    private static final String PINNED = "mc.hypemc.pro";

    @Shadow private ButtonWidget buttonDelete;
    @Shadow private int selectedEntry;

    @Inject(method = "updateButtonActivationStates", at = @At("TAIL"))
    private void enough$disableDeleteForPinned(CallbackInfo ci) {
        if (buttonDelete == null || selectedEntry < 0) return;
        MultiplayerScreen screen = (MultiplayerScreen) (Object) this;
        var list = screen.getServerList();
        if (selectedEntry < list.size()) {
            ServerInfo info = list.get(selectedEntry);
            if (info != null && PINNED.equalsIgnoreCase(info.address)) {
                buttonDelete.active = false;
            }
        }
    }
}
