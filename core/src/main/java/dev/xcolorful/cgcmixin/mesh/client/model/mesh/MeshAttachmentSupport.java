package dev.xcolorful.cgcmixin.mesh.client.model.mesh;

import com.google.gson.JsonObject;
import dev.xcolorful.cgcmixin.mesh.CgcmMesh;
import dev.xcolorful.cgcmixin.mesh.client.resource.mesh.GeoMeshResource;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.NeedHumanReview;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.PureAiGenerated;
import dev.xcolorful.customgun.client.model.AttachmentModelObject;
import dev.xcolorful.customgun.client.model.ModelObject;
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
    private static final Map<ModelObject, PolyMeshModel> POLY_MESH_MODELS =
            Collections.synchronizedMap(new WeakHashMap<>());

    private MeshAttachmentSupport() {
    }

    /**
     * 把枪械等自建模型对象的网格模型登记到统一弱引用表，供附加弹匣与半透明网格分层渲染查询。
     */
    @NeedHumanReview
    @PureAiGenerated
    public static void registerPolyMesh(@Nullable ModelObject model, @Nullable PolyMeshModel polyMeshModel) {
        if (model == null || polyMeshModel == null) return;
        POLY_MESH_MODELS.put(model, polyMeshModel);
    }

    @NeedHumanReview
    @PureAiGenerated
    public static @Nullable PolyMeshModel getPolyMeshModel(@Nullable ModelObject model) {
        if (model == null) return null;
        return POLY_MESH_MODELS.get(model);
    }

    @NeedHumanReview
    @PureAiGenerated
    public static boolean attachPolyMesh(@Nullable AttachmentModelObject model,
                                         @Nullable ResourceLocation modelLocation) {
        if (model == null) return false;
        PolyMeshModel polyMeshModel = loadAndAttach(model, modelLocation, "attachment model");
        if (polyMeshModel == null) return false;
        POLY_MESH_MODELS.put(model, polyMeshModel);
        return true;
    }

    /**
     * 为弹药物品、弹药实体、药壳等 CGC {@link ModelObject} 模型追加 {@code poly_mesh} 几何；
     * 不替换模型对象，无网格或解析失败时保持 cube-only 模型。
     */
    @NeedHumanReview
    @PureAiGenerated
    public static boolean attachPolyMesh(@Nullable ModelObject model,
                                         @Nullable ResourceLocation modelLocation,
                                         String modelKind) {
        PolyMeshModel polyMeshModel = loadAndAttach(model, modelLocation, modelKind);
        if (polyMeshModel == null) return false;
        POLY_MESH_MODELS.put(model, polyMeshModel);
        return true;
    }

    @NeedHumanReview
    @PureAiGenerated
    private static @Nullable PolyMeshModel loadAndAttach(@Nullable ModelObject model,
                                                         @Nullable ResourceLocation modelLocation,
                                                         String modelKind) {
        if (model == null || modelLocation == null) return null;
        if (!GeoMeshResource.containsPolyMesh(modelLocation)) return null;
        @Nullable JsonObject rawJson = GeoMeshResource.loadRaw(modelLocation);
        if (rawJson == null) return null;
        try {
            PolyMeshModel polyMeshModel = new PolyMeshModel(rawJson);
            if (!polyMeshModel.hasAnyMesh()) return null;
            polyMeshModel.attach(model.getShouldRender());
            CgcmMesh.LOGGER.info("[cgcmmesh] Loaded poly_mesh {} '{}'", modelKind, modelLocation);
            return polyMeshModel;
        } catch (Exception e) {
            CgcmMesh.LOGGER.error("[cgcmmesh] Failed to load poly_mesh from '{}', keeping cube geometry only",
                    modelLocation, e);
            return null;
        }
    }

    @NeedHumanReview
    @PureAiGenerated
    public static @Nullable PolyMeshModel getAttachmentPolyMeshModel(@Nullable AttachmentModelObject model) {
        return getPolyMeshModel(model);
    }
}
