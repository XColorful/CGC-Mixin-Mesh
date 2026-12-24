package dev.xcolorful.cgcmixin.mesh.forgeclient.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.xcolorful.cgcmixin.mesh.client.model.mesh.PolyMeshModel;
import dev.xcolorful.cgcmixin.mesh.client.model.mesh.ScopeMeshSupport;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.NeedHumanReview;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.PureAiGenerated;
import dev.xcolorful.customgun.client.model._AttachmentModelRender;
import dev.xcolorful.customgun.client.model.AttachmentModelObject;
import dev.xcolorful.customgun.client.model.bedrock.BedrockPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.ItemDisplayContext;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * 在 CGC 瞄具模板绘制 {@code renderModelPart} 的前后衔接 poly_mesh：
 * 绘制期间暂存目标子树普通路径的网格发射，返回时以相同模板状态通过
 * {@link PolyMeshModel#renderSubtreeForStencil} 发射 ocular / ocular_ring / division 网格。
 */
@NeedHumanReview
@PureAiGenerated
@Mixin(value = _AttachmentModelRender.class, remap = false)
public abstract class AttachmentModelRenderMixin {

    @NeedHumanReview
    @PureAiGenerated
    @Inject(method = "renderModelPart", at = @At("HEAD"))
    private static void cgcmmesh$beginScopeStencil(AttachmentModelObject _this,
                                                   PoseStack poseStack,
                                                   ItemDisplayContext transformType,
                                                   RenderType renderType,
                                                   int light, int overlay,
                                                   @Nullable List<BedrockPart> path,
                                                   CallbackInfo ci) {
        ScopeMeshSupport.beginModelPartStencil(_this, path);
    }

    @NeedHumanReview
    @PureAiGenerated
    @Inject(method = "renderModelPart", at = @At("RETURN"))
    private static void cgcmmesh$endScopeStencil(AttachmentModelObject _this,
                                                 PoseStack poseStack,
                                                 ItemDisplayContext transformType,
                                                 RenderType renderType,
                                                 int light, int overlay,
                                                 @Nullable List<BedrockPart> path,
                                                 CallbackInfo ci) {
        ScopeMeshSupport.endModelPartStencil(_this, poseStack, path, renderType, light, overlay);
    }
}
