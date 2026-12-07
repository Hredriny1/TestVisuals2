package fun.enoughvisuals.systems.modules.modules.visual;

import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

/**
 * Renders the real OBJ knife model with existing animations and settings.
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
            // Base position & scale
            matrices.translate((float) ox * side, (float) oy, (float) oz);
            float s = (float) scale * 0.7F;
            matrices.scale(s * side, s, s);

            // Orient model (Blender OBJ usually needs this)
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0F));
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F * side));
            matrices.translate(0.0F, -0.12F, 0.05F);

            if (sway) {
                float breath = (float) Math.sin(idle) * 0.012F;
                float tiltX = (float) Math.sin(idle * 0.6F) * 2.5F;
                float tiltY = (float) Math.cos(idle * 0.4F) * 1.6F * side;
                matrices.translate(0.0F, breath, 0.0F);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(tiltX));
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(tiltY));
            }

            if (swing > 0.01F) {
                float sw = swing;
                float thrust = (float) Math.sin(sw * Math.PI) * 0.18F;
                float rotZ = (float) Math.sin(sw * Math.PI) * 28.0F * side;
                matrices.translate(0.0F, 0.02F * (1.0F - sw), thrust);
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(rotZ));
            }

            if (inspect > 0.01F) {
                float i = inspect;
                matrices.translate(0.02F * side, 0.08F * i, 0.12F * i);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-25.0F * i));
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(38.0F * i * side));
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
