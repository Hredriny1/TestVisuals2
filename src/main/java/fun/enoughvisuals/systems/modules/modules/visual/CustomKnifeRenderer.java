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
 * Procedural, first-person butterfly knife model. Geometry is defined locally
 * so this renderer does not depend on or modify Minecraft's item model data.
 * The existing vanilla iron-block texture is used as the blade/handle surface.
 */
public final class CustomKnifeRenderer {
    private static final Identifier SURFACE_TEXTURE = Identifier.ofVanilla("textures/block/iron_block.png");

    private CustomKnifeRenderer() {
    }

    public static void render(
            LivingEntity entity,
            boolean leftHanded,
            MatrixStack matrices,
            VertexConsumerProvider vertexConsumers,
            int light,
            float inspectProgress
    ) {
        float inspect = Math.max(0.0F, Math.min(1.0F, inspectProgress));
        float side = leftHanded ? -1.0F : 1.0F;
        VertexConsumer vertices = vertexConsumers.getBuffer(
                RenderLayer.getEntityCutoutNoCull(SURFACE_TEXTURE)
        );

        matrices.push();
        try {
            // Mirror the same compact local model for the opposite hand.
            matrices.scale(side, 1.0F, 1.0F);

            // Fixed blade and central pivot.
            drawBlade(matrices, vertices, light);
            drawBox(matrices, vertices, light,
                    -0.075F, -0.035F, -0.035F,
                    0.075F, 0.005F, 0.035F,
                    125, 130, 138);

            // First butterfly handle.
            drawHandle(matrices, vertices, light, -0.070F, 0.00F, -0.025F);

            // The second handle swings around the pivot during inspect.
            matrices.push();
            try {
                matrices.translate(0.070F, 0.00F, 0.0F);
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(115.0F * inspect));
                matrices.translate(-0.070F, 0.00F, 0.0F);
                drawHandle(matrices, vertices, light, 0.070F, 0.00F, 0.025F);
            } finally {
                matrices.pop();
            }
        } finally {
            matrices.pop();
        }
    }

    private static void drawBlade(MatrixStack matrices, VertexConsumer vertices, int light) {
        MatrixStack.Entry entry = matrices.peek();
        Matrix4f position = entry.getPositionMatrix();
        Matrix3f normal = entry.getNormalMatrix();
        float front = -0.012F;
        float back = 0.012F;

        // Tapered, pointed blade profile in the local XY plane.
        float[][] outline = {
                {-0.045F, -0.025F},
                { 0.045F, -0.025F},
                { 0.038F,  0.205F},
                { 0.000F,  0.405F},
                {-0.038F,  0.205F}
        };

        // Front and back surfaces, split into triangles for a pointed tip.
        for (int i = 1; i < outline.length - 1; i++) {
            vertex(vertices, entry, position, normal, outline[0][0], outline[0][1], front,
                    0.08F, 0.05F, 0.10F, 0.94F, 190, 197, 205, light);
            vertex(vertices, entry, position, normal, outline[i][0], outline[i][1], front,
                    0.43F, 0.05F, 0.10F, 0.94F, 205, 211, 218, light);
            vertex(vertices, entry, position, normal, outline[i + 1][0], outline[i + 1][1], front,
                    0.43F, 0.95F, 0.10F, 0.94F, 225, 229, 234, light);

            vertex(vertices, entry, position, normal, outline[i + 1][0], outline[i + 1][1], back,
                    0.43F, 0.95F, 0.90F, 0.94F, 150, 157, 165, light);
            vertex(vertices, entry, position, normal, outline[i][0], outline[i][1], back,
                    0.43F, 0.05F, 0.90F, 0.94F, 165, 172, 180, light);
            vertex(vertices, entry, position, normal, outline[0][0], outline[0][1], back,
                    0.08F, 0.05F, 0.90F, 0.94F, 155, 162, 170, light);
        }

        // Narrow dark edge around the blade.
        for (int i = 0; i < outline.length; i++) {
            float[] a = outline[i];
            float[] b = outline[(i + 1) % outline.length];
            quad(matrices, vertices, light,
                    a[0], a[1], front, b[0], b[1], front,
                    b[0], b[1], back, a[0], a[1], back,
                    105, 112, 121);
        }
    }

    private static void drawHandle(MatrixStack matrices, VertexConsumer vertices, int light,
                                   float pivotX, float pivotY, float z) {
        drawBox(matrices, vertices, light,
                pivotX - 0.022F, pivotY - 0.335F, z - 0.014F,
                pivotX + 0.022F, pivotY + 0.015F, z + 0.014F,
                65, 69, 77);

        // Bright side strips and pivot cap make the two folding handles distinct.
        drawBox(matrices, vertices, light,
                pivotX - 0.024F, pivotY - 0.300F, z - 0.017F,
                pivotX - 0.017F, pivotY - 0.065F, z + 0.017F,
                153, 158, 166);
        drawBox(matrices, vertices, light,
                pivotX - 0.027F, pivotY - 0.025F, z - 0.020F,
                pivotX + 0.027F, pivotY + 0.010F, z + 0.020F,
                185, 190, 198);
    }

    private static void drawBox(MatrixStack matrices, VertexConsumer vertices, int light,
                                float minX, float minY, float minZ,
                                float maxX, float maxY, float maxZ,
                                int red, int green, int blue) {
        // Front/back, top/bottom and both sides; a small UV region repeats the surface texture.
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
        vertex(vertices, entry, position, normal, x1, y1, z1, 0.0F, 0.0F, 0.0F, 0.0F,
                red, green, blue, light);
        vertex(vertices, entry, position, normal, x2, y2, z2, 1.0F, 0.0F, 0.0F, 0.0F,
                red, green, blue, light);
        vertex(vertices, entry, position, normal, x3, y3, z3, 1.0F, 1.0F, 0.0F, 0.0F,
                red, green, blue, light);
        vertex(vertices, entry, position, normal, x4, y4, z4, 0.0F, 1.0F, 0.0F, 0.0F,
                red, green, blue, light);
    }

    private static void vertex(VertexConsumer consumer, MatrixStack.Entry entry,
                               Matrix4f position, Matrix3f normal,
                               float x, float y, float z, float u, float v,
                               float nx, float ny, float nz,
                               int red, int green, int blue, int light) {
        consumer.vertex(position, x, y, z)
                .color(red, green, blue, 255)
                .texture(u, v)
                .overlay(OverlayTexture.DEFAULT_UV)
                .light(light)
                .normal(normal, nx, ny, nz);
    }
}
