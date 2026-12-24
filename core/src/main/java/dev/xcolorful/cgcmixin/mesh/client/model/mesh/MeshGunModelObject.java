package dev.xcolorful.cgcmixin.mesh.client.model.mesh;

import com.google.gson.JsonObject;
import dev.xcolorful.cgcmixin.mesh.CgcmMesh;
import dev.xcolorful.cgcmixin.mesh.client.resource.mesh.GeoMeshResource;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.NeedHumanReview;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.PureAiGenerated;
import dev.xcolorful.customgun.client.model.GunModelObject;
import dev.xcolorful.customgun.client.resource.assets.model.BedrockModel;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * 支持 {@code poly_mesh} 的枪械模型：在 CGC 正常创建 {@link GunModelObject} 之后，
 * 把原始模型 JSON 中的网格挂到对应的 {@code BedrockPart}，cube 几何与动画 / 配件 / 定位组流程保持原样。
 */
@NeedHumanReview
@PureAiGenerated
public class MeshGunModelObject extends GunModelObject {

    private @Nullable PolyMeshModel polyMeshModel;

    protected MeshGunModelObject(@NotNull BedrockModel pojo) {
        super(pojo);
    }

    @NeedHumanReview
    @PureAiGenerated
    public static @Nullable MeshGunModelObject fromPojo(BedrockModel pojo) {
        if (pojo == null) return null;
        MeshGunModelObject instance = new MeshGunModelObject(pojo);
        if (!instance.isPojoValid()) return null;
        return instance;
    }

    @Override
    @NeedHumanReview
    @PureAiGenerated
    public boolean resetCache() {
        if (!super.resetCache()) return false;
        this.polyMeshModel = loadPolyMesh();
        return true;
    }

    @NeedHumanReview
    @PureAiGenerated
    private @Nullable PolyMeshModel loadPolyMesh() {
        ResourceLocation modelLocation = GeoMeshResource.findModelLocation(this.getPojo());
        if (modelLocation == null) {
            CgcmMesh.LOGGER.warn("[cgcmmesh] MeshGunModelObject could not locate model resource, poly_mesh skipped");
            return null;
        }
        JsonObject rawJson = GeoMeshResource.loadRaw(modelLocation);
        if (rawJson == null) return null;
        try {
            PolyMeshModel model = new PolyMeshModel(rawJson);
            if (!model.hasAnyMesh()) return null;
            model.attach(this.getShouldRender());
            MeshAttachmentSupport.registerPolyMesh(this, model);
            CgcmMesh.LOGGER.info("[cgcmmesh] Loaded poly_mesh gun model '{}'", modelLocation);
            return model;
        } catch (Exception e) {
            CgcmMesh.LOGGER.error("[cgcmmesh] Failed to load poly_mesh from '{}', keeping cube geometry only",
                    modelLocation, e);
            return null;
        }
    }

    @NeedHumanReview
    @PureAiGenerated
    public boolean hasMeshData() {
        return this.polyMeshModel != null && this.polyMeshModel.hasAnyMesh();
    }

    @NeedHumanReview
    @PureAiGenerated
    public @Nullable PolyMeshModel getPolyMeshModel() {
        return this.polyMeshModel;
    }
}
