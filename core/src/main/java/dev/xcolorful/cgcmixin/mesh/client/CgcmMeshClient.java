package dev.xcolorful.cgcmixin.mesh.client;

import dev.xcolorful.cgcmixin.mesh.client.config.MeshClientConfig;
import dev.xcolorful.cgcmixin.mesh.client.event.custom.ClientEventHandlers;
import dev.xcolorful.cgcmixin.mesh.client.model.mesh.MeshGunModelType;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.NeedHumanReview;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.PureAiGenerated;
import dev.xcolorful.customgun.CustomGun;

public class CgcmMeshClient {

    protected static boolean initialized;

    public static void init() {
        if (initialized) return;

        MeshClientConfig.init();
        ClientEventHandlers.registerAll(CustomGun.getEventRegister());
        initialized = true;
    }

    @NeedHumanReview
    @PureAiGenerated
    public static void onClientSetup() {
        MeshGunModelType.register();
    }
}
