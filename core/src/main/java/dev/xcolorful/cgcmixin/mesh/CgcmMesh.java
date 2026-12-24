package dev.xcolorful.cgcmixin.mesh;

import com.mojang.logging.LogUtils;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.NeedHumanReview;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.PureAiGenerated;
import dev.xcolorful.customgun.core.api.common.McSide;
import org.slf4j.Logger;

@NeedHumanReview
@PureAiGenerated
public class CgcmMesh {
    public static final String MOD_ID = "cgcmmesh";
    public static final Logger LOGGER = LogUtils.getLogger();

    protected static boolean initialized;
    protected static McSide mcSide = McSide.CLIENT;

    @NeedHumanReview
    @PureAiGenerated
    public static void init(McSide mcSide) {
        if (initialized) return;

        CgcmMesh.mcSide = mcSide;

        initialized = true;
    }

    @NeedHumanReview
    @PureAiGenerated
    public static McSide getMcSide() {
        return mcSide;
    }
}
