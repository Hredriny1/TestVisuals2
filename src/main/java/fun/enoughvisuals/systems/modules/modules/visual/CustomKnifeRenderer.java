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
 * High-detail procedural first-person CS-style knives.
 * Geometry is built from many segments for smoother curves and better proportions.
 * Metallic look is achieved via multi-tone shading. All positioning/animation settings are preserved.
 *
 * NOTE: For true 3D models (OBJ / Blockbench geo.json + textures) add your own assets
 * and replace the draw* methods with a model loader (AzureLib / custom BakedModel).
 * Copyrighted CS:GO models cannot be redistributed here.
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
            matrices.translate((float) ox * side, (float) oy, (float) oz);
            matrices.scale((float) scale * side, (float) scale, (float) scale);

            if (sway) {
                float breath = (float) Math.sin(idle) * 0.016F;
                float tiltX = (float) Math.sin(idle * 0.62F) * 3.2F;
                float tiltY = (float) Math.cos(idle * 0.42F) * 2.0F * side;
                matrices.translate(0.0F, breath, 0.0F);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(tiltX));
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(tiltY));
            }

            if (swing > 0.01F) {
                float s = swing;
                float thrust = (float) Math.sin(s * Math.PI) * 0.24F;
                float rotZ = (float) Math.sin(s * Math.PI) * 38.0F * side;
                float rotX = (float) Math.sin(s * Math.PI * 0.75F) * -20.0F;
                matrices.translate(0.0F, 0.035F * (1.0F - s), thrust);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(rotX));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(rotZ));
            }

            if (inspect > 0.01F) {
                float i = inspect;
                matrices.translate(0.025F * side, 0.13F * i, 0.17F * i);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-34.0F * i));
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(50.0F * i * side));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(14.0F * i * side));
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

    // ===== High-detail models =====

    private static void drawButterfly(MatrixStack matrices, VertexConsumer vertices, int light, float inspect) {
        drawDetailedBlade(matrices, vertices, light, 0.0F, 0.0F, 0.42F, 0.046F, 215, 220, 228);
        drawBox(matrices, vertices, light, -0.072F, -0.030F, -0.030F, 0.072F, 0.020F, 0.030F, 150, 155, 162);
        drawDetailedHandle(matrices, vertices, light, -0.064F, 0.0F, -0.018F);
        matrices.push();
        try {
            matrices.translate(0.064F, 0.0F, 0.0F);
            float open = 145.0F * inspect + (float) Math.sin(inspect * Math.PI) * 25.0F;
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(open));
            matrices.translate(-0.064F, 0.0F, 0.0F);
            drawDetailedHandle(matrices, vertices, light, 0.064F, 0.0F, 0.018F);
        } finally {
            matrices.pop();
        }
    }

    private static void drawKarambit(MatrixStack matrices, VertexConsumer vertices, int light, float inspect) {
        // Multi-segment curved blade (closer to real Karambit hook)
        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(20.0F + 5.0F * inspect));
        for (int i = 0; i < 7; i++) {
            float t = i / 6.0F;
            float yOff = 0.02F + t * 0.30F;
            float rot = t * 70.0F;
            float w = 0.012F - t * 0.004F;
            matrices.push();
            matrices.translate(0.0F, yOff, 0.0F);
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(rot));
            int shade = 200 - i * 6;
            drawBox(matrices, vertices, light, -w, 0.0F, -0.006F, w, 0.048F, 0.006F, shade, shade + 6, shade + 12);
            matrices.pop();
        }
        matrices.pop();

        // Ring handle
        drawBox(matrices, vertices, light, -0.050F, -0.28F, -0.018F, 0.050F, -0.015F, 0.018F, 65, 69, 77);
        drawBox(matrices, vertices, light, -0.060F, -0.26F, -0.012F, -0.040F, -0.04F, 0.012F, 160, 165, 172);
        drawBox(matrices, vertices, light, -0.020F, -0.24F, -0.008F, 0.020F, -0.20F, 0.008F, 135, 140, 147);
    }

    private static void drawM9(MatrixStack matrices, VertexConsumer vertices, int light, float inspect) {
        drawDetailedBlade(matrices, vertices, light, 0.0F, 0.012F, 0.46F, 0.042F, 205, 211, 218);
        drawBox(matrices, vertices, light, -0.090F, -0.014F, -0.024F, 0.090F, 0.014F, 0.024F, 175, 180, 187);
        drawDetailedHandle(matrices, vertices, light, 0.0F, -0.02F, 0.0F);
        drawBox(matrices, vertices, light, -0.036F, -0.38F, -0.018F, 0.036F, -0.34F, 0.018F, 185, 190, 197);
    }

    private static void drawFlip(MatrixStack matrices, VertexConsumer vertices, int light, float inspect) {
        drawDetailedBlade(matrices, vertices, light, 0.0F, 0.0F, 0.39F, 0.044F, 210, 216, 223);
        matrices.push();
        matrices.translate(0.0F, -0.025F, 0.0F);
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(100.0F * inspect));
        drawDetailedHandle(matrices, vertices, light, 0.0F, 0.0F, 0.0F);
        matrices.pop();
    }

    private static void drawSkeleton(MatrixStack matrices, VertexConsumer vertices, int light, float inspect) {
        drawDetailedBlade(matrices, vertices, light, 0.0F, 0.0F, 0.43F, 0.040F, 200, 206, 214);
        drawBox(matrices, vertices, light, -0.030F, -0.31F, -0.010F, -0.018F, -0.015F, 0.010F, 85, 89, 97);
        drawBox(matrices, vertices, light, 0.018F, -0.31F, -0.010F, 0.030F, -0.015F, 0.010F, 85, 89, 97);
        drawBox(matrices, vertices, light, -0.028F, -0.33F, -0.012F, 0.028F, -0.29F, 0.012F, 125, 130, 137);
        drawBox(matrices, vertices, light, -0.028F, -0.035F, -0.012F, 0.028F, 0.012F, 0.012F, 125, 130, 137);
    }

    private static void drawClassic(MatrixStack matrices, VertexConsumer vertices, int light, float inspect) {
        drawDetailedBlade(matrices, vertices, light, 0.0F, 0.0F, 0.36F, 0.048F, 198, 192, 178);
        drawBox(matrices, vertices, light, -0.036F, -0.29F, -0.016F, 0.036F, -0.01F, 0.016F, 75, 65, 50);
        drawBox(matrices, vertices, light, -0.040F, -0.045F, -0.020F, 0.040F, 0.022F, 0.020F, 165, 155, 135);
    }

    private static void drawDetailedBlade(MatrixStack matrices, VertexConsumer vertices, int light,
                                          float baseY, float tipY, float length, float width,
                                          int r, int g, int blue) {
        MatrixStack.Entry entry = matrices.peek();
        Matrix4f position = entry.getPositionMatrix();
        Matrix3f normal = entry.getNormalMatrix();
        float front = -0.008F;
        float back = 0.008F;
        float halfW = width * 0.5F;

        float[][] outline = {
                {-halfW, baseY},
                { halfW, baseY},
                { halfW * 0.88F, baseY + length * 0.35F},
                { halfW * 0.72F, baseY + length * 0.65F},
                { 0.0F, baseY + length},
                {-halfW * 0.72F, baseY + length * 0.65F},
                {-halfW * 0.88F, baseY + length * 0.35F}
        };

        for (int i = 1; i < outline.length - 1; i++) {
            int shadeAdd = i * 3;
            vertex(vertices, entry, position, normal, outline[0][0], outline[0][1], front,
                    0.05F, 0.05F, r, g, blue, light);
            vertex(vertices, entry, position, normal, outline[i][0], outline[i][1], front,
                    0.5F, 0.05F, Math.min(255, r + 15 + shadeAdd), Math.min(255, g + 12 + shadeAdd), Math.min(255, blue + 10 + shadeAdd), light);
            vertex(vertices, entry, position, normal, outline[i + 1][0], outline[i + 1][1], front,
                    0.5F, 0.95F, Math.min(255, r + 22 + shadeAdd), Math.min(255, g + 18 + shadeAdd), Math.min(255, blue + 14 + shadeAdd), light);

            vertex(vertices, entry, position, normal, outline[i + 1][0], outline[i + 1][1], back,
                    0.5F, 0.95F, Math.max(0, r - 45), Math.max(0, g - 42), Math.max(0, blue - 40), light);
            vertex(vertices, entry, position, normal, outline[i][0], outline[i][1], back,
                    0.5F, 0.05F, Math.max(0, r - 35), Math.max(0, g - 32), Math.max(0, blue - 30), light);
            vertex(vertices, entry, position, normal, outline[0][0], outline[0][1], back,
                    0.05F, 0.05F, Math.max(0, r - 50), Math.max(0, g - 47), Math.max(0, blue - 45), light);
        }

        for (int i = 0; i < outline.length; i++) {
            float[] a = outline[i];
            float[] next = outline[(i + 1) % outline.length];
            quad(matrices, vertices, light,
                    a[0], a[1], front, next[0], next[1], front,
                    next[0], next[1], back, a[0], a[1], back,
                    Math.max(0, r - 60), Math.max(0, g - 55), Math.max(0, blue - 52));
        }
    }

    private static void drawDetailedHandle(MatrixStack matrices, VertexConsumer vertices, int light,
                                           float pivotX, float pivotY, float z) {
        // Main grip
        drawBox(matrices, vertices, light,
                pivotX - 0.020F, pivotY - 0.34F, z - 0.012F,
                pivotX + 0.020F, pivotY + 0.012F, z + 0.012F,
                58, 62, 70);
        // Side detail
        drawBox(matrices, vertices, light,
                pivotX - 0.024F, pivotY - 0.31F, z - 0.015F,
                pivotX - 0.016F, pivotY - 0.04F, z + 0.015F,
                155, 160, 168);
        // Bolster
        drawBox(matrices, vertices, light,
                pivotX - 0.027F, pivotY - 0.020F, z - 0.017F,
                pivotX + 0.027F, pivotY + 0.008F, z + 0.017F,
                188, 192, 200);
        // Pommel-ish end
        drawBox(matrices, vertices, light,
                pivotX - 0.022F, pivotY - 0.36F, z - 0.013F,
                pivotX + 0.022F, pivotY - 0.32F, z + 0.013F,
                140, 145, 152);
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
