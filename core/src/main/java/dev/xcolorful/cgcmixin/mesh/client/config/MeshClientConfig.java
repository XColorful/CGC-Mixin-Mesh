package dev.xcolorful.cgcmixin.mesh.client.config;

import dev.xcolorful.cgcmixin.mesh.core.api.annotation.NeedHumanReview;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.PureAiGenerated;
import dev.xcolorful.cgcmixin.mesh.core.api.config.ClientModConfigTag;
import dev.xcolorful.customgun.CustomGun;
import dev.xcolorful.customgun.client.compat.iris.IrisCompat;
import dev.xcolorful.customgun.core.api.config.IModConfigSpec;
import dev.xcolorful.customgun.core.api.config.IModConfigSpecBuilder;
import dev.xcolorful.customgun.core.api.config.ModConfigType;

/**
 * CGC Mixin Mesh 客户端配置，复用 CGC {@link IModConfigSpecBuilder} 注册为客户端配置
 * （{@code config/cgcmmesh-client.toml}）。
 *
 * <ul>
 *     <li>{@code shaders.renderMeshShadows}（默认 {@code false}）：光影包启用时 {@code poly_mesh} 是否投射阴影；关闭时 cube 仍正常投射阴影</li>
 *     <li>{@code debug.debugStats}（默认 {@code true}）：每 5 秒向日志输出一次网格渲染统计</li>
 * </ul>
 *
 * <p>上游的 {@code accelerated_rendering.arMode} / {@code arModeWithShaders} / {@code arForScopes}
 * 依赖尚未实现的 Accelerated Rendering 兼容（F16），暂不注册，避免出现“可修改但无效”的配置项。
 * 配置值不缓存在本类中，由平台配置系统自动重载后即时生效；读取失败时安全回退到默认值。</p>
 */
@NeedHumanReview
@PureAiGenerated
public final class MeshClientConfig {

    private static IModConfigSpec<Boolean> RENDER_MESH_SHADOWS;
    private static IModConfigSpec<Boolean> DEBUG_STATS;

    private MeshClientConfig() {
    }

    @NeedHumanReview
    @PureAiGenerated
    public static void init() {
        IModConfigSpecBuilder builder = CustomGun.getModConfigSpecBuilder();
        builder.startBuild(ClientModConfigTag.shaders_path);
        builder.addComments(ClientModConfigTag.renderMeshShadows_comment);
        RENDER_MESH_SHADOWS = builder.addConfig(ClientModConfigTag.renderMeshShadows_path, false);
        builder.finishBuild();

        builder.startBuild(ClientModConfigTag.debug_path);
        builder.addComment(ClientModConfigTag.debugStats_comment);
        DEBUG_STATS = builder.addConfig(ClientModConfigTag.debugStats_path, true);
        builder.finishBuild();
        builder.buildAndRegister(ModConfigType.CLIENT);
    }

    /**
     * 光影下网格是否投射阴影；配置未加载或读取失败时按默认值 {@code false} 处理。
     */
    @NeedHumanReview
    @PureAiGenerated
    public static boolean renderMeshShadows() {
        try {
            return RENDER_MESH_SHADOWS != null && RENDER_MESH_SHADOWS.get();
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * 是否输出周期性渲染统计；配置未加载或读取失败时安全返回 {@code false}。
     */
    @NeedHumanReview
    @PureAiGenerated
    public static boolean debugStats() {
        try {
            return DEBUG_STATS != null && DEBUG_STATS.get();
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * 当前是否处于光影阴影 pass 且配置要求跳过网格阴影。
     * 配置读取失败时返回 {@code false}，保持原有渲染行为。
     */
    @NeedHumanReview
    @PureAiGenerated
    public static boolean skipMeshInThisShadowPass() {
        try {
            if (RENDER_MESH_SHADOWS == null || RENDER_MESH_SHADOWS.get()) return false;
        } catch (Throwable t) {
            return false;
        }
        try {
            return IrisCompat.isUsingRenderPack() && IrisCompat.isRenderShadow();
        } catch (Throwable t) {
            return false;
        }
    }
}
