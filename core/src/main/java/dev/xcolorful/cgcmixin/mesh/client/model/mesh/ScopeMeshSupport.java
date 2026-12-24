package dev.xcolorful.cgcmixin.mesh.client.model.mesh;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.NeedHumanReview;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.PureAiGenerated;
import dev.xcolorful.customgun.client.compat.iris.IrisCompat;
import dev.xcolorful.customgun.client.model.AttachmentModelObject;
import dev.xcolorful.customgun.client.model.bedrock.BedrockPart;
import dev.xcolorful.customgun.client.util.ClientRenderHelper;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * CGC 瞄具模板路径（{@code _AttachmentModelRender.renderModelPart}）的 mesh 衔接：
 * 目标部件属于 ocular / ocular_ring / division 分组时，暂存普通编译路径对目标子树的网格发射，
 * 保持 CGC 原有 cube 与静态烘焙流程，再在同样 GL 模板状态下用
 * {@link PolyMeshModel#renderSubtreeForStencil} 发射网格并立即刷写缓冲。
 */
@NeedHumanReview
@PureAiGenerated
public final class ScopeMeshSupport {

    private ScopeMeshSupport() {
    }

    @NeedHumanReview
    @PureAiGenerated
    public static void beginModelPartStencil(AttachmentModelObject attachment, @Nullable List<BedrockPart> path) {
        if (ClientRenderHelper.FirstPersonArmHelper.getFirstPersonArmCollector() == null) return;
        PolyMeshModel meshModel = resolveTarget(attachment, path);
        if (meshModel == null) return;
        BedrockPart leaf = path.get(path.size() - 1);
        meshModel.suppressStencilSubtree(leaf.name);
    }

    @NeedHumanReview
    @PureAiGenerated
    public static void endModelPartStencil(AttachmentModelObject attachment,
                                           PoseStack poseStack,
                                           @Nullable List<BedrockPart> path,
                                           @Nullable RenderType renderType,
                                           int light, int overlay) {
        PolyMeshModel meshModel = resolveTarget(attachment, path);
        if (meshModel == null) return;
        try {
            if (renderType == null) return;
            if (ClientRenderHelper.FirstPersonArmHelper.getFirstPersonArmCollector() == null) return;
            BedrockPart leaf = path.get(path.size() - 1);

            MultiBufferSource.BufferSource bufferSource = ClientRenderHelper.GL.getModelBufferSource();
            VertexConsumer consumer = bufferSource.getBuffer(renderType);

            poseStack.pushPose();
            try {
                for (int i = 0; i < path.size() - 1; i++) {
                    path.get(i).translate_rotate_scale(poseStack);
                }
                meshModel.renderSubtreeForStencil(leaf.name, poseStack, consumer, light, overlay);
            } finally {
                poseStack.popPose();
            }

            if (!IrisCompat.endBatch(bufferSource)) {
                bufferSource.endBatch();
            }
        } finally {
            meshModel.clearSuppressedStencilSubtree();
        }
    }

    @NeedHumanReview
    @PureAiGenerated
    private static @Nullable PolyMeshModel resolveTarget(AttachmentModelObject attachment,
                                                         @Nullable List<BedrockPart> path) {
        if (attachment == null || path == null || path.isEmpty()) return null;
        BedrockPart leaf = path.get(path.size() - 1);
        if (leaf == null || leaf.name == null) return null;
        PolyMeshModel meshModel = MeshAttachmentSupport.getAttachmentPolyMeshModel(attachment);
        if (meshModel == null) return null;
        if (!meshModel.isScopeStencilGroupRoot(leaf.name)) return null;
        if (!meshModel.hasMeshInSubtree(leaf.name)) return null;
        return meshModel;
    }
}
