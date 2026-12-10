package fun.enoughvisuals.systems.modules.modules.visual;

import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

public final class CustomKnifeRenderer {

    private CustomKnifeRenderer() {}

    public static void render(MatrixStack matrices, VertexConsumerProvider consumers, int light, float tickDelta, float swingProgress, Arm arm) {
        CustomKnife mod = CustomKnife.INSTANCE;
        if (mod == null || !mod.isEnabled()) return;

        matrices.push();

        // Base positioning (right-hand bias)
        boolean right = arm == Arm.RIGHT;
        float dir = right ? 1f : -1f;

        matrices.translate(0.56f * dir + mod.offsetX.get().floatValue() * dir,
                -0.52f + mod.offsetY.get().floatValue(),
                -0.72f + mod.offsetZ.get().floatValue());

        float scale = mod.scale.get().floatValue();
        matrices.scale(scale, scale, scale);

        // Idle sway
        if (mod.idleSway.get()) {
            float time = (System.currentTimeMillis() % 10000L) / 1000f;
            float sway = MathHelper.sin(time * 1.8f) * 0.03f;
            matrices.translate(0, sway, 0);
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(sway * 40f));
        }

        // Inspect animation (hold R or via swingProgress proxy for now)
        // TODO: bind to actual inspect key later
        float inspect = MathHelper.clamp(swingProgress * 2.2f * mod.inspectSpeed.get().floatValue(), 0f, 1f);
        if (inspect > 0.01f) {
            float ease = easeInOut(inspect);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(ease * 140f * dir));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(ease * -25f));
        }

        // Swing
        float swing = MathHelper.sin(swingProgress * MathHelper.PI);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(swing * -35f));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(swing * 20f * dir));

        // Orient blade forward
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-90f));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(90f * dir));

        VertexConsumer buffer = consumers.getBuffer(net.minecraft.client.render.RenderLayer.getSolid());
        drawSimpleKnife(matrices, buffer, light);

        matrices.pop();
    }

    private static float easeInOut(float t) {
        return t < 0.5f ? 2f * t * t : 1f - MathHelper.pow(-2f * t + 2f, 2f) / 2f;
    }

    private static void drawSimpleKnife(MatrixStack matrices, VertexConsumer vc, int light) {
        Matrix4f m = matrices.peek().getPositionMatrix();

        // Handle (dark)
        drawBox(m, vc, -0.04f, 0.0f, -0.12f, 0.04f, 0.08f, 0.02f, 40, 40, 42, light);
        // Guard
        drawBox(m, vc, -0.09f, 0.06f, -0.04f, 0.09f, 0.09f, 0.04f, 180, 180, 185, light);
        // Blade (metal)
        drawBox(m, vc, -0.025f, 0.08f, -0.02f, 0.025f, 0.42f, 0.015f, 210, 215, 220, light);
        // Tip
        drawBox(m, vc, -0.012f, 0.48f, -0.008f, 0.012f, 0.06f, 0.008f, 230, 232, 235, light);
    }

    private static void drawBox(Matrix4f m, VertexConsumer vc,
                                float x1, float y1, float z1,
                                float x2, float y2, float z2,
                                int r, int g, int b, int light) {
        // Front
        quad(m, vc, x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2, r, g, b, light);
        // Back
        quad(m, vc, x2, y1, z1, x1, y1, z1, x1, y2, z1, x2, y2, z1, r, g, b, light);
        // Top
        quad(m, vc, x1, y2, z2, x2, y2, z2, x2, y2, z1, x1, y2, z1, r, g, b, light);
        // Bottom
        quad(m, vc, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2, r, g, b, light);
        // Right
        quad(m, vc, x2, y1, z2, x2, y1, z1, x2, y2, z1, x2, y2, z2, r, g, b, light);
        // Left
        quad(m, vc, x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1, r, g, b, light);
    }

    private static void quad(Matrix4f m, VertexConsumer vc,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float x3, float y3, float z3,
                             float x4, float y4, float z4,
                             int r, int g, int b, int light) {
        vc.vertex(m, x1, y1, z1).color(r, g, b, 255).texture(0, 0).light(light).normal(0, 1, 0);
        vc.vertex(m, x2, y2, z2).color(r, g, b, 255).texture(1, 0).light(light).normal(0, 1, 0);
        vc.vertex(m, x3, y3, z3).color(r, g, b, 255).texture(1, 1).light(light).normal(0, 1, 0);
        vc.vertex(m, x4, y4, z4).color(r, g, b, 255).texture(0, 1).light(light).normal(0, 1, 0);
    }
}
