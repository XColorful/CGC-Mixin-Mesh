package dev.xcolorful.cgcmixin.mesh.client.model.mesh;

import dev.xcolorful.cgcmixin.mesh.core.api.annotation.NeedHumanReview;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.PureAiGenerated;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * F09：记录 CGC {@code ClientRenderUtils.RenderType_} 创建的模型 RenderType 对应贴图，
 * 供半透明分层在模型 RenderType 已确定时复用同一贴图构造 {@code entityTranslucentCull}。
 *
 * <p>使用 RenderType 实例身份作键（与 CGC 静态烘焙 / RenderTypePipelineBake 的缓存键口径一致），
 * 记录由 core 客户端 Mixin（{@code ClientRenderUtilsRenderTypeMixin}）拦截 CGC RenderType 工厂时写入。</p>
 */
@NeedHumanReview
@PureAiGenerated
public final class MeshRenderTypeTextures {

    private static final Map<RenderType, ResourceLocation> TEXTURE_LOCATIONS =
            Collections.synchronizedMap(new IdentityHashMap<>());

    private MeshRenderTypeTextures() {
    }

    @NeedHumanReview
    @PureAiGenerated
    public static void record(@Nullable RenderType renderType,
                              @Nullable ResourceLocation textureLocation) {
        if (renderType == null || textureLocation == null) return;
        TEXTURE_LOCATIONS.put(renderType, textureLocation);
    }

    @NeedHumanReview
    @PureAiGenerated
    public static @Nullable ResourceLocation textureLocationOf(@Nullable RenderType renderType) {
        if (renderType == null) return null;
        return TEXTURE_LOCATIONS.get(renderType);
    }
}
