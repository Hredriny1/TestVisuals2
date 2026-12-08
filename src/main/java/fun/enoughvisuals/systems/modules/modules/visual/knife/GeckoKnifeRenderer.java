package fun.enoughvisuals.systems.modules.modules.visual.knife;

import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import software.bernie.geckolib.renderer.GeoObjectRenderer;

/**
 * Renders CS2 knife models via GeckoLib in first person.
 */
public final class GeckoKnifeRenderer {
    private static final GeckoKnifeRenderer INSTANCE = new GeckoKnifeRenderer();
    private final KnifeGeoModel model = new KnifeGeoModel();
    private final GeoObjectRenderer<KnifeAnimatable> renderer;
    private String currentKnife = "butterfly";

    private GeckoKnifeRenderer() {
        this.renderer = new GeoObjectRenderer<>(this.model);
    }

    public static GeckoKnifeRenderer get() {
        return INSTANCE;
    }

    public void setKnife(String id) {
        this.currentKnife = id;
        this.model.setKnifeId(id);
    }

    public void render(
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
        // Map knife type to model id
        String id = "butterfly";
        if (knifeType != null && knifeType.toLowerCase().contains("karambit")) {
            id = "karambit";
        }
        setKnife(id);

        // Simple animation state
        if (inspectProgress > 0.1F) {
            KnifeAnimatable.INSTANCE.setAnimation("inspect", false);
        } else if (swingProgress > 0.1F) {
            KnifeAnimatable.INSTANCE.setAnimation("melee_1", false);
        } else {
            KnifeAnimatable.INSTANCE.setAnimation("idle", true);
        }

        float side = leftHanded ? -1.0F : 1.0F;

        matrices.push();
        try {
            // Position in lower-right
            matrices.translate(0.22F * side, -0.18F, 0.05F);

            // Scale and orient
            float s = 0.55F;
            matrices.scale(s * side, s, s);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-80.0F * side));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(15.0F));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(8.0F * side));

            Identifier texture = Identifier.of("enoughvisuals", "textures/item/" + currentKnife + ".png");
            RenderLayer layer = RenderLayer.getEntityCutoutNoCull(texture);
            VertexConsumer buffer = vertexConsumers.getBuffer(layer);

            this.renderer.render(matrices, KnifeAnimatable.INSTANCE, vertexConsumers, layer, buffer, light, 0.0F);
        } finally {
            matrices.pop();
        }
    }
}
