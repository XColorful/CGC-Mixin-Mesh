package dev.xcolorful.cgcmixin.mesh.forgeclient;

import dev.xcolorful.cgcmixin.mesh.client.CgcmMeshClient;

public class CgcmMeshForgeClient {

    protected static boolean initialized;

    public static void init() {
        if (initialized) return;

        CgcmMeshClient.init();
        initialized = true;
    }
}
