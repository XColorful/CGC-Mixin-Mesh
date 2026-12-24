package dev.xcolorful.cgcmixin.mesh;

import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

public class CgcmMesh {
    public static final String MOD_ID = "cgcmmesh";
    public static final Logger LOGGER = LogUtils.getLogger();

    protected static boolean initialized;

    public static void init() {
        if (initialized) return;

        initialized = true;
    }
}
