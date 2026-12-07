package fun.enoughvisuals.systems.modules.modules.visual;

import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

/**
 * Renders the real OBJ knife model in first person with proper scale and hand position.
 * Model bounds: ~2.24 x 0.05 x 0.52 — scaled to fit nicely in hand.
 */
public final class CustomKnifeRenderer {
    private static final Identifier TEXTURE = Identifier.ofVanilla("textures/block/iron_block.png");
    private static final Identifier MODEL_ID = Identifier.of("enoughvisuals", "models/knife/karambit.obj");
    private static ObjKnifeModel model;

    private CustomKnifeRenderer() {}

    private static ObjKnifeModel getModel() {
        if (model == null) {
            model = ObjKnifeModel.load(MODEL_ID);
        }
        return model;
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
            // Position in the lower-right of the screen (typical first-person item)
            matrices.translate((float) ox * side, (float) oy, (float) oz);

            // Scale: model is ~2.24 units long, we want ~0.4-0.5 in hand
            float s = (float) scale * 0.22F;
            matrices.scale(s * side, s, s);

            // Orient: model is long on X, flat on Y. Rotate so blade points forward/up.
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-90.0F * side));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(12.0F));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(8.0F * side));

            // Slight offset so it sits in the palm area
            matrices.translate(0.0F, -0.15F, 0.05F);

            if (sway) {
                float breath = (float) Math.sin(idle) * 0.015F;
                float tiltX = (float) Math.sin(idle * 0.55F) * 2.2F;
                float tiltY = (float) Math.cos(idle * 0.35F) * 1.4F * side;
                matrices.translate(0.0F, breath, 0.0F);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(tiltX));
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(tiltY));
            }

            if (swing > 0.01F) {
                float sw = swing;
                float thrust = (float) Math.sin(sw * Math.PI) * 0.22F;
                float rotZ = (float) Math.sin(sw * Math.PI) * 35.0F * side;
                matrices.translate(0.0F, 0.02F * (1.0F - sw), thrust);
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(rotZ));
            }

            if (inspect > 0.01F) {
                float i = inspect;
                matrices.translate(0.04F * side, 0.10F * i, 0.16F * i);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-32.0F * i));
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(48.0F * i * side));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(12.0F * i * side));
            }

            ObjKnifeModel m = getModel();
            if (m != null && !m.isEmpty()) {
                m.render(matrices, vertices, light);
            }
        } finally {
            matrices.pop();
        }
    }
}
