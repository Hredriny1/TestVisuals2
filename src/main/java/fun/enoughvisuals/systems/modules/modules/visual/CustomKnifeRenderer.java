package fun.enoughvisuals.systems.modules.modules.visual;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import org.lwjgl.opengl.GL11;

/**
 * Renders the OBJ knife in first person.
 * Fixed: uniform scale, no culling, solid metallic color, better orientation.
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

        // Disable face culling so we see both sides of thin geometry
        RenderSystem.disableCull();

        matrices.push();
        try {
            // Position in hand
            matrices.translate((float) ox * side, (float) oy, (float) oz);

            // Uniform scale. Model is ~2.24 long on X. 0.18 brings it to ~0.4 blocks.
            float s = (float) scale * 0.18F;
            matrices.scale(s, s, s); // same on all axes

            // Orientation: make the blade point forward (negative Z in first-person)
            // Model is long on X, flat on Y.
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-90.0F));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0F));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(15.0F * side));

            // Center it a bit
            matrices.translate(0.0F, 0.0F, 0.0F);

            if (sway) {
                float breath = (float) Math.sin(idle) * 0.02F;
                float tiltX = (float) Math.sin(idle * 0.5F) * 2.0F;
                float tiltY = (float) Math.cos(idle * 0.3F) * 1.5F * side;
                matrices.translate(0.0F, breath, 0.0F);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(tiltX));
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(tiltY));
            }

            if (swing > 0.01F) {
                float sw = swing;
                float thrust = (float) Math.sin(sw * Math.PI) * 0.25F;
                float rotZ = (float) Math.sin(sw * Math.PI) * 30.0F * side;
                matrices.translate(0.0F, 0.0F, thrust);
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(rotZ));
            }

            if (inspect > 0.01F) {
                float i = inspect;
                matrices.translate(0.05F * side, 0.12F * i, 0.18F * i);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-35.0F * i));
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(50.0F * i * side));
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
