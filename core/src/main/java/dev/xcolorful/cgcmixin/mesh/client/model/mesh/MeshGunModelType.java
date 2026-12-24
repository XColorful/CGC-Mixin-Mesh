package dev.xcolorful.cgcmixin.mesh.client.model.mesh;

import dev.xcolorful.cgcmixin.mesh.CgcmMesh;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.NeedHumanReview;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.PureAiGenerated;
import dev.xcolorful.customgun.client.api.model.gun.GunModelType;
import dev.xcolorful.customgun.client.api.model.gun.IGunModelType;
import dev.xcolorful.customgun.client.model.GunModelObject;
import dev.xcolorful.customgun.client.resource.assets.model.BedrockModel;
import org.jetbrains.annotations.Nullable;

/**
 * CGC 枪械模型类型 {@code mesh}，对应 display JSON 的 {@code "model_type": "mesh"} / {@code "gun_model_type": "mesh"}。
 */
@NeedHumanReview
@PureAiGenerated
public final class MeshGunModelType implements IGunModelType {

    public static final String TYPE_NAME = "mesh";
    public static final MeshGunModelType INSTANCE = new MeshGunModelType();

    private MeshGunModelType() {
    }

    @Override
    public String getTagName() {
        return TYPE_NAME;
    }

    @Override
    public String getCategoryName() {
        return TYPE_NAME;
    }

    @Override
    public @Nullable GunModelObject create(BedrockModel pojo) {
        return MeshGunModelObject.fromPojo(pojo);
    }

    public static void register() {
        GunModelType.registerGunModelType(INSTANCE);
        CgcmMesh.LOGGER.info("[cgcmmesh] Registered gun model type '{}'", TYPE_NAME);
    }
}
