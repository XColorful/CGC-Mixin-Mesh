package dev.xcolorful.cgcmixin.mesh.client.model.mesh;

import dev.xcolorful.cgcmixin.mesh.core.api.annotation.NeedHumanReview;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.PureAiGenerated;

/**
 * F09 普通模型渲染期间的线程上下文：当前模型渲染的 RenderType 可以解析出贴图时，
 * 标记普通编译路径抑制半透明骨骼网格的发射，由模型级半透明 pass 单独写入 translucent 缓冲。
 *
 * <p>RenderType 贴图无法解析时保持 {@code false}，半透明网格退回原有普通管线行为，避免静默丢失。
 * 使用栈式计数以支持渲染委托中嵌套渲染其他模型。</p>
 */
@NeedHumanReview
@PureAiGenerated
public final class MeshRenderContext {

    private static boolean[] stack = new boolean[16];
    private static int depth = 0;

    private MeshRenderContext() {
    }

    @NeedHumanReview
    @PureAiGenerated
    public static void enter(boolean suppressTranslucent) {
        if (depth >= stack.length) {
            boolean[] expanded = new boolean[stack.length * 2];
            System.arraycopy(stack, 0, expanded, 0, stack.length);
            stack = expanded;
        }
        stack[depth++] = suppressTranslucent;
    }

    @NeedHumanReview
    @PureAiGenerated
    public static void exit() {
        if (depth > 0) depth--;
    }

    @NeedHumanReview
    @PureAiGenerated
    public static boolean suppressesTranslucent() {
        return depth > 0 && stack[depth - 1];
    }
}
