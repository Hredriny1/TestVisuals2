package fun.enoughvisuals.systems.modules.modules.visual;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.resource.Resource;
import net.minecraft.util.Identifier;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Simple OBJ loader. Renders with solid metallic color (no texture dependency).
 */
public final class ObjKnifeModel {
    public final List<float[]> vertices = new ArrayList<>();
    public final List<float[]> uvs = new ArrayList<>();
    public final List<float[]> normals = new ArrayList<>();
    public final List<int[]> faces = new ArrayList<>();

    private ObjKnifeModel() {}

    public static ObjKnifeModel load(Identifier id) {
        ObjKnifeModel model = new ObjKnifeModel();
        try {
            Optional<Resource> resource = MinecraftClient.getInstance().getResourceManager().getResource(id);
            if (resource.isEmpty()) {
                System.err.println("[CustomKnife] Model not found: " + id);
                return model;
            }
            try (InputStream is = resource.get().getInputStream();
                 BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    line = line.trim();
                    if (line.isEmpty() || line.startsWith("#")) continue;
                    if (line.startsWith("v ")) {
                        String[] p = line.split("\\s+");
                        if (p.length >= 4) {
                            model.vertices.add(new float[]{
                                    Float.parseFloat(p[1]),
                                    Float.parseFloat(p[2]),
                                    Float.parseFloat(p[3])
                            });
                        }
                    } else if (line.startsWith("vt ")) {
                        String[] p = line.split("\\s+");
                        if (p.length >= 3) {
                            model.uvs.add(new float[]{
                                    Float.parseFloat(p[1]),
                                    Float.parseFloat(p[2])
                            });
                        }
                    } else if (line.startsWith("vn ")) {
                        String[] p = line.split("\\s+");
                        if (p.length >= 4) {
                            model.normals.add(new float[]{
                                    Float.parseFloat(p[1]),
                                    Float.parseFloat(p[2]),
                                    Float.parseFloat(p[3])
                            });
                        }
                    } else if (line.startsWith("f ")) {
                        String[] parts = line.substring(2).trim().split("\\s+");
                        if (parts.length < 3) continue;
                        for (int i = 1; i < parts.length - 1; i++) {
                            int[] face = new int[9];
                            parseVertex(parts[0], face, 0);
                            parseVertex(parts[i], face, 3);
                            parseVertex(parts[i + 1], face, 6);
                            model.faces.add(face);
                        }
                    }
                }
            }
            System.out.println("[CustomKnife] Loaded model " + id + ": " + model.vertices.size() + " verts, " + model.faces.size() + " faces");
        } catch (Exception e) {
            System.err.println("[CustomKnife] Failed to load model " + id);
            e.printStackTrace();
        }
        return model;
    }

    private static void parseVertex(String token, int[] out, int offset) {
        String[] p = token.split("/");
        out[offset] = p.length > 0 && !p[0].isEmpty() ? Integer.parseInt(p[0]) - 1 : -1;
        out[offset + 1] = p.length > 1 && !p[1].isEmpty() ? Integer.parseInt(p[1]) - 1 : -1;
        out[offset + 2] = p.length > 2 && !p[2].isEmpty() ? Integer.parseInt(p[2]) - 1 : -1;
    }

    public boolean isEmpty() {
        return faces.isEmpty() || vertices.isEmpty();
    }

    public void render(MatrixStack matrices, VertexConsumer vertices, int light) {
        if (this.faces.isEmpty()) return;
        MatrixStack.Entry entry = matrices.peek();
        Matrix4f pos = entry.getPositionMatrix();
        Matrix3f normalMat = entry.getNormalMatrix();

        // Polished steel / silver metallic
        int baseR = 185, baseG = 190, baseB = 200;

        for (int[] face : this.faces) {
            for (int i = 0; i < 3; i++) {
                int vi = face[i * 3];
                int ni = face[i * 3 + 2];

                float[] v = vi >= 0 && vi < this.vertices.size() ? this.vertices.get(vi) : new float[]{0, 0, 0};
                float[] n = ni >= 0 && ni < this.normals.size() ? this.normals.get(ni) : new float[]{0, 1, 0};

                Vector3f transformedNormal = new Vector3f(n[0], n[1], n[2]);
                normalMat.transform(transformedNormal);
                transformedNormal.normalize();

                // Directional shading with a bit more contrast for metallic look
                float shade = 0.45F + Math.max(0.0F, transformedNormal.y) * 0.55F;
                shade += Math.max(0.0F, transformedNormal.z) * 0.12F;
                shade = Math.min(1.15F, shade);

                int r = Math.min(255, (int) (baseR * shade));
                int g = Math.min(255, (int) (baseG * shade));
                int b = Math.min(255, (int) (baseB * shade));

                vertices.vertex(pos, v[0], v[1], v[2])
                        .color(r, g, b, 255)
                        .texture(0.5F, 0.5F)
                        .overlay(0)
                        .light(light)
                        .normal(entry, transformedNormal.x, transformedNormal.y, transformedNormal.z);
            }
        }
    }
}
