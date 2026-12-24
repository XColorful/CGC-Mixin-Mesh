package dev.xcolorful.cgcmixin.mesh.forgeclient.init;

import dev.xcolorful.cgcmixin.mesh.CgcmMesh;
import dev.xcolorful.cgcmixin.mesh.client.CgcmMeshClient;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.NeedHumanReview;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.PureAiGenerated;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@NeedHumanReview
@PureAiGenerated
@Mod.EventBusSubscriber(value = Dist.CLIENT, modid = CgcmMesh.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ForgeClientSetup {

    @NeedHumanReview
    @PureAiGenerated
    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(CgcmMeshClient::onClientSetup);
    }
}
