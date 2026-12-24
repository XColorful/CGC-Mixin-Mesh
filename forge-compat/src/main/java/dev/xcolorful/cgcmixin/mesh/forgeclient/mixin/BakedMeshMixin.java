package dev.xcolorful.cgcmixin.mesh.forgeclient.mixin;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.xcolorful.cgcmixin.mesh.client.util.MeshRenderStats;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.NeedHumanReview;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.PureAiGenerated;
import dev.xcolorful.customgun.client.model.bake.BakedMesh;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Consumer;

/**
 * F14 渲染统计：在 CGC 静态烘焙实际发射顶点期间追踪是否包含 {@code poly_mesh}，
 * 烘焙结束后把对应的 {@link BakedMesh} 登记到 {@link MeshRenderStats}，
 * 供 {@code StaticBake.drawMesh} 统计含网格的 VBO 绘制次数。
 */
@NeedHumanReview
@PureAiGenerated
@Mixin(value = BakedMesh.class, remap = false)
public abstract class BakedMeshMixin {

    private static final String BAKE_DESCRIPTOR =
            "bake(Lcom/mojang/blaze3d/vertex/VertexFormat$Mode;Lcom/mojang/blaze3d/vertex/VertexFormat;IZLjava/util/function/Consumer;)Ldev/xcolorful/customgun/client/model/bake/BakedMesh;";

    @NeedHumanReview
    @PureAiGenerated
    @Inject(method = BAKE_DESCRIPTOR, at = @At("HEAD"))
    private static void cgcmmesh$beginBake(VertexFormat.Mode mode,
                                           VertexFormat format,
                                           int light,
                                           boolean keepLightCopy,
                                           Consumer<VertexConsumer> emitter,
                                           CallbackInfo ci) {
        MeshRenderStats.enterBake();
    }

    @NeedHumanReview
    @PureAiGenerated
    @Inject(method = BAKE_DESCRIPTOR, at = @At("RETURN"))
    private static void cgcmmesh$endBake(VertexFormat.Mode mode,
                                         VertexFormat format,
                                         int light,
                                         boolean keepLightCopy,
                                         Consumer<VertexConsumer> emitter,
                                         CallbackInfoReturnable<BakedMesh> cir) {
        MeshRenderStats.exitBake(cir.getReturnValue());
    }
}
