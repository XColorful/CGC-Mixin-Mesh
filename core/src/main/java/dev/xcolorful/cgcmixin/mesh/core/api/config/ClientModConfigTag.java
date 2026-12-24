package dev.xcolorful.cgcmixin.mesh.core.api.config;

import dev.xcolorful.cgcmixin.mesh.core.api.annotation.NeedHumanReview;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.PureAiGenerated;

@NeedHumanReview
@PureAiGenerated
public class ClientModConfigTag {

    // MeshClientConfig - Shaders
    public static final String shaders_path = "shaders";

    public static final String renderMeshShadows_path = "renderMeshShadows";
    public static final String[] renderMeshShadows_comment = {
            "Whether poly_mesh parts cast shadows while a shader pack is active.",
            "Set to false if shaders make mesh guns heavy (cube parts still cast shadows)."
    };

    // MeshClientConfig - Debug
    public static final String debug_path = "debug";

    public static final String debugStats_path = "debugStats";
    public static final String debugStats_comment = "Write rendering statistics of mesh guns to latest.log every 5 seconds.";

    private ClientModConfigTag() {
    }
}
