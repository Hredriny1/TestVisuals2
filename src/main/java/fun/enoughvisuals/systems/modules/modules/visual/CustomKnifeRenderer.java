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
 * Procedural first-person knife models with idle and inspect animations.
 * Supports multiple knife styles. Uses vanilla iron texture for surfaces.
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
            String knifeType
    ) {
        float inspect = Math.max(0.0F, Math.min(1.0F, inspectProgress));
        float idle = idleProgress * (float) Math.PI * 2.0F;
        float side = leftHanded ? -1.0F : 1.0F;

        VertexConsumer vertices = vertexConsumers.getBuffer(
                RenderLayer.getEntityCutoutNoCull(SURFACE_TEXTURE)
        );

        matrices.push();
        try {
            // Base orientation + idle sway + inspect pose
            matrices.scale(side, 1.0F, 1.0F);
            matrices.translate(0.0F, -0.02F + (float) Math.sin(idle) * 0.012F, 0.0F);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees((float) Math.sin(idle * 0.7F) * 4.0F));
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float) Math.cos(idle * 0.5F) * 3.0F * side));

            // Inspect: raise, rotate, present the knife
            if (inspect > 0.01F) {
                float i = inspect;
                matrices.translate(0.0F, 0.08F * i, 0.12F * i);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-25.0F * i));
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(40.0F * i * side));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(15.0F * i * side));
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
        // Blade
        drawBlade(matrices, vertices, light, 0.0F, 0.0F, 0.38F, 0.042F);
        // Pivot / center
        drawBox(matrices, vertices, light,
                -0.07F, -0.03F, -0.03F,
                0.07F, 0.02F, 0.03F,
                140, 145, 152);
        // Left handle (fixed)
        drawHandle(matrices, vertices, light, -0.065F, 0.0F, -0.022F, 0.0F);
        // Right handle (opens on inspect)
        matrices.push();
        try {
            matrices.translate(0.065F, 0.0F, 0.0F);
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(130.0F * inspect));
            matrices.translate(-0.065F, 0.0F, 0.0F);
            drawHandle(matrices, vertices, light, 0.065F, 0.0F, 0.022F, 0.0F);
        } finally {
            matrices.pop();
        }
    }

    private static void drawKarambit(MatrixStack matrices, VertexConsumer vertices, int light, float inspect) {
        // Curved blade approximation with several boxes
        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(18.0F + 8.0F * inspect));
        drawBox(matrices, vertices, light,
                -0.012F, 0.02F, -0.008F,
                0.012F, 0.32F, 0.008F,
                200, 206, 214);
        matrices.translate(0.0F, 0.30F, 0.0F);
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(55.0F));
        drawBox(matrices, vertices, light,
                -0.010F, 0.0F, -0.007F,
                0.010F, 0.14F, 0.007F,
                185, 192, 200);
        matrices.pop();

        // Handle ring
        drawBox(matrices, vertices, light,
                -0.045F, -0.28F, -0.018F,
                0.045F, -0.02F, 0.018F,
                70, 74, 82);
        drawBox(matrices, vertices, light,
                -0.055F, -0.26F, -0.012F,
                -0.035F, -0.06F, 0.012F,
                160, 165, 172);
    }

    private static void drawM9(MatrixStack matrices, VertexConsumer vertices, int light, float inspect) {
        // Long straight blade with slight clip point
        drawBlade(matrices, vertices, light, 0.0F, 0.02F, 0.42F, 0.038F);
        // Guard
        drawBox(matrices, vertices, light,
                -0.08F, -0.015F, -0.025F,
                0.08F, 0.015F, 0.025F,
                170, 175, 182);
        // Handle
        drawBox(matrices, vertices, light,
                -0.028F, -0.32F, -0.016F,
                0.028F, -0.01F, 0.016F,
                55, 58, 65);
        drawBox(matrices, vertices, light,
                -0.032F, -0.30F, -0.020F,
                -0.020F, -0.04F, 0.020F,
                145, 150, 158);
        // Pommel
        drawBox(matrices, vertices, light,
                -0.035F, -0.34F, -0.018F,
                0.035F, -0.30F, 0.018F,
                180, 185, 192);
    }

    private static void drawFlip(MatrixStack matrices, VertexConsumer vertices, int light, float inspect) {
        drawBlade(matrices, vertices, light, 0.0F, 0.0F, 0.36F, 0.040F);
        // Flip handle that rotates
        matrices.push();
        matrices.translate(0.0F, -0.04F, 0.0F);
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(90.0F * inspect));
        drawBox(matrices, vertices, light,
                -0.025F, -0.30F, -0.014F,
                0.025F, 0.02F, 0.014F,
                60, 64, 72);
        drawBox(matrices, vertices, light,
                -0.030F, -0.28F, -0.018F,
                -0.018F, -0.05F, 0.018F,
                150, 155, 162);
        matrices.pop();
    }

    private static void drawSkeleton(MatrixStack matrices, VertexConsumer vertices, int light, float inspect) {
        drawBlade(matrices, vertices, light, 0.0F, 0.0F, 0.40F, 0.036F);
        // Open skeleton handle
        drawBox(matrices, vertices, light,
                -0.030F, -0.28F, -0.010F,
                -0.018F, -0.02F, 0.010F,
                90, 94, 102);
        drawBox(matrices, vertices, light,
                0.018F, -0.28F, -0.010F,
                0.030F, -0.02F, 0.010F,
                90, 94, 102);
        drawBox(matrices, vertices, light,
                -0.028F, -0.30F, -0.012F,
                0.028F, -0.26F, 0.012F,
                130, 135, 142);
        drawBox(matrices, vertices, light,
                -0.028F, -0.04F, -0.012F,
                0.028F, 0.01F, 0.012F,
                130, 135, 142);
    }

    private static void drawClassic(MatrixStack matrices, VertexConsumer vertices, int light, float inspect) {
        drawBlade(matrices, vertices, light, 0.0F, 0.0F, 0.34F, 0.044F);
        drawBox(matrices, vertices, light,
                -0.035F, -0.26F, -0.015F,
                0.035F, -0.01F, 0.015F,
                80, 70, 55);
        drawBox(matrices, vertices, light,
                -0.040F, -0.04F, -0.020F,
                0.040F, 0.02F, 0.020F,
                170, 160, 140);
    }

    private static void drawBlade(MatrixStack matrices, VertexConsumer vertices, int light,
                                  float baseY, float tipY, float length, float width) {
        MatrixStack.Entry entry = matrices.peek();
        Matrix4f position = entry.getPositionMatrix();
        Matrix3f normal = entry.getNormalMatrix();
        float front = -0.010F;
        float back = 0.010F;
        float halfW = width * 0.5F;

        float[][] outline = {
                {-halfW, baseY},
                { halfW, baseY},
                { halfW * 0.85F, baseY + length * 0.55F},
                { 0.0F, baseY + length},
                {-halfW * 0.85F, baseY + length * 0.55F}
        };

        for (int i = 1; i < outline.length - 1; i++) {
            vertex(vertices, entry, position, normal, outline[0][0], outline[0][1], front,
                    0.08F, 0.05F, 195, 202, 210, light);
            vertex(vertices, entry, position, normal, outline[i][0], outline[i][1], front,
                    0.45F, 0.05F, 210, 216, 222, light);
            vertex(vertices, entry, position, normal, outline[i + 1][0], outline[i + 1][1], front,
                    0.45F, 0.95F, 230, 234, 238, light);

            vertex(vertices, entry, position, normal, outline[i + 1][0], outline[i + 1][1], back,
                    0.45F, 0.95F, 145, 152, 160, light);
            vertex(vertices, entry, position, normal, outline[i][0], outline[i][1], back,
                    0.45F, 0.05F, 160, 167, 175, light);
            vertex(vertices, entry, position, normal, outline[0][0], outline[0][1], back,
                    0.08F, 0.05F, 150, 157, 165, light);
        }

        for (int i = 0; i < outline.length; i++) {
            float[] a = outline[i];
            float[] b = outline[(i + 1) % outline.length];
            quad(matrices, vertices, light,
                    a[0], a[1], front, b[0], b[1], front,
                    b[0], b[1], back, a[0], a[1], back,
                    100, 107, 116);
        }
    }

    private static void drawHandle(MatrixStack matrices, VertexConsumer vertices, int light,
                                   float pivotX, float pivotY, float z, float rot) {
        drawBox(matrices, vertices, light,
                pivotX - 0.020F, pivotY - 0.32F, z - 0.012F,
                pivotX + 0.020F, pivotY + 0.012F, z + 0.012F,
                62, 66, 74);
        drawBox(matrices, vertices, light,
                pivotX - 0.023F, pivotY - 0.29F, z - 0.015F,
                pivotX - 0.016F, pivotY - 0.06F, z + 0.015F,
                155, 160, 168);
        drawBox(matrices, vertices, light,
                pivotX - 0.026F, pivotY - 0.02F, z - 0.018F,
                pivotX + 0.026F, pivotY + 0.008F, z + 0.018F,
                188, 192, 200);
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
