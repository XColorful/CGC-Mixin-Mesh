package dev.xcolorful.cgcmixin.mesh.client.model.mesh;

import dev.xcolorful.cgcmixin.mesh.core.api.annotation.NeedHumanReview;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.PureAiGenerated;
import dev.xcolorful.customgun.client.api.event.IRenderLevelStageEvent;
import dev.xcolorful.customgun.client.api.event.RenderLevelStage;
import dev.xcolorful.customgun.core.api.event.EventType;
import dev.xcolorful.customgun.core.api.event.IEvent;
import dev.xcolorful.customgun.core.api.event.IEventHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * F09 半透明缓冲批量刷写：世界渲染路径（无光影、原版全局缓冲源）把本次写入的半透明贴图登记为待刷写，
 * 在 CGC {@code RENDER_LEVEL_STAGE_EVENT} 的 {@code AFTER_ENTITIES} 阶段按贴图统一 {@code endBatch}，
 * 减少多个模型重复提交 translucent 缓冲的次数。
 *
 * <p>第一人称、光影 / Iris、模板缓冲源与 GUI 等场景不登记，由
 * {@link TranslucentMeshSupport#flushImmediate} 立即刷写。事件与渲染同线程，不需要额外同步。</p>
 */
@NeedHumanReview
@PureAiGenerated
public final class MeshTranslucentBatch implements IEventHandler {

    private static final MeshTranslucentBatch INSTANCE = new MeshTranslucentBatch();

    private static final Set<ResourceLocation> PENDING_TEXTURE_LOCATIONS = new HashSet<>();

    private MeshTranslucentBatch() {
    }

    @NeedHumanReview
    @PureAiGenerated
    public static MeshTranslucentBatch get() {
        return INSTANCE;
    }

    @NeedHumanReview
    @PureAiGenerated
    public static void markPending(@Nullable ResourceLocation textureLocation) {
        if (textureLocation != null) {
            PENDING_TEXTURE_LOCATIONS.add(textureLocation);
        }
    }

    @Override
    @NeedHumanReview
    @PureAiGenerated
    public String getEventHandlerName() {
        return this.getClass().getName();
    }

    @Override
    @NeedHumanReview
    @PureAiGenerated
    public void handleEvent(EventType eventType, IEvent event) {
        if (eventType != EventType.RENDER_LEVEL_STAGE_EVENT) {
            onReceiveWrongEvent(eventType);
            return;
        }
        if (event instanceof IRenderLevelStageEvent stageEvent
                && stageEvent.getStage() == RenderLevelStage.AFTER_ENTITIES) {
            flush();
        }
    }

    @NeedHumanReview
    @PureAiGenerated
    private static void flush() {
        if (PENDING_TEXTURE_LOCATIONS.isEmpty()) return;
        List<ResourceLocation> textureLocations = new ArrayList<>(PENDING_TEXTURE_LOCATIONS);
        PENDING_TEXTURE_LOCATIONS.clear();
        MultiBufferSource.BufferSource bufferSource = Minecraft.getInstance().renderBuffers().bufferSource();
        for (var textureLocation : textureLocations) {
            bufferSource.endBatch(dev.xcolorful.customgun.client.util.ClientRenderUtils.RenderType_
                    .entityTranslucentCull(textureLocation));
        }
    }
}
