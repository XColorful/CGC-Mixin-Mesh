package dev.xcolorful.cgcmixin.mesh.client.model.mesh;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.NeedHumanReview;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.PureAiGenerated;
import dev.xcolorful.customgun.client.compat.iris.IrisCompat;
import dev.xcolorful.customgun.client.model.AttachmentModelObject;
import dev.xcolorful.customgun.client.model.ModelObject;
import dev.xcolorful.customgun.client.model.bedrock.BedrockPart;
import dev.xcolorful.customgun.client.util.ClientRenderHelper;
import dev.xcolorful.customgun.client.util.ClientRenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * F09：半透明网格分层渲染的公共入口。
 *
 * <ul>
 *     <li>模型正常渲染（{@code ModelObject.render}）结束时，把半透明骨骼网格写入
 *         {@code entityTranslucentCull} 缓冲并刷写；世界渲染场景在无光影、使用原版全局缓冲源且非 GUI 时
 *         延迟到 CGC {@code RENDER_LEVEL_STAGE_EVENT} 的 {@code AFTER_ENTITIES} 阶段统一刷写，
 *         其余场景（第一人称、光影 / Iris、模板缓冲源、GUI、命令式缓冲源）立即刷写</li>
 *     <li>瞄具模板部件（{@code _AttachmentModelRender.renderModelPart}）必须在模板测试仍生效时
 *         立即刷写，单独提供模板用半透明发射入口</li>
 * </ul>
 */
@NeedHumanReview
@PureAiGenerated
public final class TranslucentMeshSupport {

    private TranslucentMeshSupport() {
    }

    @NeedHumanReview
    @PureAiGenerated
    public static void renderModelTranslucent(ModelObject model,
                                              PoseStack poseStack,
                                              @Nullable ResourceLocation textureLocation,
                                              @Nullable ItemDisplayContext transformType,
                                              int light, int overlay,
                                              float red, float green, float blue, float alpha) {
        if (model == null || textureLocation == null) return;
        if (ClientRenderHelper.FirstPersonArmHelper.getFirstPersonArmCollector() == null) return;
        PolyMeshModel meshModel = MeshAttachmentSupport.getPolyMeshModel(model);
        if (meshModel == null || !meshModel.hasTranslucentMeshes()) return;

        MultiBufferSource.BufferSource bufferSource = ClientRenderHelper.GL.getModelBufferSource();
        RenderType translucentType = ClientRenderUtils.RenderType_.entityTranslucentCull(textureLocation);
        VertexConsumer consumer = bufferSource.getBuffer(translucentType);
        meshModel.renderModelTranslucent(model.getShouldRender(), poseStack, consumer, light, overlay,
                red, green, blue, alpha);

        if (canDeferFlush(transformType, bufferSource)) {
            MeshTranslucentBatch.markPending(textureLocation);
            return;
        }
        flushImmediate(bufferSource, translucentType);
    }

    @NeedHumanReview
    @PureAiGenerated
    public static void renderModelPartStencilTranslucent(AttachmentModelObject attachment,
                                                         PoseStack poseStack,
                                                         @Nullable List<BedrockPart> path,
                                                         @Nullable ResourceLocation textureLocation,
                                                         int light, int overlay) {
        if (attachment == null || path == null || path.isEmpty() || textureLocation == null) return;
        if (ClientRenderHelper.FirstPersonArmHelper.getFirstPersonArmCollector() == null) return;
        PolyMeshModel meshModel = MeshAttachmentSupport.getAttachmentPolyMeshModel(attachment);
        if (meshModel == null || !meshModel.hasTranslucentMeshes()) return;
        BedrockPart leaf = path.get(path.size() - 1);
        if (leaf == null || leaf.name == null || !meshModel.hasMeshInSubtree(leaf.name)) return;

        MultiBufferSource.BufferSource bufferSource = ClientRenderHelper.GL.getModelBufferSource();
        RenderType translucentType = ClientRenderUtils.RenderType_.entityTranslucentCull(textureLocation);
        VertexConsumer consumer = bufferSource.getBuffer(translucentType);

        poseStack.pushPose();
        try {
            for (int i = 0; i < path.size() - 1; i++) {
                path.get(i).translate_rotate_scale(poseStack);
            }
            meshModel.renderSubtreeForStencilTranslucent(leaf.name, poseStack, consumer,
                    light, overlay, 1.0F, 1.0F, 1.0F, 1.0F);
        } finally {
            poseStack.popPose();
        }
        // 模板测试仍生效：不能延迟到帧末，必须立即刷写
        flushImmediate(bufferSource, translucentType);
    }

    @NeedHumanReview
    @PureAiGenerated
    private static boolean canDeferFlush(@Nullable ItemDisplayContext transformType,
                                         MultiBufferSource.BufferSource bufferSource) {
        if (transformType == null || transformType.firstPerson()) return false;
        if (transformType == ItemDisplayContext.GUI) return false;
        try {
            if (IrisCompat.isUsingRenderPack()) return false;
        } catch (Throwable t) {
            return false;
        }
        return bufferSource == Minecraft.getInstance().renderBuffers().bufferSource();
    }

    /**
     * 立即刷写半透明缓冲：复用 CGC 的 Iris / Oculus 兼容刷写，未接管时只刷写 translucent RenderType。
     */
    @NeedHumanReview
    @PureAiGenerated
    public static void flushImmediate(MultiBufferSource.BufferSource bufferSource, RenderType renderType) {
        if (!IrisCompat.endBatch(bufferSource)) {
            bufferSource.endBatch(renderType);
        }
    }
}
