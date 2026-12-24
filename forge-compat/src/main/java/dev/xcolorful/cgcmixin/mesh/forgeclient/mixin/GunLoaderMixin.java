package dev.xcolorful.cgcmixin.mesh.forgeclient.mixin;

import dev.xcolorful.cgcmixin.mesh.client.model.mesh.AdditionalMagazineMeshRenderer;
import dev.xcolorful.cgcmixin.mesh.client.model.mesh.MeshGunModelObject;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.NeedHumanReview;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.PureAiGenerated;
import dev.xcolorful.customgun.client.api.renderer.model.IModelComponentRenderer;
import dev.xcolorful.customgun.client.model.GunModelObject;
import dev.xcolorful.customgun.client.model._GunLoader;
import dev.xcolorful.customgun.client.model.bedrock.BedrockPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * F08：为 mesh 枪械模型包装 CGC 的附加弹匣功能渲染器
 * （{@code _GunLoader.renderAdditionalMagazine}）。包装后的渲染器保留原 cube 绘制、
 * 换弹动画与可见性时序，并在同一姿态下追加 {@code additional_magazine} /
 * {@code magazine} 子树的 {@code poly_mesh} 发射。
 */
@NeedHumanReview
@PureAiGenerated
@Mixin(value = _GunLoader.class, remap = false)
public abstract class GunLoaderMixin {

    @NeedHumanReview
    @PureAiGenerated
    @Inject(method = "renderAdditionalMagazine", at = @At("RETURN"), cancellable = true)
    private static void cgcmmesh$wrapAdditionalMagazineRenderer(GunModelObject gunModel,
                                                                BedrockPart bedrockPart,
                                                                CallbackInfoReturnable<IModelComponentRenderer> cir) {
        if (!(gunModel instanceof MeshGunModelObject)) return;
        IModelComponentRenderer original = cir.getReturnValue();
        if (original == null) return;
        cir.setReturnValue(new AdditionalMagazineMeshRenderer(original, gunModel, bedrockPart));
    }
}
