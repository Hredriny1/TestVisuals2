package fun.enoughvisuals.systems.modules.modules.visual;

import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

/**
 * Simple procedural knife renderer.
 * Reference models (CC BY 4.0): https://vinish.dev/free-3d-models/daggers-and-knives
 * Full GeckoLib .geo.json can replace this later.
 */
public final class CustomKnifeRenderer {

    private CustomKnifeRenderer() {}

    public static void render(MatrixStack matrices, VertexConsumerProvider consumers, int light, float tickDelta, float swingProgress, Arm arm) {
        CustomKnife mod = CustomKnife.INSTANCE;
        if (mod == null || !mod.isEnabled()) return;

        matrices.push();

        boolean right = arm == Arm.RIGHT;
        float dir = right ? 1f : -1f;

        matrices.translate(0.48f * dir + mod.offsetX.get().floatValue() * dir,
                -0.38f + mod.offsetY.get().floatValue(),
                -0.55f + mod.offsetZ.get().floatValue());

        float scale = mod.scale.get().floatValue();
        matrices.scale(scale * 0.9f, scale * 0.9f, scale * 0.9f);

        if (mod.idleSway.get()) {
            float time = (System.currentTimeMillis() % 8000L) / 1000f;
            float sway = MathHelper.sin(time * 2.2f) * 0.025f;
            matrices.translate(0, sway, 0);
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(sway * 50f));
        }

        float inspect = MathHelper.clamp(swingProgress * 2.5f * mod.inspectSpeed.get().floatValue(), 0f, 1f);
        if (inspect > 0.01f) {
            float ease = easeInOut(inspect);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(ease * 160f * dir));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(ease * -30f));
        }

        float swing = MathHelper.sin(swingProgress * MathHelper.PI);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(swing * -40f));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(swing * 25f * dir));

        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-85f));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(95f * dir));

        VertexConsumer buffer = consumers.getBuffer(net.minecraft.client.render.RenderLayer.getSolid());
        drawKnife(matrices, buffer, light);

        matrices.pop();
    }

    private static float easeInOut(float t) {
        return t < 0.5f ? 2f * t * t : 1f - MathHelper.pow(-2f * t + 2f, 2f) / 2f;
    }

    private static void drawKnife(MatrixStack matrices, VertexConsumer vc, int light) {
        Matrix4f m = matrices.peek().getPositionMatrix();

        // Handle
        drawBox(m, vc, -0.035f, -0.02f, -0.11f, 0.035f, 0.06f, 0.0f, 35, 32, 30, light);
        // Pommel
        drawBox(m, vc, -0.04f, -0.03f, -0.14f, 0.04f, 0.07f, -0.11f, 50, 48, 45, light);
        // Guard
        drawBox(m, vc, -0.08f, 0.04f, -0.015f, 0.08f, 0.075f, 0.02f, 170, 172, 175, light);
        // Blade body
        drawBox(m, vc, -0.018f, 0.055f, -0.01f, 0.018f, 0.38f, 0.012f, 200, 205, 210, light);
        // Blade tip
        drawBox(m, vc, -0.008f, 0.42f, -0.004f, 0.008f, 0.07f, 0.006f, 220, 222, 225, light);
    }

    private static void drawBox(Matrix4f m, VertexConsumer vc,
                                float x1, float y1, float z1,
                                float x2, float y2, float z2,
                                int r, int g, int b, int light) {
        quad(m, vc, x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2, r, g, b, light);
        quad(m, vc, x2, y1, z1, x1, y1, z1, x1, y2, z1, x2, y2, z1, r, g, b, light);
        quad(m, vc, x1, y2, z2, x2, y2, z2, x2, y2, z1, x1, y2, z1, r, g, b, light);
        quad(m, vc, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2, r, g, b, light);
        quad(m, vc, x2, y1, z2, x2, y1, z1, x2, y2, z1, x2, y2, z2, r, g, b, light);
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
