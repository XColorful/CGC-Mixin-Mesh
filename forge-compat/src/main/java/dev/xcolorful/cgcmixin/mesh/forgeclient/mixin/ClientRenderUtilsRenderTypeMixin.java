package dev.xcolorful.cgcmixin.mesh.forgeclient.mixin;

import dev.xcolorful.cgcmixin.mesh.client.model.mesh.MeshRenderTypeTextures;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.NeedHumanReview;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.PureAiGenerated;
import dev.xcolorful.customgun.client.util.ClientRenderUtils;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * F09：拦截 CGC {@code ClientRenderUtils.RenderType_} 的模型 RenderType 工厂，
 * 记录 RenderType 实例对应贴图，供半透明分层构造 {@code entityTranslucentCull}。
 */
@NeedHumanReview
@PureAiGenerated
@Mixin(value = ClientRenderUtils.RenderType_.class, remap = false)
public abstract class ClientRenderUtilsRenderTypeMixin {

    @NeedHumanReview
    @PureAiGenerated
    @Inject(method = "entityCutout", at = @At("RETURN"))
    private static void cgcmmesh$recordEntityCutout(ResourceLocation textureLocation,
                                                    CallbackInfoReturnable<RenderType> cir) {
        MeshRenderTypeTextures.record(cir.getReturnValue(), textureLocation);
    }

    @NeedHumanReview
    @PureAiGenerated
    @Inject(method = "entitySolid", at = @At("RETURN"))
    private static void cgcmmesh$recordEntitySolid(ResourceLocation textureLocation,
                                                   CallbackInfoReturnable<RenderType> cir) {
        MeshRenderTypeTextures.record(cir.getReturnValue(), textureLocation);
    }

    @NeedHumanReview
    @PureAiGenerated
    @Inject(method = "entityTranslucent", at = @At("RETURN"))
    private static void cgcmmesh$recordEntityTranslucent(ResourceLocation textureLocation,
                                                         CallbackInfoReturnable<RenderType> cir) {
        MeshRenderTypeTextures.record(cir.getReturnValue(), textureLocation);
    }

    @NeedHumanReview
    @PureAiGenerated
    @Inject(method = "entityTranslucentCull", at = @At("RETURN"))
    private static void cgcmmesh$recordEntityTranslucentCull(ResourceLocation textureLocation,
                                                             CallbackInfoReturnable<RenderType> cir) {
        MeshRenderTypeTextures.record(cir.getReturnValue(), textureLocation);
    }

    @NeedHumanReview
    @PureAiGenerated
    @Inject(method = "itemEntityTranslucentCull", at = @At("RETURN"))
    private static void cgcmmesh$recordItemEntityTranslucentCull(ResourceLocation textureLocation,
                                                                 CallbackInfoReturnable<RenderType> cir) {
        MeshRenderTypeTextures.record(cir.getReturnValue(), textureLocation);
    }

    @NeedHumanReview
    @PureAiGenerated
    @Inject(method = "energySwirl", at = @At("RETURN"))
    private static void cgcmmesh$recordEnergySwirl(ResourceLocation textureLocation,
                                                   float offsetX, float offsetY,
                                                   CallbackInfoReturnable<RenderType> cir) {
        MeshRenderTypeTextures.record(cir.getReturnValue(), textureLocation);
    }
}
