package fun.enoughvisuals.systems.modules.modules.visual;

import fun.enoughvisuals.systems.modules.modules.visual.knife.GeckoKnifeRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;

/**
 * Renders CS2 knife via GeckoLib (Butterfly / Karambit).
 */
public final class CustomKnifeRenderer {
    private CustomKnifeRenderer() {}

    public static void render(
            LivingEntity entity,
            boolean leftHanded,
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers,
            int light,
            float inspectProgress,
            float idleProgress,
            float swingProgress,
            String knifeType
    ) {
        CustomKnife module = CustomKnife.getInstance();
        if (module == null) return;

        // Delegate to GeckoLib renderer
        GeckoKnifeRenderer.get().render(
                entity,
                leftHanded,
                matrices,
                vertexConsumers,
                light,
                inspectProgress,
                idleProgress,
                swingProgress,
                knifeType
        );
    }
}
