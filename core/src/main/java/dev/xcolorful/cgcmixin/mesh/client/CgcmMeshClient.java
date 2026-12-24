package dev.xcolorful.cgcmixin.mesh.client;

public class CgcmMeshClient {

    protected static boolean initialized;

    public static void init() {
        if (initialized) return;

        initialized = true;
    }
}
