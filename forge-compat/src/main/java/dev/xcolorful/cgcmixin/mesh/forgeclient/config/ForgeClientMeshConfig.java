package dev.xcolorful.cgcmixin.mesh.forgeclient.config;

import dev.xcolorful.cgcmixin.mesh.client.config.MeshClientConfig;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.NeedHumanReview;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.PureAiGenerated;
import dev.xcolorful.customgun.CustomGun;
import dev.xcolorful.customgun.core.api.config.IModConfigSpecBuilder;
import dev.xcolorful.customgun.core.api.config.ModConfigType;

/**
 * Forge 客户端配置注册入口：复用 CGC 的 {@link IModConfigSpecBuilder} 注册
 * {@link MeshClientConfig}，配置修改保存后由 Forge 自动重载。
 */
@NeedHumanReview
@PureAiGenerated
public final class ForgeClientMeshConfig {

    private ForgeClientMeshConfig() {
    }

    @NeedHumanReview
    @PureAiGenerated
    public static void register() {
        IModConfigSpecBuilder builder = CustomGun.getModConfigSpecBuilder();
        MeshClientConfig.init(builder);
        builder.buildAndRegister(ModConfigType.CLIENT);
    }
}
