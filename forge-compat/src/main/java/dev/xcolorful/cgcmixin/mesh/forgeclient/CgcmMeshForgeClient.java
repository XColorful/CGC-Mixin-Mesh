package dev.xcolorful.cgcmixin.mesh.forgeclient;

import dev.xcolorful.cgcmixin.mesh.client.CgcmMeshClient;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.NeedHumanReview;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.PureAiGenerated;
import dev.xcolorful.cgcmixin.mesh.forgeclient.config.ForgeClientMeshConfig;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

public class CgcmMeshForgeClient {

    protected static boolean initialized;

    public static void init(FMLJavaModLoadingContext context) {
        if (initialized) return;

        CgcmMeshClient.init();
        ForgeClientMeshConfig.register();
        context.getModEventBus().addListener(CgcmMeshForgeClient::onClientSetup);
        initialized = true;
    }

    @NeedHumanReview
    @PureAiGenerated
    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(CgcmMeshClient::onClientSetup);
    }
}
