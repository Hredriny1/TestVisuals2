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
 * Renders the OBJ knife in first person.
 * Positioning and motion tuned after CS2-Viewmodel style grip + sway/bob/attack.
 * GeckoLib integration remains disabled until API is matched.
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

        // Disable back-face culling so the model doesn't look like a wireframe with holes
        RenderSystem.disableCull();

        matrices.push();
        try {
            // Base position in first-person space (lower right, not covering crosshair)
            // Inspired by CS2 knife grip offsets
            float baseX = 0.22F * side;
            float baseY = -0.18F;
            float baseZ = -0.12F;

            matrices.translate(
                    (float) ox * side + baseX,
                    (float) oy + baseY,
                    (float) oz + baseZ
            );

            // Uniform scale — models from OBJ are often in different units
            float s = (float) scale * 0.085F;
            matrices.scale(s, s, s);

            // Orientation: blade forward, handle in hand
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-85.0F * side));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(12.0F));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(8.0F * side));

            // Idle sway / breathing (CS2-style)
            if (sway) {
                float breath = (float) Math.sin(idle) * 0.012F;
                float tiltX = (float) Math.sin(idle * 0.55F) * 2.2F;
                float tiltY = (float) Math.cos(idle * 0.35F) * 1.6F * side;
                float tiltZ = (float) Math.sin(idle * 0.22F) * 1.1F * side;
                matrices.translate(0.0F, breath, 0.0F);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(tiltX));
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(tiltY));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(tiltZ));
            }

            // Attack / swing — more like a knife thrust than a sword swing
            if (swing > 0.01F) {
                float sw = swing;
                float thrust = (float) Math.sin(sw * Math.PI) * 0.35F;
                float rotZ = (float) Math.sin(sw * Math.PI) * 28.0F * side;
                float rotX = (float) Math.sin(sw * Math.PI * 0.7F) * -22.0F;
                matrices.translate(0.04F * side * sw, 0.015F * (1.0F - sw), thrust);
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(rotZ));
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(rotX));
            }

            // Inspect animation — cinematic rotate
            if (inspect > 0.01F) {
                float i = inspect;
                // Ease in-out already applied in module
                matrices.translate(0.08F * side * i, 0.18F * i, 0.28F * i);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-55.0F * i));
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(70.0F * i * side));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(25.0F * i * side));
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
