package fun.enoughvisuals.systems.modules.modules.visual;

import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Premium procedural first-person CS-style knife models.
 * Includes idle sway, cinematic inspect (knife-specific), and stab/slash swing.
 * Geometry is hand-tuned for proportions close to real CS knives.
 */
public final class CustomKnifeRenderer {
    private static final Identifier SURFACE_TEXTURE = Identifier.ofVanilla("textures/block/iron_block.png");

    private CustomKnifeRenderer() {}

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
                RenderLayer.getEntityCutoutNoCull(SURFACE_TEXTURE)
        );

        matrices.push();
        try {
            // Positioning & scale (lower-right feel, configurable)
            matrices.translate((float) ox * side, (float) oy, (float) oz);
            matrices.scale((float) scale * side, (float) scale, (float) scale);

            // Idle sway (subtle breathing + slight tilt)
            if (sway) {
                float breath = (float) Math.sin(idle) * 0.018F;
                float tiltX = (float) Math.sin(idle * 0.65F) * 3.5F;
                float tiltY = (float) Math.cos(idle * 0.45F) * 2.2F * side;
                matrices.translate(0.0F, breath, 0.0F);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(tiltX));
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(tiltY));
            }

            // Swing: knife-style stab / short slash instead of sword arc
            if (swing > 0.01F) {
                float s = swing;
                // Quick forward thrust then recover
                float thrust = (float) Math.sin(s * Math.PI) * 0.22F;
                float rotZ = (float) Math.sin(s * Math.PI) * 35.0F * side;
                float rotX = (float) Math.sin(s * Math.PI * 0.8) * -18.0F;
                matrices.translate(0.0F, 0.04F * (1.0F - s), thrust);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(rotX));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(rotZ));
            }

            // Cinematic inspect (knife-specific base pose + extra)
            if (inspect > 0.01F) {
                float i = inspect;
                // Common raise & present
                matrices.translate(0.02F * side, 0.12F * i, 0.16F * i);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-32.0F * i));
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(48.0F * i * side));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(12.0F * i * side));
            }

            switch (knifeType == null ? "Butterfly" : knifeType) {
                case "Karambit" -> drawKarambit(matrices, vertices, light, inspect);
                case "M9 Bayonet" -> drawM9(matrices, vertices, light, inspect);
                case "Flip Knife" -> drawFlip(matrices, vertices, light, inspect);
                case "Skeleton" -> drawSkeleton(matrices, vertices, light, inspect);
                case "Classic" -> drawClassic(matrices, vertices, light, inspect);
                default -> drawButterfly(matrices, vertices, light, inspect);
            }
        } finally {
            matrices.pop();
        }
    }

    private static void drawButterfly(MatrixStack matrices, VertexConsumer vertices, int light, float inspect) {
        // Blade (slightly tapered)
        drawBlade(matrices, vertices, light, 0.0F, 0.0F, 0.40F, 0.044F, 210, 216, 224);
        // Center pivot
        drawBox(matrices, vertices, light,
                -0.068F, -0.028F, -0.028F,
                0.068F, 0.018F, 0.028F,
                145, 150, 158);
        // Fixed handle
        drawHandle(matrices, vertices, light, -0.062F, 0.0F, -0.020F);
        // Opening handle (cinematic flip on inspect)
        matrices.push();
        try {
            matrices.translate(0.062F, 0.0F, 0.0F);
            float open = 140.0F * inspect + (float) Math.sin(inspect * Math.PI) * 20.0F;
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(open));
            matrices.translate(-0.062F, 0.0F, 0.0F);
            drawHandle(matrices, vertices, light, 0.062F, 0.0F, 0.020F);
        } finally {
            matrices.pop();
        }
    }

    private static void drawKarambit(MatrixStack matrices, VertexConsumer vertices, int light, float inspect) {
        // Curved blade — multi-segment approximation of the classic hook
        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(22.0F + 6.0F * inspect));
        // Main body
        drawBox(matrices, vertices, light,
                -0.011F, 0.01F, -0.007F,
                0.011F, 0.28F, 0.007F,
                205, 211, 218);
        // Curve 1
        matrices.translate(0.0F, 0.26F, 0.0F);
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(42.0F));
        drawBox(matrices, vertices, light,
                -0.010F, 0.0F, -0.006F,
                0.010F, 0.12F, 0.006F,
                190, 196, 204);
        // Curve 2 (tip)
        matrices.translate(0.0F, 0.10F, 0.0F);
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(38.0F));
        drawBox(matrices, vertices, light,
                -0.008F, 0.0F, -0.005F,
                0.008F, 0.09F, 0.005F,
                175, 182, 190);
        matrices.pop();

        // Ring handle
        drawBox(matrices, vertices, light,
                -0.048F, -0.26F, -0.016F,
                0.048F, -0.02F, 0.016F,
                68, 72, 80);
        drawBox(matrices, vertices, light,
                -0.058F, -0.24F, -0.010F,
                -0.038F, -0.05F, 0.010F,
                162, 167, 174);
        // Finger ring detail
        drawBox(matrices, vertices, light,
                -0.022F, -0.22F, -0.008F,
                0.022F, -0.18F, 0.008F,
                140, 145, 152);
    }

    private static void drawM9(MatrixStack matrices, VertexConsumer vertices, int light, float inspect) {
        // Long clip-point blade
        drawBlade(matrices, vertices, light, 0.0F, 0.015F, 0.44F, 0.040F, 200, 206, 214);
        // Guard
        drawBox(matrices, vertices, light,
                -0.085F, -0.012F, -0.022F,
                0.085F, 0.012F, 0.022F,
                172, 177, 184);
        // Handle (textured look via color bands)
        drawBox(matrices, vertices, light,
                -0.026F, -0.34F, -0.014F,
                0.026F, -0.01F, 0.014F,
                52, 55, 62);
        drawBox(matrices, vertices, light,
                -0.030F, -0.32F, -0.018F,
                -0.018F, -0.04F, 0.018F,
                148, 153, 160);
        // Pommel
        drawBox(matrices, vertices, light,
                -0.034F, -0.36F, -0.016F,
                0.034F, -0.32F, 0.016F,
                182, 187, 194);
    }

    private static void drawFlip(MatrixStack matrices, VertexConsumer vertices, int light, float inspect) {
        drawBlade(matrices, vertices, light, 0.0F, 0.0F, 0.37F, 0.042F, 208, 214, 221);
        matrices.push();
        matrices.translate(0.0F, -0.03F, 0.0F);
        float flip = 95.0F * inspect;
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(flip));
        drawBox(matrices, vertices, light,
                -0.024F, -0.30F, -0.013F,
                0.024F, 0.015F, 0.013F,
                58, 62, 70);
        drawBox(matrices, vertices, light,
                -0.028F, -0.28F, -0.016F,
                -0.016F, -0.05F, 0.016F,
                152, 157, 164);
        matrices.pop();
    }

    private static void drawSkeleton(MatrixStack matrices, VertexConsumer vertices, int light, float inspect) {
        drawBlade(matrices, vertices, light, 0.0F, 0.0F, 0.41F, 0.038F, 198, 204, 212);
        // Open frame handle
        drawBox(matrices, vertices, light,
                -0.028F, -0.29F, -0.009F,
                -0.016F, -0.02F, 0.009F,
                88, 92, 100);
        drawBox(matrices, vertices, light,
                0.016F, -0.29F, -0.009F,
                0.028F, -0.02F, 0.009F,
                88, 92, 100);
        drawBox(matrices, vertices, light,
                -0.026F, -0.31F, -0.011F,
                0.026F, -0.27F, 0.011F,
                128, 133, 140);
        drawBox(matrices, vertices, light,
                -0.026F, -0.03F, -0.011F,
                0.026F, 0.01F, 0.011F,
                128, 133, 140);
    }

    private static void drawClassic(MatrixStack matrices, VertexConsumer vertices, int light, float inspect) {
        drawBlade(matrices, vertices, light, 0.0F, 0.0F, 0.35F, 0.046F, 195, 190, 175);
        drawBox(matrices, vertices, light,
                -0.034F, -0.27F, -0.014F,
                0.034F, -0.01F, 0.014F,
                78, 68, 52);
        drawBox(matrices, vertices, light,
                -0.038F, -0.04F, -0.018F,
                0.038F, 0.02F, 0.018F,
                168, 158, 138);
    }

    private static void drawBlade(MatrixStack matrices, VertexConsumer vertices, int light,
                                  float baseY, float tipY, float length, float width,
                                  int r, int g, int blue) {
        MatrixStack.Entry entry = matrices.peek();
        Matrix4f position = entry.getPositionMatrix();
        Matrix3f normal = entry.getNormalMatrix();
        float front = -0.009F;
        float back = 0.009F;
        float halfW = width * 0.5F;

        float[][] outline = {
                {-halfW, baseY},
                { halfW, baseY},
                { halfW * 0.82F, baseY + length * 0.52F},
                { 0.0F, baseY + length},
                {-halfW * 0.82F, baseY + length * 0.52F}
        };

        for (int i = 1; i < outline.length - 1; i++) {
            vertex(vertices, entry, position, normal, outline[0][0], outline[0][1], front,
                    0.08F, 0.05F, r, g, blue, light);
            vertex(vertices, entry, position, normal, outline[i][0], outline[i][1], front,
                    0.48F, 0.05F, Math.min(255, r + 12), Math.min(255, g + 10), Math.min(255, blue + 8), light);
            vertex(vertices, entry, position, normal, outline[i + 1][0], outline[i + 1][1], front,
                    0.48F, 0.95F, Math.min(255, r + 20), Math.min(255, g + 18), Math.min(255, blue + 14), light);

            vertex(vertices, entry, position, normal, outline[i + 1][0], outline[i + 1][1], back,
                    0.48F, 0.95F, Math.max(0, r - 40), Math.max(0, g - 38), Math.max(0, blue - 36), light);
            vertex(vertices, entry, position, normal, outline[i][0], outline[i][1], back,
                    0.48F, 0.05F, Math.max(0, r - 30), Math.max(0, g - 28), Math.max(0, blue - 26), light);
            vertex(vertices, entry, position, normal, outline[0][0], outline[0][1], back,
                    0.08F, 0.05F, Math.max(0, r - 45), Math.max(0, g - 42), Math.max(0, blue - 40), light);
        }

        for (int i = 0; i < outline.length; i++) {
            float[] a = outline[i];
            float[] next = outline[(i + 1) % outline.length];
            quad(matrices, vertices, light,
                    a[0], a[1], front, next[0], next[1], front,
                    next[0], next[1], back, a[0], a[1], back,
                    Math.max(0, r - 55), Math.max(0, g - 52), Math.max(0, blue - 50));
        }
    }

    private static void drawHandle(MatrixStack matrices, VertexConsumer vertices, int light,
                                   float pivotX, float pivotY, float z) {
        drawBox(matrices, vertices, light,
                pivotX - 0.019F, pivotY - 0.33F, z - 0.011F,
                pivotX + 0.019F, pivotY + 0.010F, z + 0.011F,
                60, 64, 72);
        drawBox(matrices, vertices, light,
                pivotX - 0.022F, pivotY - 0.30F, z - 0.014F,
                pivotX - 0.015F, pivotY - 0.05F, z + 0.014F,
                156, 161, 168);
        drawBox(matrices, vertices, light,
                pivotX - 0.025F, pivotY - 0.018F, z - 0.016F,
                pivotX + 0.025F, pivotY + 0.006F, z + 0.016F,
                190, 194, 202);
    }

    private static void drawBox(MatrixStack matrices, VertexConsumer vertices, int light,
                                float minX, float minY, float minZ,
                                float maxX, float maxY, float maxZ,
                                int red, int green, int blue) {
        quad(matrices, vertices, light,
                minX, minY, minZ, maxX, minY, minZ,
                maxX, maxY, minZ, minX, maxY, minZ, red, green, blue);
        quad(matrices, vertices, light,
                maxX, minY, maxZ, minX, minY, maxZ,
                minX, maxY, maxZ, maxX, maxY, maxZ, red, green, blue);
        quad(matrices, vertices, light,
                minX, maxY, minZ, maxX, maxY, minZ,
                maxX, maxY, maxZ, minX, maxY, maxZ, red, green, blue);
        quad(matrices, vertices, light,
                minX, minY, maxZ, maxX, minY, maxZ,
                maxX, minY, minZ, minX, minY, minZ, red, green, blue);
        quad(matrices, vertices, light,
                minX, minY, maxZ, minX, minY, minZ,
                minX, maxY, minZ, minX, maxY, maxZ, red, green, blue);
        quad(matrices, vertices, light,
                maxX, minY, minZ, maxX, minY, maxZ,
                maxX, maxY, maxZ, maxX, maxY, minZ, red, green, blue);
    }

    private static void quad(MatrixStack matrices, VertexConsumer vertices, int light,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2,
                             float x3, float y3, float z3,
                             float x4, float y4, float z4,
                             int red, int green, int blue) {
        MatrixStack.Entry entry = matrices.peek();
        Matrix4f position = entry.getPositionMatrix();
        Matrix3f normal = entry.getNormalMatrix();
        vertex(vertices, entry, position, normal, x1, y1, z1, 0.0F, 0.0F, red, green, blue, light);
        vertex(vertices, entry, position, normal, x2, y2, z2, 1.0F, 0.0F, red, green, blue, light);
        vertex(vertices, entry, position, normal, x3, y3, z3, 1.0F, 1.0F, red, green, blue, light);
        vertex(vertices, entry, position, normal, x4, y4, z4, 0.0F, 1.0F, red, green, blue, light);
    }

    private static void vertex(VertexConsumer consumer, MatrixStack.Entry entry,
                               Matrix4f position, Matrix3f normal,
                               float x, float y, float z, float u, float v,
                               int red, int green, int blue, int light) {
        consumer.vertex(position, x, y, z)
                .color(red, green, blue, 255)
                .texture(u, v)
                .overlay(OverlayTexture.DEFAULT_UV)
                .light(light)
                .normal(entry, 0.0F, 0.0F, 1.0F);
    }
}
