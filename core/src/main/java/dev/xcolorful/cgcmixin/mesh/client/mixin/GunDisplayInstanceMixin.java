package dev.xcolorful.cgcmixin.mesh.client.mixin;

import dev.xcolorful.cgcmixin.mesh.client.model.mesh.MeshGunModelObject;
import dev.xcolorful.cgcmixin.mesh.client.resource.mesh.GeoMeshResource;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.NeedHumanReview;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.PureAiGenerated;
import dev.xcolorful.customgun.client.api.model.gun.GunModelType;
import dev.xcolorful.customgun.client.api.model.gun.IGunModelType;
import dev.xcolorful.customgun.client.api.resource.ClientResourceApi;
import dev.xcolorful.customgun.client.model.GunModelObject;
import dev.xcolorful.customgun.client.resource.assets.display.GunDisplay;
import dev.xcolorful.customgun.client.resource.assets.display._LodDisplay;
import dev.xcolorful.customgun.client.resource.assets.model.BedrockModel;
import dev.xcolorful.customgun.client.resource.instance.assets.GunDisplayInstance;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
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
 * <p>仅替换默认模型类型；其他 addon 注册的自定义类型、LOD 模型以及无网格 / 解析失败的情况保持原模型。
 * LOD 模型同样在 {@code gunModelLod} 赋值后按 {@code lod_display.model} 自动探测，纹理仍由 CGC 渲染端按
 * {@code lod_display.texture} 传入。</p>
 */
@NeedHumanReview
@PureAiGenerated
@Mixin(value = GunDisplayInstance.class, remap = false)
public abstract class GunDisplayInstanceMixin {

    @Shadow
    private GunModelObject gunModel;
    @Shadow
    private GunModelObject gunModelLod;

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
        if (this.gunModel == null || this.gunModel.getClass() != GunModelObject.class) return;
        GunModelObject replacement = cgcmmesh$createReplacement(display, display.getModelLocation());
        if (replacement != null) {
            this.gunModel = replacement;
        }
    }

    @NeedHumanReview
    @PureAiGenerated
    @Inject(
            method = "resetCache",
            at = @At(
                    value = "FIELD",
                    target = "Ldev/xcolorful/customgun/client/resource/instance/assets/GunDisplayInstance;gunModelLod:Ldev/xcolorful/customgun/client/model/GunModelObject;",
                    opcode = Opcodes.PUTFIELD,
                    shift = At.Shift.AFTER
            )
    )
    private void cgcmmesh$autoDetectPolyMeshLod(CallbackInfoReturnable<Boolean> cir) {
        GunDisplayInstance self = (GunDisplayInstance) (Object) this;
        GunDisplay display = self.getPojo();
        if (this.gunModelLod == null || this.gunModelLod.getClass() != GunModelObject.class) return;
        @Nullable _LodDisplay lodDisplay = display.getLodDisplay();
        if (lodDisplay == null) return;
        GunModelObject replacement = cgcmmesh$createReplacement(display, lodDisplay.getModelLocation());
        if (replacement != null) {
            this.gunModelLod = replacement;
        }
    }

    @NeedHumanReview
    @PureAiGenerated
    private @Nullable GunModelObject cgcmmesh$createReplacement(GunDisplay display,
                                                               @Nullable ResourceLocation modelLocation) {
        IGunModelType declaredType = display.getGunModelType();
        if (declaredType != null && declaredType != GunModelType.DEFAULT) return null;
        if (modelLocation == null || !GeoMeshResource.containsPolyMesh(modelLocation)) return null;

        @Nullable BedrockModel bedrockModel = ClientResourceApi.getBedrockModel(modelLocation);
        if (bedrockModel == null) return null;

        GunModelObject replacement = MeshGunModelObject.fromPojo(bedrockModel);
        if (replacement instanceof MeshGunModelObject meshModel && meshModel.hasMeshData()) {
            return replacement;
        }
        return null;
    }
}
