package dev.xcolorful.cgcmixin.mesh.client.util;

import dev.xcolorful.cgcmixin.mesh.CgcmMesh;
import dev.xcolorful.cgcmixin.mesh.client.config.MeshClientConfig;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.NeedHumanReview;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.PureAiGenerated;
import dev.xcolorful.customgun.client.compat.iris.IrisCompat;
import dev.xcolorful.customgun.client.model.bake.BakedMesh;
import dev.xcolorful.customgun.core.api.event.EventType;
import dev.xcolorful.customgun.core.api.event.IEvent;
import dev.xcolorful.customgun.core.api.event.IEventHandler;

import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 周期性网格渲染统计：配置 {@code debug.debugStats} 开启时，每 5 秒向日志输出一次
 * {@code [cgcmmesh-debug]} 统计，并按普通 pass（{@code [0]}）与光影阴影 pass（{@code [1]}）分别统计：
 *
 * <ul>
 *     <li>{@code cpuVertices/frame}：{@code PolyMesh} 在 CPU 路径发射的顶点数；静态烘焙期间发射的顶点也计入一次</li>
 *     <li>{@code vboDraws/frame}：包含 {@code poly_mesh} 的 CGC 静态烘焙 VBO 绘制次数（CGC 把 cube 与 mesh 烘在同一个 VBO，
 *         因此统计的是“含网格的 VBO 绘制”，不是独立的 mesh-only VBO）</li>
 *     <li>{@code arMeshDraws/frame} 与 {@code arMeshBuilds/5s}：Accelerated Rendering 计数，F16 接入前固定为 0</li>
 * </ul>
 *
 * <p>帧边界复用 CGC {@link EventType#RENDER_FRAME_EVENT}；打印后清零本周期计数，配置关闭时仅重置计时器并静默，
 * 不输出日志。</p>
 */
@NeedHumanReview
@PureAiGenerated
public final class MeshRenderStats implements IEventHandler {

    private static final long PRINT_INTERVAL_MS = 5000L;

    private static final MeshRenderStats INSTANCE = new MeshRenderStats();

    /** 普通 pass = 0，光影阴影 pass = 1 */
    private static final long[] CPU_VERTICES = new long[2];
    private static final long[] VBO_DRAWS = new long[2];

    /** 烘焙时确实发射过 poly_mesh 顶点的 BakedMesh；弱引用键避免常驻旧网格 */
    private static final Map<BakedMesh, Boolean> MESH_BAKED_MESHES = new WeakHashMap<>();

    private static long lastPrintMs = 0L;
    private static long frames = 0L;

    /** 嵌套烘焙栈：当前这次烘焙是否发射过网格顶点（由 PolyMesh.emit 标记） */
    private static int bakeDepth = 0;
    private static boolean[] bakeEmittedMesh = new boolean[8];

    private MeshRenderStats() {
    }

    @NeedHumanReview
    @PureAiGenerated
    public static MeshRenderStats get() {
        return INSTANCE;
    }

    // --------IEventHandler--------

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
        if (eventType == EventType.RENDER_FRAME_EVENT) {
            onRenderFrame();
        } else {
            onReceiveWrongEvent(eventType);
        }
    }

    // --------Calls from module paths--------

    /**
     * 当前渲染 pass：光影阴影 pass 返回 1，其余返回 0。
     */
    @NeedHumanReview
    @PureAiGenerated
    public static int pass() {
        try {
            return IrisCompat.isRenderShadow() ? 1 : 0;
        } catch (Throwable t) {
            return 0;
        }
    }

    /**
     * 记录一次 {@code PolyMesh} 发射的 CPU 顶点数，并标记当前烘焙包含网格。
     */
    @NeedHumanReview
    @PureAiGenerated
    public static void addCpuVertices(int pass, int vertices) {
        if (vertices <= 0) return;
        CPU_VERTICES[pass(pass)] += vertices;
        if (bakeDepth > 0) {
            bakeEmittedMesh[bakeDepth - 1] = true;
        }
    }

    /**
     * CGC 静态烘焙进入：开始追踪本次烘焙是否包含 {@code poly_mesh}。
     */
    @NeedHumanReview
    @PureAiGenerated
    public static void enterBake() {
        if (bakeDepth >= bakeEmittedMesh.length) {
            boolean[] expanded = new boolean[bakeEmittedMesh.length * 2];
            System.arraycopy(bakeEmittedMesh, 0, expanded, 0, bakeEmittedMesh.length);
            bakeEmittedMesh = expanded;
        }
        bakeEmittedMesh[bakeDepth++] = false;
    }

    /**
     * CGC 静态烘焙结束：若本次烘焙发射过网格，把结果 {@link BakedMesh} 登记为“含网格的 VBO”。
     */
    @NeedHumanReview
    @PureAiGenerated
    public static void exitBake(BakedMesh mesh) {
        if (bakeDepth <= 0) return;
        boolean emitted = bakeEmittedMesh[--bakeDepth];
        if (emitted && mesh != null) {
            MESH_BAKED_MESHES.put(mesh, Boolean.TRUE);
        }
    }

    /**
     * CGC 静态烘焙 VBO 成功绘制一次：若该 VBO 含网格，计入当前 pass 的 VBO 绘制次数。
     */
    @NeedHumanReview
    @PureAiGenerated
    public static void onBakedMeshDrawn(BakedMesh mesh) {
        if (mesh == null) return;
        if (MESH_BAKED_MESHES.containsKey(mesh)) {
            VBO_DRAWS[pass()]++;
        }
    }

    // --------Timer--------

    @NeedHumanReview
    @PureAiGenerated
    private static void onRenderFrame() {
        if (!MeshClientConfig.debugStats()) {
            if (lastPrintMs != 0L) {
                lastPrintMs = 0L;
                reset();
            }
            return;
        }
        long now = System.currentTimeMillis();
        if (lastPrintMs == 0L) {
            lastPrintMs = now;
            reset();
            return;
        }
        frames++;
        long elapsed = now - lastPrintMs;
        if (elapsed < PRINT_INTERVAL_MS) return;

        double seconds = elapsed / 1000.0D;
        long f = Math.max(1L, frames);
        CgcmMesh.LOGGER.info(
                "[cgcmmesh-debug] [render-stats] FPS={} | normal[pass=0]: cpuVertices/frame={} vboDraws/frame={} arMeshDraws/frame=0 arMeshBuilds/5s=0"
                        + " | shadow[pass=1]: cpuVertices/frame={} vboDraws/frame={} arMeshDraws/frame=0 arMeshBuilds/5s=0",
                String.format(Locale.ROOT, "%.1f", frames / seconds),
                CPU_VERTICES[0] / f, VBO_DRAWS[0] / f,
                CPU_VERTICES[1] / f, VBO_DRAWS[1] / f);
        reset();
        lastPrintMs = now;
    }

    @NeedHumanReview
    @PureAiGenerated
    private static void reset() {
        frames = 0L;
        for (int i = 0; i < 2; i++) {
            CPU_VERTICES[i] = 0L;
            VBO_DRAWS[i] = 0L;
        }
    }

    @NeedHumanReview
    @PureAiGenerated
    private static int pass(int pass) {
        return pass == 1 ? 1 : 0;
    }
}
