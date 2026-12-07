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
            // Position in hand
            matrices.translate((float) ox * side, (float) oy, (float) oz);

            // Much smaller scale - Blender models are usually too big for Minecraft items
            float s = (float) scale * 0.045F;
            matrices.scale(s * side, s, s);

            // Orientation for typical Blender knife OBJ
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0F));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(90.0F * side));
            matrices.translate(0.0F, 0.0F, 0.0F);

            if (sway) {
                float breath = (float) Math.sin(idle) * 0.4F;
                float tiltX = (float) Math.sin(idle * 0.6F) * 3.0F;
                float tiltY = (float) Math.cos(idle * 0.4F) * 2.0F * side;
                matrices.translate(0.0F, breath, 0.0F);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(tiltX));
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(tiltY));
            }

            if (swing > 0.01F) {
                float sw = swing;
                float thrust = (float) Math.sin(sw * Math.PI) * 6.0F;
                float rotZ = (float) Math.sin(sw * Math.PI) * 25.0F * side;
                matrices.translate(0.0F, 0.0F, thrust);
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(rotZ));
            }

            if (inspect > 0.01F) {
                float i = inspect;
                matrices.translate(1.5F * side * i, 2.0F * i, 3.0F * i);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-30.0F * i));
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(45.0F * i * side));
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
