package dev.xcolorful.cgcmixin.mesh.client;

import dev.xcolorful.cgcmixin.mesh.client.model.mesh.MeshGunModelType;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.NeedHumanReview;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.PureAiGenerated;

public class CgcmMeshClient {

    protected static boolean initialized;

    public static void init() {
        if (initialized) return;

        initialized = true;
    }

    @NeedHumanReview
    @PureAiGenerated
    public static void onClientSetup() {
        MeshGunModelType.register();
    }
}
