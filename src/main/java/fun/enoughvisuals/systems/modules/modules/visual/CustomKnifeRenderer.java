package fun.enoughvisuals.systems.modules.modules.visual;

import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

/**
 * Renders the real OBJ Karambit model with existing animations and settings.
 */
public final class CustomKnifeRenderer {
    private static final Identifier TEXTURE = Identifier.ofVanilla("textures/block/iron_block.png");
    private static ObjKnifeModel karambitModel;

    private CustomKnifeRenderer() {}

    private static ObjKnifeModel getKarambit() {
        if (karambitModel == null) {
            karambitModel = ObjKnifeModel.load(Identifier.of("enoughvisuals", "models/knife/karambit.obj"));
        }
        return karambitModel;
    }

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

        float inspect = Math.max(0.0F, Math.min(1.0F, inspectProgress));
        float idle = idleProgress * (float) Math.PI * 2.0F;
        float swing = Math.max(0.0F, Math.min(1.0F, swingProgress));
        float side = leftHanded ? -1.0F : 1.0F;

        double scale = module.getScale();
        double ox = module.getOffsetX();
        double oy = module.getOffsetY();
        double oz = module.getOffsetZ();
        boolean sway = module.isIdleSwayEnabled();

        VertexConsumer vertices = vertexConsumers.getBuffer(
                RenderLayer.getEntityCutoutNoCull(TEXTURE)
        );

        matrices.push();
        try {
            matrices.translate((float) ox * side, (float) oy, (float) oz);
            matrices.scale((float) scale * side * 0.85F, (float) scale * 0.85F, (float) scale * 0.85F);

            // Orient the model so the blade points forward/up nicely
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0F));
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F * side));
            matrices.translate(0.0F, -0.15F, 0.0F);

            if (sway) {
                float breath = (float) Math.sin(idle) * 0.014F;
                float tiltX = (float) Math.sin(idle * 0.6F) * 2.8F;
                float tiltY = (float) Math.cos(idle * 0.4F) * 1.8F * side;
                matrices.translate(0.0F, breath, 0.0F);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(tiltX));
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(tiltY));
            }

            if (swing > 0.01F) {
                float s = swing;
                float thrust = (float) Math.sin(s * Math.PI) * 0.20F;
                float rotZ = (float) Math.sin(s * Math.PI) * 32.0F * side;
                matrices.translate(0.0F, 0.03F * (1.0F - s), thrust);
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(rotZ));
            }

            if (inspect > 0.01F) {
                float i = inspect;
                matrices.translate(0.03F * side, 0.10F * i, 0.14F * i);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-28.0F * i));
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(42.0F * i * side));
            }

            // For now only the real Karambit OBJ is used for all types.
            // You can later add more models and switch on knifeType.
            getKarambit().render(matrices, vertices, light);
        } finally {
            matrices.pop();
        }
    }
}
