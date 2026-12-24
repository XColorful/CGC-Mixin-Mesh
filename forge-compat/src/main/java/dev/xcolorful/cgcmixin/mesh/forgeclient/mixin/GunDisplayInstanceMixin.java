package dev.xcolorful.cgcmixin.mesh.forgeclient.mixin;

import dev.xcolorful.cgcmixin.mesh.client.model.mesh.MeshGunModelObject;
import dev.xcolorful.cgcmixin.mesh.client.resource.mesh.GeoMeshResource;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.NeedHumanReview;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.PureAiGenerated;
import dev.xcolorful.customgun.client.api.model.gun.GunModelType;
import dev.xcolorful.customgun.client.api.model.gun.IGunModelType;
import dev.xcolorful.customgun.client.api.resource.ClientResourceApi;
import dev.xcolorful.customgun.client.model.GunModelObject;
import dev.xcolorful.customgun.client.resource.assets.display.GunDisplay;
import dev.xcolorful.customgun.client.resource.assets.model.BedrockModel;
import dev.xcolorful.customgun.client.resource.instance.assets.GunDisplayInstance;
import net.minecraft.resources.ResourceLocation;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 未显式声明模型类型（或声明为默认类型）时，如果 {@code geo_models/<path>.json} / {@code cgc_models/<path>.json}
 * 含 {@code poly_mesh}，把 CGC 默认创建的 {@link GunModelObject} 替换为 {@link MeshGunModelObject}。
 *
 * <p>仅替换默认模型类型；其他 addon 注册的自定义类型、LOD 模型以及无网格 / 解析失败的情况保持原模型。</p>
 */
@NeedHumanReview
@PureAiGenerated
@Mixin(value = GunDisplayInstance.class, remap = false)
public abstract class GunDisplayInstanceMixin {

    @Shadow
    private GunModelObject gunModel;

    @NeedHumanReview
    @PureAiGenerated
    @Inject(
            method = "resetCache",
            at = @At(
                    value = "FIELD",
                    target = "Ldev/xcolorful/customgun/client/resource/instance/assets/GunDisplayInstance;gunModel:Ldev/xcolorful/customgun/client/model/GunModelObject;",
                    opcode = Opcodes.PUTFIELD,
                    shift = At.Shift.AFTER
            )
    )
    private void cgcmmesh$autoDetectPolyMesh(CallbackInfoReturnable<Boolean> cir) {
        GunDisplayInstance self = (GunDisplayInstance) (Object) this;
        GunDisplay display = self.getPojo();
        IGunModelType declaredType = display.getGunModelType();
        if (declaredType != null && declaredType != GunModelType.DEFAULT) return;
        if (this.gunModel == null || this.gunModel.getClass() != GunModelObject.class) return;

        ResourceLocation modelLocation = display.getModelLocation();
        if (modelLocation == null || !GeoMeshResource.containsPolyMesh(modelLocation)) return;

        BedrockModel bedrockModel = ClientResourceApi.getBedrockModel(modelLocation);
        if (bedrockModel == null) return;

        GunModelObject replacement = MeshGunModelObject.fromPojo(bedrockModel);
        if (replacement instanceof MeshGunModelObject meshModel && meshModel.hasMeshData()) {
            this.gunModel = replacement;
        }
    }
}
