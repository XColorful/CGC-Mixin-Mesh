package dev.xcolorful.cgcmixin.mesh.client;

import dev.xcolorful.cgcmixin.mesh.client.model.mesh.MeshGunModelType;
import dev.xcolorful.cgcmixin.mesh.client.model.mesh.MeshTranslucentBatch;
import dev.xcolorful.cgcmixin.mesh.client.util.MeshRenderStats;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.NeedHumanReview;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.PureAiGenerated;
import dev.xcolorful.customgun.CustomGun;
import dev.xcolorful.customgun.core.api.event.EventPriority;
import dev.xcolorful.customgun.core.api.event.EventType;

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
        registerRenderStats();
        registerTranslucentBatch();
    }

    @NeedHumanReview
    @PureAiGenerated
    private static void registerRenderStats() {
        CustomGun.getEventRegister().register(MeshRenderStats.get(), EventType.RENDER_FRAME_EVENT,
                EventPriority.NORMAL, false);
    }

    @NeedHumanReview
    @PureAiGenerated
    private static void registerTranslucentBatch() {
        CustomGun.getEventRegister().register(MeshTranslucentBatch.get(), EventType.RENDER_LEVEL_STAGE_EVENT,
                EventPriority.NORMAL, false);
    }
}
