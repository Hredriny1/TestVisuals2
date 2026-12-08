package fun.enoughvisuals.systems.modules.modules.visual;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

/**
 * Renders the OBJ knife in first person, tuned to CS-style hold
 * (lower-right, blade forward, reasonable size).
 */
public final class CustomKnifeRenderer {
    private static final Identifier TEXTURE = Identifier.ofVanilla("textures/block/white_concrete.png");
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

        RenderSystem.disableCull();

        matrices.push();
        try {
            // Position in lower-right, similar to CS knife hold
            matrices.translate((float) ox * side + 0.18F * side, (float) oy - 0.12F, (float) oz + 0.05F);

            // Scale: model ~2.24 long. 0.14 gives ~0.31 blocks — closer to video size
            float s = (float) scale * 0.14F;
            matrices.scale(s, s, s);

            // Orientation: blade points roughly forward-right, handle back
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-70.0F * side));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(25.0F));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(12.0F * side));

            if (sway) {
                float breath = (float) Math.sin(idle) * 0.018F;
                float tiltX = (float) Math.sin(idle * 0.45F) * 1.8F;
                float tiltY = (float) Math.cos(idle * 0.28F) * 1.2F * side;
                matrices.translate(0.0F, breath, 0.0F);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(tiltX));
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(tiltY));
            }

            if (swing > 0.01F) {
                float sw = swing;
                float thrust = (float) Math.sin(sw * Math.PI) * 0.28F;
                float rotZ = (float) Math.sin(sw * Math.PI) * 42.0F * side;
                matrices.translate(0.0F, 0.02F * (1.0F - sw), thrust);
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(rotZ));
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-18.0F * sw));
            }

            if (inspect > 0.01F) {
                float i = inspect;
                // Bring it more center and rotate for inspect
                matrices.translate(0.06F * side, 0.14F * i, 0.20F * i);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-40.0F * i));
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(55.0F * i * side));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(20.0F * i * side));
            }

            ObjKnifeModel m = getModel();
            if (m != null && !m.isEmpty()) {
                m.render(matrices, vertices, light);
            }
        } finally {
            matrices.pop();
            RenderSystem.enableCull();
        }
    }
}
