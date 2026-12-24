package dev.xcolorful.cgcmixin.mesh.client.resource.mesh;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.xcolorful.cgcmixin.mesh.CgcmMesh;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.NeedHumanReview;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.PureAiGenerated;
import dev.xcolorful.cgcmixin.mesh.core.api.resource.assets.model.bedrock.geometry.PolyMeshTag;
import dev.xcolorful.customgun.CustomGun;
import dev.xcolorful.customgun.client.api.resource.ClientResourceApi;
import dev.xcolorful.customgun.client.resource.assets.model.BedrockModel;
import dev.xcolorful.customgun.core.api.resource.assets.AssetsFolderName;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import org.jetbrains.annotations.Nullable;

import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;

/**
 * 读取基岩模型原始 JSON，用于探测 {@code poly_mesh} 并交给 {@code PolyMeshModel} 解析。
 *
 * <p>CGC 的模型管理器同时扫描 {@code cgc_models} 与 {@code geo_models}（后者覆盖前者），
 * 因此这里优先读取 {@code geo_models/<path>.json}，不存在时再退回 {@code cgc_models/<path>.json}，
 * 与 CGC 实际加载到的模型文件保持一致。</p>
 */
@NeedHumanReview
@PureAiGenerated
public final class GeoMeshResource {

    private static final String[] MODEL_FOLDERS = {AssetsFolderName.MODEL_OLD1, AssetsFolderName.MODEL};
    private static final String POLY_MESH_KEY = "\"" + PolyMeshTag.POLY_MESH + "\"";

    private GeoMeshResource() {
    }

    @NeedHumanReview
    @PureAiGenerated
    public static boolean containsPolyMesh(@Nullable ResourceLocation modelLocation) {
        if (modelLocation == null) return false;
        for (String folder : MODEL_FOLDERS) {
            var resourceLocation = toResourceLocation(modelLocation, folder);
            if (resourceLocation == null) continue;

            @Nullable Resource resource = Minecraft.getInstance().getResourceManager()
                    .getResource(resourceLocation).orElse(null);
            if (resource == null) continue;
            try (InputStream in = resource.open()) {
                String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                return text.contains(POLY_MESH_KEY);
            } catch (Exception e) {
                CgcmMesh.LOGGER.error("[cgcmmesh] Failed to probe poly_mesh in '{}'", resourceLocation, e);
                return false;
            }
        }
        return false;
    }

    @NeedHumanReview
    @PureAiGenerated
    public static @Nullable JsonObject loadRaw(@Nullable ResourceLocation modelLocation) {
        if (modelLocation == null) return null;
        for (String folder : MODEL_FOLDERS) {
            var resourceLocation = toResourceLocation(modelLocation, folder);
            if (resourceLocation == null) continue;

            @Nullable Resource resource = Minecraft.getInstance().getResourceManager()
                    .getResource(resourceLocation).orElse(null);
            if (resource == null) continue;
            try (Reader reader = resource.openAsReader()) {
                JsonElement element = JsonParser.parseReader(reader);
                if (element == null || !element.isJsonObject()) {
                    CgcmMesh.LOGGER.error("[cgcmmesh] Model '{}' root is not a JSON object", resourceLocation);
                    return null;
                }
                return element.getAsJsonObject();
            } catch (Exception e) {
                CgcmMesh.LOGGER.error("[cgcmmesh] Failed to parse model '{}'", resourceLocation, e);
                return null;
            }
        }
        return null;
    }

    /**
     * 通过 BedrockModel 实例反查 CGC 资源管理器中的模型位置；仅用于显式 {@code mesh} 模型类型创建时定位原始 JSON。
     */
    @NeedHumanReview
    @PureAiGenerated
    public static @Nullable ResourceLocation findModelLocation(@Nullable BedrockModel bedrockModel) {
        if (bedrockModel == null) return null;
        for (var entry : ClientResourceApi.getAllBedrockModel()) {
            if (entry.getValue() == bedrockModel) return entry.getKey();
        }
        return null;
    }

    @NeedHumanReview
    @PureAiGenerated
    private static @Nullable ResourceLocation toResourceLocation(ResourceLocation modelLocation,
                                                                 String folder) {
        return CustomGun.getMcRegistry().createResourceLocation(
                modelLocation.getNamespace() + ":" + folder + "/" + modelLocation.getPath() + ".json");
    }
}
