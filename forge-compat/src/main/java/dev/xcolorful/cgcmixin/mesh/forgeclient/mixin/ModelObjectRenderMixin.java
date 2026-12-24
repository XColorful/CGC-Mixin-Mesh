package dev.xcolorful.cgcmixin.mesh.forgeclient.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.xcolorful.cgcmixin.mesh.client.model.mesh.MeshRenderContext;
import dev.xcolorful.cgcmixin.mesh.client.model.mesh.MeshRenderTypeTextures;
import dev.xcolorful.cgcmixin.mesh.client.model.mesh.TranslucentMeshSupport;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.NeedHumanReview;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.PureAiGenerated;
import dev.xcolorful.customgun.client.model.ModelObject;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * F09：在 CGC 模型渲染路径前后衔接半透明网格分层。
 *
 * <ul>
 *     <li>渲染期间若当前 RenderType 可解析贴图，抑制普通编译路径发射半透明骨骼网格</li>
 *     <li>渲染结束时在同一模型姿态下把半透明网格写入 {@code entityTranslucentCull} 缓冲并按场景刷写
 *         （第一人称 / 光影立即刷写，世界原版缓冲源延迟到 {@code AFTER_ENTITIES} 批量刷写）</li>
 *     <li>RenderType 贴图无法解析时不抑制，半透明网格保持原有普通管线行为</li>
 * </ul>
 */
@NeedHumanReview
@PureAiGenerated
@Mixin(value = ModelObject.class, remap = false)
public abstract class ModelObjectRenderMixin {

    @NeedHumanReview
    @PureAiGenerated
    @Inject(method = "render", at = @At("HEAD"))
    private void cgcmmesh$beginTranslucentContext(PoseStack matrixStack,
                                                  ItemDisplayContext transformType,
                                                  RenderType renderType,
                                                  int light, int overlay,
                                                  float red, float green, float blue, float alpha,
                                                  CallbackInfo ci) {
        MeshRenderContext.enter(MeshRenderTypeTextures.textureOf(renderType) != null);
    }

    @NeedHumanReview
    @PureAiGenerated
    @Inject(method = "render", at = @At("RETURN"))
    private void cgcmmesh$renderTranslucentLayer(PoseStack matrixStack,
                                                 ItemDisplayContext transformType,
                                                 RenderType renderType,
                                                 int light, int overlay,
                                                 float red, float green, float blue, float alpha,
                                                 CallbackInfo ci) {
        ResourceLocation texture = MeshRenderTypeTextures.textureOf(renderType);
        MeshRenderContext.exit();
        TranslucentMeshSupport.renderModelTranslucent((ModelObject) (Object) this,
                matrixStack, texture, transformType, light, overlay,
                red, green, blue, alpha);
    }
}
