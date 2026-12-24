package dev.xcolorful.cgcmixin.mesh.client.model.mesh;

import com.google.gson.JsonObject;
import dev.xcolorful.cgcmixin.mesh.CgcmMesh;
import dev.xcolorful.cgcmixin.mesh.client.resource.mesh.GeoMeshResource;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.NeedHumanReview;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.PureAiGenerated;
import dev.xcolorful.customgun.client.model.AttachmentModelObject;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 配件模型的 {@code poly_mesh} 载入：在 CGC 创建 {@link AttachmentModelObject} 之后，
 * 把原始模型 JSON 中的网格挂到对应 {@code BedrockPart.cubes}。
 *
 * <p>挂接只追加几何，不替换模型对象，因此 CGC 解析的瞄具路径（scope body / ocular ring / division）、
 * enableScope / enableSight 与 cube 几何均保持原样；无网格或解析失败时保持 cube-only 模型。</p>
 */
@NeedHumanReview
@PureAiGenerated
public final class MeshAttachmentSupport {

    /**
     * 记录配件模型对象到网格模型的对应关系，供瞄具模板渲染查询；使用弱引用键避免旧模型常驻。
     */
    private static final Map<AttachmentModelObject, PolyMeshModel> ATTACHMENT_POLY_MESH_MODELS =
            Collections.synchronizedMap(new WeakHashMap<>());

    private MeshAttachmentSupport() {
    }

    @NeedHumanReview
    @PureAiGenerated
    public static boolean attachPolyMesh(AttachmentModelObject model, ResourceLocation modelLocation) {
        if (model == null || modelLocation == null) return false;
        if (!GeoMeshResource.containsPolyMesh(modelLocation)) return false;
        JsonObject rawJson = GeoMeshResource.loadRaw(modelLocation);
        if (rawJson == null) return false;
        try {
            PolyMeshModel polyMeshModel = new PolyMeshModel(rawJson);
            if (!polyMeshModel.hasAnyMesh()) return false;
            polyMeshModel.attach(model.getShouldRender());
            ATTACHMENT_POLY_MESH_MODELS.put(model, polyMeshModel);
            CgcmMesh.LOGGER.info("[cgcmmesh] Loaded poly_mesh attachment model '{}'", modelLocation);
            return true;
        } catch (Exception e) {
            CgcmMesh.LOGGER.error("[cgcmmesh] Failed to load poly_mesh from '{}', keeping cube geometry only",
                    modelLocation, e);
            return false;
        }
    }

    @NeedHumanReview
    @PureAiGenerated
    public static @Nullable PolyMeshModel getAttachmentPolyMeshModel(AttachmentModelObject model) {
        if (model == null) return null;
        return ATTACHMENT_POLY_MESH_MODELS.get(model);
    }
}
