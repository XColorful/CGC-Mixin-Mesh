package dev.xcolorful.cgcmixin.mesh.client.model.mesh;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.xcolorful.cgcmixin.mesh.client.config.MeshClientConfig;
import dev.xcolorful.cgcmixin.mesh.client.util.MeshRenderStats;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.NeedHumanReview;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.PureAiGenerated;
import dev.xcolorful.cgcmixin.mesh.core.api.resource.assets.model.bedrock.geometry.PolyMeshTag;
import dev.xcolorful.customgun.client.api.model.bedrock.IBedrockCube;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * 单个骨骼上的 poly_mesh 几何，直接作为 CGC {@link IBedrockCube} 挂到 {@code BedrockPart.cubes}，
 * 由 CGC 的渲染 / 静态烘焙 / 分块烘焙路径统一编译。
 *
 * <p>坐标按 CGC 方块约定转换为骨骼局部空间：X 不变、Y 翻转、Z 不变，均为绝对坐标减骨骼 pivot 后除以 16。
 * 多边形的顶点顺序已在构造时按多数决校正为朝外绕序，并与平面法线保持一致，以适配 CGC 的剔除渲染。</p>
 */
@NeedHumanReview
@PureAiGenerated
public final class PolyMesh implements IBedrockCube {

    private final float[] xs;
    private final float[] ys;
    private final float[] zs;
    private final float[] normalsX;
    private final float[] normalsY;
    private final float[] normalsZ;
    private final float[] us;
    private final float[] vs;
    private final int[] faceVertexCounts;
    private final int vertexCount;

    private PolyMeshModel owner;
    private String boneName;
    private boolean translucent;

    public PolyMesh(JsonObject meshObj, float texWidth, float texHeight,
                    float pivotX, float pivotY, float pivotZ) {
        boolean normalizedUvs = meshObj.has(PolyMeshTag.NORMALIZED_UVS) && meshObj.get(PolyMeshTag.NORMALIZED_UVS).getAsBoolean();
        float[][] positions = parse2DArray(meshObj.getAsJsonArray(PolyMeshTag.POSITIONS), 3);
        // 强制平面着色，normals 仍按格式解析以保持输入校验一致
        parse2DArray(meshObj.getAsJsonArray(PolyMeshTag.NORMALS), 3);
        float[][] uvs = parse2DArray(meshObj.getAsJsonArray(PolyMeshTag.UVS), 2);
        int[][][] polys = parse3DArray(meshObj.getAsJsonArray(PolyMeshTag.POLYS));

        float[][] converted = new float[positions.length][3];
        for (int i = 0; i < positions.length; i++) {
            float[] pos = positions[i];
            converted[i][0] = (pos[0] - pivotX) / 16.0F;
            converted[i][1] = (pivotY - pos[1]) / 16.0F;
            converted[i][2] = (pos[2] - pivotZ) / 16.0F;
        }

        int validFaces = 0;
        for (int[][] poly : polys) {
            if (poly.length < 3) continue;
            validFaces++;
        }

        double centerX = 0.0D, centerY = 0.0D, centerZ = 0.0D;
        int referencedVertices = 0;
        for (int[][] poly : polys) {
            if (poly.length < 3) continue;
            validatePoly(poly, positions.length, uvs.length);
            for (int[] vi : poly) {
                float[] p = converted[vi[0]];
                centerX += p[0];
                centerY += p[1];
                centerZ += p[2];
                referencedVertices++;
            }
        }
        if (referencedVertices > 0) {
            centerX /= referencedVertices;
            centerY /= referencedVertices;
            centerZ /= referencedVertices;
        }

        // 按多面体外向 / 内向多数决决定是否需要反转绕序：默认保持 CGC 约定的输入绕序，
        // 仅在多数面明显朝内时整体反转（与上游 flipFlat 阈值一致）。
        int outward = 0, inward = 0;
        if (validFaces > 0 && referencedVertices > 0) {
            float[] normal = new float[3];
            for (int[][] poly : polys) {
                if (poly.length < 3) continue;
                computeFaceNormal(converted, poly, false, normal);
                if (normal[0] == 0.0F && normal[1] == 0.0F && normal[2] == 0.0F) continue;
                double faceX = 0.0D, faceY = 0.0D, faceZ = 0.0D;
                for (int[] vi : poly) {
                    float[] p = converted[vi[0]];
                    faceX += p[0];
                    faceY += p[1];
                    faceZ += p[2];
                }
                int count = poly.length;
                faceX /= count;
                faceY /= count;
                faceZ /= count;
                double dot = normal[0] * (faceX - centerX)
                        + normal[1] * (faceY - centerY)
                        + normal[2] * (faceZ - centerZ);
                if (dot > 0.0D) outward++;
                else if (dot < 0.0D) inward++;
            }
        }
        boolean reverse = inward > outward * 1.5D;

        int totalVerts = 0;
        for (int[][] poly : polys) {
            if (poly.length < 3) continue;
            totalVerts += (poly.length == 3) ? 4 : poly.length;
        }
        this.vertexCount = totalVerts;
        this.xs = new float[totalVerts];
        this.ys = new float[totalVerts];
        this.zs = new float[totalVerts];
        this.normalsX = new float[totalVerts];
        this.normalsY = new float[totalVerts];
        this.normalsZ = new float[totalVerts];
        this.us = new float[totalVerts];
        this.vs = new float[totalVerts];
        this.faceVertexCounts = new int[validFaces];

        int vertexIndex = 0;
        int faceIndex = 0;
        float[] normal = new float[3];
        for (int[][] poly : polys) {
            if (poly.length < 3) continue;
            computeFaceNormal(converted, poly, reverse, normal);
            int drawCount = (poly.length == 3) ? 4 : poly.length;
            this.faceVertexCounts[faceIndex++] = drawCount;
            for (int i = 0; i < drawCount; i++) {
                int srcIdx = (poly.length == 3 && i == 3) ? 2 : i;
                int orderedIdx = reverse ? (poly.length - 1 - srcIdx) : srcIdx;
                int[] vi = poly[orderedIdx];
                float[] pos = converted[vi[0]];
                float[] uv = uvs[vi[2]];
                this.xs[vertexIndex] = pos[0];
                this.ys[vertexIndex] = pos[1];
                this.zs[vertexIndex] = pos[2];
                this.normalsX[vertexIndex] = normal[0];
                this.normalsY[vertexIndex] = normal[1];
                this.normalsZ[vertexIndex] = normal[2];
                this.us[vertexIndex] = normalizedUvs ? uv[0] : uv[0] / texWidth;
                float v = normalizedUvs ? uv[1] : uv[1] / texHeight;
                this.vs[vertexIndex] = 1.0F - v;
                vertexIndex++;
            }
        }
    }

    @NeedHumanReview
    @PureAiGenerated
    private static void validatePoly(int[][] poly, int positionCount, int uvCount) {
        for (int[] vi : poly) {
            if (vi[0] < 0 || vi[0] >= positionCount) {
                throw new IllegalArgumentException("poly_mesh position index out of range: " + vi[0]);
            }
            if (vi[2] < 0 || vi[2] >= uvCount) {
                throw new IllegalArgumentException("poly_mesh uv index out of range: " + vi[2]);
            }
        }
    }

    @NeedHumanReview
    @PureAiGenerated
    private static void computeFaceNormal(float[][] converted, int[][] poly, boolean reverse, float[] out) {
        int count = poly.length;
        int i0 = reverse ? count - 1 : 0;
        int i1 = reverse ? count - 2 : 1;
        int i2 = reverse ? count - 3 : 2;
        float[] a = converted[poly[i0][0]];
        float[] b = converted[poly[i1][0]];
        float[] c = converted[poly[i2][0]];
        float ux = b[0] - a[0], uy = b[1] - a[1], uz = b[2] - a[2];
        float vx = c[0] - a[0], vy = c[1] - a[1], vz = c[2] - a[2];
        float nx = uy * vz - uz * vy;
        float ny = uz * vx - ux * vz;
        float nz = ux * vy - uy * vx;
        float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len > 1e-6F) {
            out[0] = nx / len;
            out[1] = ny / len;
            out[2] = nz / len;
        } else {
            out[0] = 0.0F;
            out[1] = 0.0F;
            out[2] = 0.0F;
        }
    }

    @NeedHumanReview
    @PureAiGenerated
    void attachTo(PolyMeshModel owner, String boneName) {
        this.owner = owner;
        this.boneName = boneName;
    }

    @NeedHumanReview
    @PureAiGenerated
    void setTranslucent(boolean translucent) {
        this.translucent = translucent;
    }

    @NeedHumanReview
    @PureAiGenerated
    public boolean isTranslucent() {
        return this.translucent;
    }

    @NeedHumanReview
    @PureAiGenerated
    public int getVertexCount() {
        return this.vertexCount;
    }

    @Override
    @NeedHumanReview
    @PureAiGenerated
    public void compile(PoseStack.Pose pose, VertexConsumer consumer,
                        int light, int overlay,
                        float red, float green, float blue, float alpha) {
        if (this.vertexCount == 0) return;
        if (this.owner != null && this.owner.isHiddenForNormalPass(this.boneName)) return;
        if (this.translucent && MeshRenderContext.suppressesTranslucent()) return;
        emit(pose, consumer, light, overlay, red, green, blue, alpha, false);
    }

    /**
     * F09 半透明分层：仅写入半透明骨骼网格，由模型级半透明 pass 在 translucent 缓冲中调用。
     * 隐藏组 / 排除 / 可见性由调用方 {@code PolyMeshModel} 在遍历时判定。
     */
    @NeedHumanReview
    @PureAiGenerated
    public void compileTranslucent(PoseStack.Pose pose, VertexConsumer consumer,
                                   int light, int overlay,
                                   float red, float green, float blue, float alpha) {
        if (this.vertexCount == 0 || !this.translucent) return;
        emit(pose, consumer, light, overlay, red, green, blue, alpha, false);
    }

    /**
     * 忽略隐藏组 / 排除 / 半透明分层，供子树与瞄具模板渲染直接写入顶点。
     */
    @NeedHumanReview
    @PureAiGenerated
    public void compileAlways(PoseStack.Pose pose, VertexConsumer consumer,
                              int light, int overlay,
                              float red, float green, float blue, float alpha) {
        if (this.vertexCount == 0) return;
        emit(pose, consumer, light, overlay, red, green, blue, alpha, false);
    }

    /**
     * 双面写入（每个面正反各写一次），供需要复用的延迟渲染路径使用。
     */
    @NeedHumanReview
    @PureAiGenerated
    public void compileDoubleSided(PoseStack.Pose pose, VertexConsumer consumer,
                                   int light, int overlay,
                                   float red, float green, float blue, float alpha) {
        if (this.vertexCount == 0) return;
        emit(pose, consumer, light, overlay, red, green, blue, alpha, true);
    }

    @NeedHumanReview
    @PureAiGenerated
    private void emit(PoseStack.Pose pose, VertexConsumer consumer,
                      int light, int overlay,
                      float red, float green, float blue, float alpha,
                      boolean doubleSided) {
        if (MeshClientConfig.skipMeshInThisShadowPass()) return;
        MeshRenderStats.addCpuVertices(MeshRenderStats.pass(),
                doubleSided ? this.vertexCount * 2 : this.vertexCount);
        Matrix4f positionMatrix = pose.pose();
        Matrix3f normalMatrix = pose.normal();
        int offset = 0;
        for (int faceLength : this.faceVertexCounts) {
            if (!doubleSided) {
                for (int i = 0; i < faceLength; i++) {
                    emitVertex(positionMatrix, normalMatrix, consumer, offset + i, light, overlay,
                            red, green, blue, alpha);
                }
            } else {
                for (int i = 0; i < faceLength; i++) {
                    emitVertex(positionMatrix, normalMatrix, consumer, offset + i, light, overlay,
                            red, green, blue, alpha);
                }
                for (int i = faceLength - 1; i >= 0; i--) {
                    emitVertex(positionMatrix, normalMatrix, consumer, offset + i, light, overlay,
                            red, green, blue, alpha);
                }
            }
            offset += faceLength;
        }
    }

    @NeedHumanReview
    @PureAiGenerated
    private void emitVertex(Matrix4f positionMatrix, Matrix3f normalMatrix, VertexConsumer consumer,
                            int index, int light, int overlay,
                            float red, float green, float blue, float alpha) {
        Vector3f normal = new Vector3f(this.normalsX[index], this.normalsY[index], this.normalsZ[index]);
        normal.mul(normalMatrix);
        Vector4f position = new Vector4f(this.xs[index], this.ys[index], this.zs[index], 1.0F);
        position.mul(positionMatrix);
        consumer.vertex(position.x(), position.y(), position.z(),
                red, green, blue, alpha,
                this.us[index], this.vs[index], overlay, light,
                normal.x(), normal.y(), normal.z());
    }

    /**
     * 把应用矩阵后的顶点范围写入 bounds（像素单位，与 CGC 方块包围范围一致）。
     *
     * @param bounds {minX, minY, minZ, maxX, maxY, maxZ}
     */
    @NeedHumanReview
    @PureAiGenerated
    public void expandBounds(Matrix4f matrix, float[] bounds) {
        Vector3f transformed = new Vector3f();
        for (int i = 0; i < this.vertexCount; i++) {
            matrix.transformPosition(this.xs[i], this.ys[i], this.zs[i], transformed);
            float x = transformed.x * 16.0F;
            float y = transformed.y * 16.0F;
            float z = transformed.z * 16.0F;
            if (x < bounds[0]) bounds[0] = x;
            if (y < bounds[1]) bounds[1] = y;
            if (z < bounds[2]) bounds[2] = z;
            if (x > bounds[3]) bounds[3] = x;
            if (y > bounds[4]) bounds[4] = y;
            if (z > bounds[5]) bounds[5] = z;
        }
    }

    @NeedHumanReview
    @PureAiGenerated
    private static float[][] parse2DArray(JsonArray array, int dim) {
        if (array == null) return new float[0][dim];
        float[][] result = new float[array.size()][dim];
        for (int i = 0; i < array.size(); i++) {
            JsonArray sub = array.get(i).getAsJsonArray();
            for (int j = 0; j < Math.min(dim, sub.size()); j++) {
                result[i][j] = sub.get(j).getAsFloat();
            }
        }
        return result;
    }

    @NeedHumanReview
    @PureAiGenerated
    private static int[][][] parse3DArray(JsonArray array) {
        if (array == null) return new int[0][0][0];
        int[][][] result = new int[array.size()][][];
        for (int i = 0; i < array.size(); i++) {
            JsonElement element = array.get(i);
            JsonArray face = element.getAsJsonArray();
            result[i] = new int[face.size()][3];
            for (int j = 0; j < face.size(); j++) {
                JsonArray vertexData = face.get(j).getAsJsonArray();
                result[i][j][0] = vertexData.get(0).getAsInt();
                result[i][j][1] = vertexData.get(1).getAsInt();
                result[i][j][2] = vertexData.get(2).getAsInt();
            }
        }
        return result;
    }
}
