package fun.enoughvisuals.mixins.minecraft.client.render.item;

import fun.enoughvisuals.systems.modules.modules.visual.CustomKnife;
import fun.enoughvisuals.systems.modules.modules.visual.CustomKnifeRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ModelTransformationMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Replaces first-person sword models with the selected premium custom knife when the module is enabled. */
@Mixin(HeldItemRenderer.class)
public abstract class CustomKnifeHeldItemRendererMixin {
    @Shadow
    public abstract void renderItem(LivingEntity entity, ItemStack item,
                                    ModelTransformationMode renderMode, boolean leftHanded,
                                    MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light);

    @Redirect(
            method = "renderFirstPersonItem",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/render/item/HeldItemRenderer;renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ModelTransformationMode;ZLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V"
            )
    )
    private void enough$renderKnifeInsteadOfSword(
            HeldItemRenderer renderer,
            LivingEntity entity,
            ItemStack item,
            ModelTransformationMode renderMode,
            boolean leftHanded,
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers,
            int light
    ) {
        CustomKnife module = CustomKnife.getInstance();
        if (module != null && module.shouldReplace(item)) {
            float swing = module.getSwingProgress(entity);
            CustomKnifeRenderer.render(
                    entity,
                    leftHanded,
                    matrices,
                    vertexConsumers,
                    light,
                    module.getInspectProgress(),
                    module.getIdleProgress(),
                    swing,
                    module.getSelectedKnife()
            );
            return;
        }

        // Preserve original rendering for everything else
        renderItem(entity, item, renderMode, leftHanded, matrices, vertexConsumers, light);
    }
}
