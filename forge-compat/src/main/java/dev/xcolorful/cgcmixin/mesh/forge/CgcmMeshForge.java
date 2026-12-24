package dev.xcolorful.cgcmixin.mesh.forge;

import dev.xcolorful.cgcmixin.mesh.CgcmMesh;
import dev.xcolorful.cgcmixin.mesh.forgeclient.CgcmMeshForgeClient;
import dev.xcolorful.customgun.core.api.common.McSide;
import dev.xcolorful.customgun.forge.CustomGunForge;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;

@Mod(CgcmMesh.MOD_ID)
public class CgcmMeshForge {

    public CgcmMeshForge() {
        Dist dist = CustomGunForge.getDist();
        McSide mcSide = dist.isClient() ? McSide.CLIENT : McSide.DEDICATED_SERVER;

        CgcmMesh.init(mcSide);

        if (mcSide == McSide.CLIENT) {
            _CgcmMeshForgeClient.init();
        }
    }

    private static class _CgcmMeshForgeClient {
        public static void init() {
            CgcmMeshForgeClient.init();
        }
    }
}
