package dev.xcolorful.cgcmixin.mesh.client.model.mesh;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.NeedHumanReview;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.PureAiGenerated;
import dev.xcolorful.customgun.client.api.renderer.model.IModelComponentRenderer;
import dev.xcolorful.customgun.client.model.GunModelObject;
import dev.xcolorful.customgun.client.model.bedrock.BedrockPart;
import dev.xcolorful.customgun.core.api.resource.assets.model.bedrock.geometry.NodeName;
import net.minecraft.world.item.ItemDisplayContext;

/**
 * F08：包装 CGC {@code _GunLoader.renderAdditionalMagazine} 返回的功能渲染器。
 *
 * <p>原渲染器先绘制 {@code additional_magazine} 与 {@code magazine} 副本的 cube 几何，
 * 并在 draw 期间临时屏蔽 {@code PolyMesh} 的普通编译发射；随后由
 * {@link PolyMeshModel#renderMagazineSubtrees} 在同一姿态、同一 light / overlay 下发射
 * 对应子树的网格。可见性仍由原渲染器与 {@code ModelAdditionalMagazineListener} 决定，
 * 动画与换弹定位不受影响，cube 几何保持原样。</p>
 */
@NeedHumanReview
@PureAiGenerated
public final class AdditionalMagazineMeshRenderer implements IModelComponentRenderer {

    private final IModelComponentRenderer original;
    private final GunModelObject gunModel;
    private final BedrockPart additionalMagazine;

    public AdditionalMagazineMeshRenderer(IModelComponentRenderer original,
                                          GunModelObject gunModel,
                                          BedrockPart additionalMagazine) {
        this.original = original;
        this.gunModel = gunModel;
        this.additionalMagazine = additionalMagazine;
    }

    @Override
    @NeedHumanReview
    @PureAiGenerated
    public void render(PoseStack poseStack,
                       VertexConsumer vertexBuffer,
                       ItemDisplayContext transformType,
                       int light, int overlay) {
        PolyMeshModel meshModel = MeshAttachmentSupport.getPolyMeshModel(this.gunModel);
        if (meshModel == null || !hasMagazineMesh(meshModel)) {
            this.original.render(poseStack, vertexBuffer, transformType, light, overlay);
            return;
        }

        meshModel.beginMagazineMeshSuppression(this.additionalMagazine);
        try {
            this.original.render(poseStack, vertexBuffer, transformType, light, overlay);
        } finally {
            meshModel.endMagazineMeshSuppression();
        }
        meshModel.renderMagazineSubtrees(this.additionalMagazine,
                poseStack, vertexBuffer, light, overlay,
                1.0F, 1.0F, 1.0F, 1.0F);
    }

    @NeedHumanReview
    @PureAiGenerated
    private boolean hasMagazineMesh(PolyMeshModel meshModel) {
        return meshModel.hasMeshInSubtree(NodeName.MAG_ADDITIONAL.getName())
                || meshModel.hasMeshInSubtree(NodeName.MAG_NORMAL.getName());
    }
}
