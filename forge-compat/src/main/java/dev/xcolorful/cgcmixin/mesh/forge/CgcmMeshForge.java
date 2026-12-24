package dev.xcolorful.cgcmixin.mesh.forge;

import dev.xcolorful.cgcmixin.mesh.CgcmMesh;
import dev.xcolorful.cgcmixin.mesh.forgeclient.CgcmMeshForgeClient;
import dev.xcolorful.customgun.core.api.common.McSide;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLLoader;

@Mod(CgcmMesh.MOD_ID)
public class CgcmMeshForge {

    public CgcmMeshForge(FMLJavaModLoadingContext context) {
        Dist dist = FMLLoader.getDist();
        McSide mcSide = dist.isClient() ? McSide.CLIENT : McSide.DEDICATED_SERVER;

        CgcmMesh.init();

        if (mcSide == McSide.CLIENT) {
            _CgcmMeshForgeClient.init(context);
        }
    }

    private static class _CgcmMeshForgeClient {
        public static void init(FMLJavaModLoadingContext context) {
            CgcmMeshForgeClient.init(context);
        }
    }
}
