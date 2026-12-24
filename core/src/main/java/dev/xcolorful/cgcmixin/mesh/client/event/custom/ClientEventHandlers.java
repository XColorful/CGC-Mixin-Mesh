package dev.xcolorful.cgcmixin.mesh.client.event.custom;

import dev.xcolorful.cgcmixin.mesh.CgcmMesh;
import dev.xcolorful.cgcmixin.mesh.client.model.mesh.MeshTranslucentBatch;
import dev.xcolorful.cgcmixin.mesh.client.util.MeshRenderStats;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.NeedHumanReview;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.PureAiGenerated;
import dev.xcolorful.customgun.core.api.event.EventPriority;
import dev.xcolorful.customgun.core.api.event.EventType;
import dev.xcolorful.customgun.core.api.event.ICustomEventRegister;
import dev.xcolorful.customgun.core.api.event.IEventHandler;

@NeedHumanReview
@PureAiGenerated
public class ClientEventHandlers {

    @NeedHumanReview
    @PureAiGenerated
    public static void registerAll(ICustomEventRegister customEventRegister) {
        register(customEventRegister, MeshRenderStats.get(), EventType.RENDER_FRAME_EVENT, EventPriority.NORMAL, false);
        register(customEventRegister, MeshTranslucentBatch.get(), EventType.RENDER_LEVEL_STAGE_EVENT, EventPriority.NORMAL, false);
    }

    @NeedHumanReview
    @PureAiGenerated
    private static void register(ICustomEventRegister customEventRegister, IEventHandler eventHandler,
                                 EventType eventType, EventPriority priority, boolean receiveCanceled) {
        if (customEventRegister.register(eventHandler, eventType, priority, receiveCanceled)) {
            CgcmMesh.LOGGER.debug("{} registered to {}", eventHandler.getEventHandlerName(), eventType);
        } else {
            CgcmMesh.LOGGER.debug("Failed to register {} to {}", eventHandler.getEventHandlerName(), eventType);
        }
    }
}
