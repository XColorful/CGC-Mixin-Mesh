package dev.xcolorful.cgcmixin.mesh.forgeclient.mixin;

import dev.xcolorful.cgcmixin.mesh.client.config.MeshClientConfig;
import dev.xcolorful.cgcmixin.mesh.client.util.MeshRenderStats;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.NeedHumanReview;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.PureAiGenerated;
import dev.xcolorful.customgun.client.model.bake.BakedMesh;
import dev.xcolorful.customgun.client.model.bake.StaticBake;
import net.minecraft.client.renderer.RenderType;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * F13 阴影 pass 跳过 mesh：CGC 的静态烘焙会把同一模型的 cube 与 mesh 烘进同一个 VBO，
 * 无法只丢弃 mesh 顶点。光影阴影 pass 且 {@code shaders.renderMeshShadows=false} 时关闭
 * {@link StaticBake#eligible()}，让 CGC 走即时渲染路径：即时路径里 {@code PolyMesh} 自身跳过发射，
 * cube 仍按原路径正常投射阴影。
 *
 * <p>限制：该 pass 内所有模型（含纯 cube 模型）都退回即时路径，不保留 cube-only 静态烘焙缓存；
 * 完整拆分 mesh / cube 烘焙层需修改 CGC 静态烘焙缓存结构，留待后续处理。</p>
 */
@NeedHumanReview
@PureAiGenerated
@Mixin(value = StaticBake.class, remap = false)
public abstract class StaticBakeMixin {

    @NeedHumanReview
    @PureAiGenerated
    @Inject(method = "eligible", at = @At("RETURN"), cancellable = true)
    private static void cgcmmesh$skipBakeInMeshShadowPass(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && MeshClientConfig.skipMeshInThisShadowPass()) {
            cir.setReturnValue(false);
        }
    }

    @NeedHumanReview
    @PureAiGenerated
    @Inject(method = "drawMesh", at = @At("RETURN"))
    private static void cgcmmesh$countMeshVboDraw(BakedMesh mesh,
                                                 RenderType renderType,
                                                 Matrix4f pose,
                                                 CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) {
            MeshRenderStats.onBakedMeshDrawn(mesh);
        }
    }
}
