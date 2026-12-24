package dev.xcolorful.cgcmixin.mesh.client.model.mesh;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.xcolorful.cgcmixin.mesh.CgcmMesh;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.NeedHumanReview;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.PureAiGenerated;
import dev.xcolorful.customgun.client.model.bedrock.BedrockPart;
import dev.xcolorful.customgun.client.util.ClientRenderUtils;
import dev.xcolorful.customgun.core.api.resource.assets.model.BedrockModelTag;
import dev.xcolorful.customgun.core.api.resource.assets.model.bedrock._GeometryModelTag;
import dev.xcolorful.customgun.core.api.resource.assets.model.bedrock.geometry.NodeName;
import dev.xcolorful.cgcmixin.mesh.core.api.resource.assets.model.bedrock.geometry.PolyMeshTag;
import dev.xcolorful.customgun.core.api.resource.assets.model.bedrock.geometry._BoneTag;
import dev.xcolorful.customgun.core.api.resource.assets.model.bedrock.geometry._DescriptionTag;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 解析并管理一个基岩模型里的全部 {@code poly_mesh}。
 *
 * <ul>
 *     <li>解析 {@code minecraft:geometry[0]} 中各骨骼的 {@code poly_mesh}</li>
 *     <li>把网格挂载到 CGC {@link BedrockPart#cubes}，保留原有 cube 几何（cube + mesh 混合模型）</li>
 *     <li>维护发光祖先传播、半透明骨骼、子树排除、ocular / ocular_ring / division 隐藏组</li>
 *     <li>提供子树直接渲染、瞄具模板渲染与包围范围计算，供后续配件 / 瞄具 / 弹匣特性复用</li>
 * </ul>
 */
@NeedHumanReview
@PureAiGenerated
public final class PolyMeshModel {

    private static final int FULL_BRIGHT = ClientRenderUtils.LightTexture_.pack(15, 15);

    private final Map<String, List<PolyMesh>> meshMap = new LinkedHashMap<>();
    private final Set<String> translucentBones = new HashSet<>();
    private final Map<String, BedrockPart> partByName = new HashMap<>();
    private final Set<String> meshAncestorBones = new HashSet<>();
    private final Set<String> illuminatedBones = new HashSet<>();

    private final Set<String> excludedBones = new HashSet<>();
    private String excludeSubtreeRoot = null;

    private final Set<String> ocularBones = new HashSet<>();
    private final Set<String> ocularRingBones = new HashSet<>();
    private final Set<String> divisionBones = new HashSet<>();
    private final Set<String> specialRootBones = new HashSet<>();
    private boolean ocularBonesHidden = false;
    private boolean ocularRingBonesHidden = false;
    private final Set<String> suppressedStencilBones = new HashSet<>();
    private final Set<String> suppressedMagazineBones = new HashSet<>();

    public PolyMeshModel(JsonObject rawJson) {
        parse(rootGeometry(rawJson));
    }

    @NeedHumanReview
    @PureAiGenerated
    private static @Nullable JsonObject rootGeometry(JsonObject rawJson) {
        if (!rawJson.has(BedrockModelTag.GEOMETRY_MODEL)) return null;
        JsonArray geometries = rawJson.getAsJsonArray(BedrockModelTag.GEOMETRY_MODEL);
        if (geometries == null || geometries.isEmpty()) return null;
        JsonElement first = geometries.get(0);
        if (first == null || !first.isJsonObject()) return null;
        return first.getAsJsonObject();
    }

    @NeedHumanReview
    @PureAiGenerated
    private void parse(JsonObject geometry) {
        if (geometry == null) return;
        JsonObject description = geometry.has(_GeometryModelTag.DESCRIPTION)
                ? geometry.getAsJsonObject(_GeometryModelTag.DESCRIPTION)
                : null;
        if (description == null
                || !description.has(_DescriptionTag.TEXTURE_WIDTH)
                || !description.has(_DescriptionTag.TEXTURE_HEIGHT)) {
            throw new IllegalArgumentException("poly_mesh model is missing description.texture_width / texture_height");
        }
        float texWidth = description.get(_DescriptionTag.TEXTURE_WIDTH).getAsFloat();
        float texHeight = description.get(_DescriptionTag.TEXTURE_HEIGHT).getAsFloat();
        JsonArray bones = geometry.has(_GeometryModelTag.BONES)
                ? geometry.getAsJsonArray(_GeometryModelTag.BONES)
                : null;
        if (bones == null) return;

        for (JsonElement boneElement : bones) {
            JsonObject boneObject = boneElement.getAsJsonObject();
            if (!boneObject.has(PolyMeshTag.POLY_MESH) || !boneObject.has(_BoneTag.NAME)) continue;
            String name = boneObject.get(_BoneTag.NAME).getAsString();
            float pivotX = 0.0F, pivotY = 0.0F, pivotZ = 0.0F;
            if (boneObject.has(_BoneTag.PIVOT)) {
                JsonArray pivot = boneObject.getAsJsonArray(_BoneTag.PIVOT);
                pivotX = pivot.get(0).getAsFloat();
                pivotY = pivot.get(1).getAsFloat();
                pivotZ = pivot.get(2).getAsFloat();
            }
            PolyMesh mesh = new PolyMesh(boneObject.getAsJsonObject(PolyMeshTag.POLY_MESH), texWidth, texHeight,
                    pivotX, pivotY, pivotZ);
            if (mesh.getVertexCount() <= 0) continue;
            meshMap.computeIfAbsent(name, key -> new ArrayList<>()).add(mesh);
            if (name.toLowerCase(Locale.ROOT).contains(PolyMeshTag.TRANSLUCENT)) {
                translucentBones.add(name);
                mesh.setTranslucent(true);
            }
        }
    }

    /**
     * 把解析出的网格挂到模型骨骼树上，并建立祖先 / 发光 / 隐藏组索引。
     * 同一模型重复 resetCache 时会随 BedrockPart 树一同重建，不会叠加到旧节点。
     */
    @NeedHumanReview
    @PureAiGenerated
    public void attach(Collection<BedrockPart> roots) {
        partByName.clear();
        meshAncestorBones.clear();
        illuminatedBones.clear();
        if (roots == null) return;

        IdentityHashMap<BedrockPart, Boolean> visited = new IdentityHashMap<>();
        for (BedrockPart root : roots) {
            indexParts(root, visited);
        }

        for (String boneName : meshMap.keySet()) {
            BedrockPart part = partByName.get(boneName);
            if (part == null) {
                CgcmMesh.LOGGER.warn("[cgcmmesh] poly_mesh bone '{}' not found in model bone tree, mesh skipped", boneName);
                continue;
            }
            collectAncestors(part);
        }

        for (BedrockPart root : roots) {
            propagateIllumination(root, false);
        }

        for (Map.Entry<String, List<PolyMesh>> entry : meshMap.entrySet()) {
            BedrockPart part = partByName.get(entry.getKey());
            if (part == null) continue;
            for (PolyMesh mesh : entry.getValue()) {
                mesh.attachTo(this, entry.getKey());
                part.cubes.add(mesh);
            }
        }

        autoDetectHiddenGroups();
    }

    @NeedHumanReview
    @PureAiGenerated
    private void indexParts(BedrockPart part, IdentityHashMap<BedrockPart, Boolean> visited) {
        if (part == null || visited.put(part, Boolean.TRUE) != null) return;
        if (part.name != null) {
            partByName.putIfAbsent(part.name, part);
        }
        for (int i = 0; i < part.children.size(); i++) {
            indexParts(part.children.get(i), visited);
        }
    }

    @NeedHumanReview
    @PureAiGenerated
    private void collectAncestors(BedrockPart part) {
        for (BedrockPart current = part; current != null; current = current.getParent()) {
            if (current.name != null) meshAncestorBones.add(current.name);
        }
    }

    @NeedHumanReview
    @PureAiGenerated
    private void propagateIllumination(BedrockPart part, boolean parentIlluminated) {
        if (part == null) return;
        boolean illuminated = parentIlluminated
                || part.illuminated
                || (part.name != null && NodeName.Suffix.ILLUMINATE.matches(part.name));
        if (illuminated && part.name != null && meshMap.containsKey(part.name)) {
            illuminatedBones.add(part.name);
        }
        for (int i = 0; i < part.children.size(); i++) {
            propagateIllumination(part.children.get(i), illuminated);
        }
    }

    @NeedHumanReview
    @PureAiGenerated
    private void autoDetectHiddenGroups() {
        Set<String> ocular = new LinkedHashSet<>();
        Set<String> ocularRing = new LinkedHashSet<>();
        Set<String> division = new LinkedHashSet<>();
        for (String name : partByName.keySet()) {
            if (NodeName.OCULAR_RING.matches(name)) {
                ocularRing.add(name);
            } else if (isOcularRoot(name)) {
                ocular.add(name);
            } else if (isDivisionRoot(name)) {
                division.add(name);
            }
        }
        setOcularSubtrees(ocular);
        setOcularRingSubtrees(ocularRing);
        setDivisionSubtrees(division);
    }

    @NeedHumanReview
    @PureAiGenerated
    private static boolean isOcularRoot(String name) {
        if (NodeName.OCULAR.matches(name) || NodeName.OCULAR_SIGHT.matches(name) || NodeName.OCULAR_SCOPE.matches(name)) {
            return true;
        }
        String ocularSightSuffix = NodeName.Prefix.OCULAR_SIGHT.getStrippedIfMatches(name);
        if (ocularSightSuffix != null) {
            return isNumericSuffix(ocularSightSuffix);
        }
        String ocularScopeSuffix = NodeName.Prefix.OCULAR_SCOPE.getStrippedIfMatches(name);
        if (ocularScopeSuffix != null) {
            return isNumericSuffix(ocularScopeSuffix);
        }
        String ocularSuffix = NodeName.Prefix.OCULAR.getStrippedIfMatches(name);
        if (ocularSuffix != null) {
            return isNumericSuffix(ocularSuffix);
        }
        return false;
    }

    @NeedHumanReview
    @PureAiGenerated
    private static boolean isDivisionRoot(String name) {
        if (NodeName.DIVISION.matches(name)) return true;
        String divisionSuffix = NodeName.Prefix.DIVISION.getStrippedIfMatches(name);
        if (divisionSuffix != null) {
            return isNumericSuffix(divisionSuffix);
        }
        return false;
    }

    @NeedHumanReview
    @PureAiGenerated
    private static boolean isNumericSuffix(String suffix) {
        if (suffix.isEmpty()) return false;
        for (int i = 0; i < suffix.length(); i++) {
            char c = suffix.charAt(i);
            if (c < '0' || c > '9') return false;
        }
        return true;
    }

    // --------Query--------

    @NeedHumanReview
    @PureAiGenerated
    public boolean hasAnyMesh() {
        return !meshMap.isEmpty();
    }

    @NeedHumanReview
    @PureAiGenerated
    public boolean hasTranslucentMeshes() {
        return !translucentBones.isEmpty();
    }

    @NeedHumanReview
    @PureAiGenerated
    public Set<String> getTranslucentBones() {
        return Collections.unmodifiableSet(translucentBones);
    }

    @NeedHumanReview
    @PureAiGenerated
    public Set<String> getIlluminatedBones() {
        return Collections.unmodifiableSet(illuminatedBones);
    }

    @NeedHumanReview
    @PureAiGenerated
    public boolean isIlluminatedBone(String boneName) {
        return boneName != null && illuminatedBones.contains(boneName);
    }

    /**
     * 正常渲染路径（CGC {@code BedrockPart.compile}）是否应跳过该骨骼的网格。
     * 子树渲染与模板渲染会直接调用 {@link PolyMesh#compileAlways}，不经过此过滤。
     */
    @NeedHumanReview
    @PureAiGenerated
    boolean isHiddenForNormalPass(String boneName) {
        if (boneName == null) return false;
        if (suppressedStencilBones.contains(boneName)) return true;
        if (suppressedMagazineBones.contains(boneName)) return true;
        if (divisionBones.contains(boneName)) return true;
        if (ocularBonesHidden && ocularBones.contains(boneName)) return true;
        if (ocularRingBonesHidden && ocularRingBones.contains(boneName)) return true;
        return !excludedBones.isEmpty() && excludedBones.contains(boneName);
    }

    /**
     * CGC 瞄具模板路径把目标部件交给 {@link #renderSubtreeForStencil} 发射网格时，
     * 暂时屏蔽普通编译路径对目标子树的重复发射，调用方的 {@code part.render} 只绘制 cube。
     */
    @NeedHumanReview
    @PureAiGenerated
    public void suppressStencilSubtree(String rootBoneName) {
        suppressedStencilBones.clear();
        BedrockPart bone = findBone(rootBoneName);
        if (bone != null) collectSubtreeBones(bone, suppressedStencilBones);
    }

    @NeedHumanReview
    @PureAiGenerated
    public void clearSuppressedStencilSubtree() {
        suppressedStencilBones.clear();
    }

    /**
     * 是否为瞄具模板分组根节点（ocular / ocular_ring / division）。
     */
    @NeedHumanReview
    @PureAiGenerated
    public boolean isScopeStencilGroupRoot(String boneName) {
        if (boneName == null) return false;
        return NodeName.OCULAR_RING.matches(boneName) || isOcularRoot(boneName) || isDivisionRoot(boneName);
    }

    // --------Subtree exclusion--------

    @NeedHumanReview
    @PureAiGenerated
    public void setExcludeSubtree(String rootBoneName) {
        if (rootBoneName == null) {
            clearExcludeSubtree();
            return;
        }
        if (rootBoneName.equals(excludeSubtreeRoot)) return;
        excludeSubtreeRoot = rootBoneName;
        excludedBones.clear();
        BedrockPart bone = findBone(rootBoneName);
        if (bone != null) collectSubtreeBones(bone, excludedBones);
    }

    @NeedHumanReview
    @PureAiGenerated
    public void addExcludeSubtree(String rootBoneName) {
        if (rootBoneName == null) return;
        BedrockPart bone = findBone(rootBoneName);
        if (bone != null) {
            collectSubtreeBones(bone, excludedBones);
            excludeSubtreeRoot = null;
        }
    }

    @NeedHumanReview
    @PureAiGenerated
    public void clearExcludeSubtree() {
        excludeSubtreeRoot = null;
        excludedBones.clear();
    }

    // --------Hidden groups (ocular / ocular_ring / division)--------

    @NeedHumanReview
    @PureAiGenerated
    public void setOcularSubtrees(Collection<String> rootBoneNames) {
        collectSubtrees(rootBoneNames, ocularBones);
        if (rootBoneNames != null) specialRootBones.addAll(rootBoneNames);
    }

    @NeedHumanReview
    @PureAiGenerated
    public void setOcularRingSubtrees(Collection<String> rootBoneNames) {
        collectSubtrees(rootBoneNames, ocularRingBones);
    }

    @NeedHumanReview
    @PureAiGenerated
    public void setDivisionSubtrees(Collection<String> rootBoneNames) {
        collectSubtrees(rootBoneNames, divisionBones);
        if (rootBoneNames != null) specialRootBones.addAll(rootBoneNames);
    }

    @NeedHumanReview
    @PureAiGenerated
    private void collectSubtrees(Collection<String> rootBoneNames, Set<String> result) {
        result.clear();
        if (rootBoneNames == null) return;
        for (String name : rootBoneNames) {
            BedrockPart bone = findBone(name);
            if (bone != null) collectSubtreeBones(bone, result);
        }
    }

    @NeedHumanReview
    @PureAiGenerated
    private void collectSubtreeBones(BedrockPart bone, Set<String> result) {
        if (bone == null) return;
        if (bone.name != null) result.add(bone.name);
        for (int i = 0; i < bone.children.size(); i++) {
            collectSubtreeBones(bone.children.get(i), result);
        }
    }

    @NeedHumanReview
    @PureAiGenerated
    public void setOcularBonesHidden(boolean hidden) {
        this.ocularBonesHidden = hidden;
    }

    @NeedHumanReview
    @PureAiGenerated
    public void setOcularRingBonesHidden(boolean hidden) {
        this.ocularRingBonesHidden = hidden;
    }

    // --------Additional magazine--------

    /**
     * F08：CGC 的附加弹匣功能渲染器会编译 {@code additional_magazine} 与 {@code magazine} 子树。
     * 包装渲染器在调用原 cube 渲染器期间暂时屏蔽这两棵子树的普通网格发射，
     * 避免与之后的 {@link #renderMagazineSubtrees} 重复绘制；网格仍随原 functional 渲染器
     * 的定位与可见性时序执行，不改动 cube 几何与换弹动画。
     */
    @NeedHumanReview
    @PureAiGenerated
    public void beginMagazineMeshSuppression(BedrockPart additionalRoot) {
        suppressedMagazineBones.clear();
        if (additionalRoot != null) {
            collectSubtreeBones(additionalRoot, suppressedMagazineBones);
        }
        BedrockPart magazine = findBone(NodeName.MAG_NORMAL.getName());
        if (magazine != null) {
            collectSubtreeBones(magazine, suppressedMagazineBones);
        }
    }

    @NeedHumanReview
    @PureAiGenerated
    public void endMagazineMeshSuppression() {
        suppressedMagazineBones.clear();
    }

    /**
     * 在附加弹匣功能渲染器的当前姿态下绘制 {@code additional_magazine} 子树与 {@code magazine} 副本的网格。
     * 传入的 poseStack 已由 CGC {@code FunctionalBedrockPart.render} 应用附加弹匣骨骼自身变换，
     * 与原功能渲染器一致：根骨骼不再重复施加自身变换，子骨骼按树逐级施加。
     * 半透明骨骼在普通编译被抑制时留给模型级半透明 pass，不在该普通消费中发射。
     */
    @NeedHumanReview
    @PureAiGenerated
    public void renderMagazineSubtrees(BedrockPart additionalRoot,
                                       PoseStack poseStack, VertexConsumer consumer,
                                       int light, int overlay,
                                       float red, float green, float blue, float alpha) {
        renderMagazineSubtrees(additionalRoot, poseStack, consumer, light, overlay,
                red, green, blue, alpha, false);
    }

    @NeedHumanReview
    @PureAiGenerated
    private void renderMagazineSubtrees(BedrockPart additionalRoot,
                                        PoseStack poseStack, VertexConsumer consumer,
                                        int light, int overlay,
                                        float red, float green, float blue, float alpha,
                                        boolean translucentPass) {
        if (additionalRoot == null || !additionalRoot.visible || meshMap.isEmpty()) return;

        boolean hasAdditional = hasMeshInSubtree(additionalRoot.name);
        BedrockPart magazine = findBone(NodeName.MAG_NORMAL.getName());
        boolean hasMagazineCopy = magazine != null && magazine.visible && hasMeshInSubtreeInternal(magazine);
        if (!hasAdditional && !hasMagazineCopy) return;

        if (hasAdditional) {
            renderMagazineBones(additionalRoot, poseStack, consumer, light, overlay,
                    red, green, blue, alpha, false, translucentPass);
        }
        if (hasMagazineCopy) {
            renderMagazineBones(magazine, poseStack, consumer, light, overlay,
                    red, green, blue, alpha, false, translucentPass);
        }
    }

    @NeedHumanReview
    @PureAiGenerated
    private void renderMagazineBones(BedrockPart bone, PoseStack poseStack, VertexConsumer consumer,
                                     int light, int overlay,
                                     float red, float green, float blue, float alpha,
                                     boolean applySelfTransform, boolean translucentPass) {
        if (bone == null || !bone.visible) return;
        String name = bone.name;
        if (name == null || !meshAncestorBones.contains(name)) return;
        if (isHiddenForNormalPass(name)) return;

        poseStack.pushPose();
        try {
            if (applySelfTransform) {
                bone.translate_rotate_scale(poseStack);
            }
            compileMeshes(bone, name, poseStack, consumer, light, overlay,
                    red, green, blue, alpha, translucentPass);
            for (int i = 0; i < bone.children.size(); i++) {
                renderMagazineBones(bone.children.get(i), poseStack, consumer, light, overlay,
                        red, green, blue, alpha, true, translucentPass);
            }
        } finally {
            poseStack.popPose();
        }
    }

    // --------Subtree rendering & bounds--------

    /**
     * F09：在模型渲染路径下发射全部半透明骨骼网格（仅半透明层），供模型级 translucent pass 使用。
     * 同时复现 CGC 附加弹匣渲染语义：普通树跳过 {@code additional_magazine} 子树，
     * 在附加弹匣可见时把 {@code additional_magazine} 与 {@code magazine} 副本的半透明网格
     * 绘制到附加弹匣动画姿态下（F08）。
     */
    @NeedHumanReview
    @PureAiGenerated
    public void renderModelTranslucent(Collection<BedrockPart> roots,
                                       PoseStack poseStack, VertexConsumer consumer,
                                       int light, int overlay,
                                       float red, float green, float blue, float alpha) {
        if (roots == null || !hasTranslucentMeshes()) return;
        for (BedrockPart root : roots) {
            renderBonesNormal(root, poseStack, consumer, light, overlay,
                    red, green, blue, alpha, true, true, true, true);
        }
        renderAdditionalMagazineTranslucent(poseStack, consumer, light, overlay,
                red, green, blue, alpha);
    }

    @NeedHumanReview
    @PureAiGenerated
    private void renderAdditionalMagazineTranslucent(PoseStack modelPoseStack,
                                                     VertexConsumer consumer,
                                                     int light, int overlay,
                                                     float red, float green, float blue, float alpha) {
        BedrockPart additional = findBone(NodeName.MAG_ADDITIONAL.getName());
        if (additional == null || !additional.visible) return;
        boolean hasAdditional = hasMeshInSubtreeInternal(additional);
        BedrockPart magazine = findBone(NodeName.MAG_NORMAL.getName());
        boolean hasMagazineCopy = magazine != null && magazine.visible && hasMeshInSubtreeInternal(magazine);
        if (!hasAdditional && !hasMagazineCopy) return;

        modelPoseStack.pushPose();
        try {
            List<BedrockPart> chain = new ArrayList<>();
            for (BedrockPart part = additional; part != null; part = part.getParent()) {
                chain.add(part);
            }
            for (int i = chain.size() - 1; i >= 0; i--) {
                chain.get(i).translate_rotate_scale(modelPoseStack);
            }
            renderMagazineSubtrees(additional, modelPoseStack, consumer, light, overlay,
                    red, green, blue, alpha, true);
        } finally {
            modelPoseStack.popPose();
        }
    }

    /**
     * 按当前半透明分层上下文编译单个骨骼的网格：
     * <ul>
     *     <li>普通 pass：发射非半透明网格；上下文未开启半透明分层（RenderType 贴图无法解析）时
     *         保持旧行为，半透明网格也在普通 pass 发射</li>
     *     <li>半透明 pass：仅发射半透明骨骼网格</li>
     * </ul>
     */
    @NeedHumanReview
    @PureAiGenerated
    private void compileMeshes(BedrockPart bone, String name, PoseStack poseStack, VertexConsumer consumer,
                               int light, int overlay,
                               float red, float green, float blue, float alpha,
                               boolean translucentPass) {
        List<PolyMesh> meshes = meshMap.get(name);
        if (meshes == null) return;
        int actualLight = isIlluminatedPart(bone) ? FULL_BRIGHT : light;
        boolean suppressTranslucent = MeshRenderContext.suppressesTranslucent();
        for (PolyMesh mesh : meshes) {
            if (translucentPass) {
                if (!mesh.isTranslucent()) continue;
                mesh.compileTranslucent(poseStack.last(), consumer, actualLight, overlay,
                        red, green, blue, alpha);
            } else {
                if (suppressTranslucent && mesh.isTranslucent()) continue;
                mesh.compileAlways(poseStack.last(), consumer, actualLight, overlay,
                        red, green, blue, alpha);
            }
        }
    }

    /**
     * 按 CGC 骨骼可见性 / 排除 / 隐藏组规则，把指定骨骼子树的网格写入传入的 VertexConsumer。
     * 适用于弹匣等功能渲染器直接写入顶点（poseStack 位于子树根骨骼的父空间）。
     */
    @NeedHumanReview
    @PureAiGenerated
    public void renderSubtreeDirect(String rootBoneName, PoseStack poseStack, VertexConsumer consumer,
                                    int light, int overlay) {
        BedrockPart bone = findBone(rootBoneName);
        if (bone == null) return;
        renderBonesNormal(bone, poseStack, consumer, light, overlay,
                1.0F, 1.0F, 1.0F, 1.0F);
    }

    @NeedHumanReview
    @PureAiGenerated
    public void renderSubtreeDirect(String rootBoneName, PoseStack poseStack, VertexConsumer consumer,
                                    int light, int overlay,
                                    float red, float green, float blue, float alpha) {
        BedrockPart bone = findBone(rootBoneName);
        if (bone == null) return;
        renderBonesNormal(bone, poseStack, consumer, light, overlay, red, green, blue, alpha);
    }

    @NeedHumanReview
    @PureAiGenerated
    private void renderBonesNormal(BedrockPart bone, PoseStack poseStack, VertexConsumer consumer,
                                   int light, int overlay,
                                   float red, float green, float blue, float alpha) {
        renderBonesNormal(bone, poseStack, consumer, light, overlay,
                red, green, blue, alpha, false, true, true, false);
    }

    @NeedHumanReview
    @PureAiGenerated
    private void renderBonesNormal(BedrockPart bone, PoseStack poseStack, VertexConsumer consumer,
                                   int light, int overlay,
                                   float red, float green, float blue, float alpha,
                                   boolean translucentPass, boolean applySelfTransform,
                                   boolean checkVisible, boolean skipAdditionalSubtree) {
        if (bone == null) return;
        if (checkVisible && !bone.visible) return;
        String name = bone.name;
        if (name == null || !meshAncestorBones.contains(name)) return;
        if (skipAdditionalSubtree && NodeName.MAG_ADDITIONAL.matches(name)) return;
        if (isHiddenForNormalPass(name)) return;

        poseStack.pushPose();
        try {
            if (applySelfTransform) {
                bone.translate_rotate_scale(poseStack);
            }
            compileMeshes(bone, name, poseStack, consumer, light, overlay,
                    red, green, blue, alpha, translucentPass);
            for (int i = 0; i < bone.children.size(); i++) {
                renderBonesNormal(bone.children.get(i), poseStack, consumer, light, overlay,
                        red, green, blue, alpha, translucentPass, true, true, skipAdditionalSubtree);
            }
        } finally {
            poseStack.popPose();
        }
    }

    /**
     * 瞄具模板用子树渲染：忽略可见性 / 排除 / 隐藏组，但跳过子树内嵌套的其他特殊组根。
     * 只发射非半透明网格；半透明网格由 {@link #renderSubtreeForStencilTranslucent} 在同样模板状态下发射。
     * poseStack 需已应用目标骨骼父级的变换，目标骨骼自身变换由本方法施加（与 CGC {@code BedrockPart.render} 一致）。
     */
    @NeedHumanReview
    @PureAiGenerated
    public void renderSubtreeForStencil(String rootBoneName, PoseStack poseStack, VertexConsumer consumer,
                                        int light, int overlay) {
        BedrockPart bone = findBone(rootBoneName);
        if (bone == null) return;
        renderBonesForStencil(bone, poseStack, consumer, light, overlay, true, false,
                1.0F, 1.0F, 1.0F, 1.0F);
    }

    /**
     * 瞄具模板用半透明子树渲染：遍历规则与 {@link #renderSubtreeForStencil} 一致，仅发射半透明网格。
     */
    @NeedHumanReview
    @PureAiGenerated
    public void renderSubtreeForStencilTranslucent(String rootBoneName,
                                                   PoseStack poseStack, VertexConsumer consumer,
                                                   int light, int overlay,
                                                   float red, float green, float blue, float alpha) {
        BedrockPart bone = findBone(rootBoneName);
        if (bone == null) return;
        renderBonesForStencil(bone, poseStack, consumer, light, overlay, true, true,
                red, green, blue, alpha);
    }

    @NeedHumanReview
    @PureAiGenerated
    private void renderBonesForStencil(BedrockPart bone, PoseStack poseStack, VertexConsumer consumer,
                                       int light, int overlay, boolean isTop, boolean translucentPass,
                                       float red, float green, float blue, float alpha) {
        if (bone == null) return;
        String name = bone.name;
        if (name == null || !meshAncestorBones.contains(name)) return;
        if (!isTop && specialRootBones.contains(name)) return;

        poseStack.pushPose();
        try {
            bone.translate_rotate_scale(poseStack);
            compileMeshes(bone, name, poseStack, consumer, light, overlay,
                    red, green, blue, alpha, translucentPass);
            for (int i = 0; i < bone.children.size(); i++) {
                renderBonesForStencil(bone.children.get(i), poseStack, consumer, light, overlay,
                        false, translucentPass, red, green, blue, alpha);
            }
        } finally {
            poseStack.popPose();
        }
    }

    /**
     * 骨骼空间渲染：poseStack 已包含目标骨骼自身变换（与 CGC 方块编译状态一致），输出双面网格。
     */
    @NeedHumanReview
    @PureAiGenerated
    public void renderSubtreeInBoneSpace(String rootBoneName, PoseStack poseStack, VertexConsumer consumer,
                                         int light, int overlay,
                                         float red, float green, float blue, float alpha) {
        BedrockPart bone = findBone(rootBoneName);
        if (bone == null) return;
        renderBonesInBoneSpace(bone, poseStack, consumer, light, overlay, red, green, blue, alpha, true);
    }

    @NeedHumanReview
    @PureAiGenerated
    private void renderBonesInBoneSpace(BedrockPart bone, PoseStack poseStack, VertexConsumer consumer,
                                        int light, int overlay,
                                        float red, float green, float blue, float alpha,
                                        boolean isTop) {
        if (bone == null) return;
        String name = bone.name;
        if (name == null || !meshAncestorBones.contains(name)) return;
        if (!isTop && specialRootBones.contains(name)) return;

        poseStack.pushPose();
        try {
            if (!isTop) bone.translate_rotate_scale(poseStack);
            List<PolyMesh> meshes = meshMap.get(name);
            if (meshes != null) {
                int actualLight = isIlluminatedPart(bone) ? FULL_BRIGHT : light;
                for (PolyMesh mesh : meshes) {
                    mesh.compileDoubleSided(poseStack.last(), consumer, actualLight, overlay,
                            red, green, blue, alpha);
                }
            }
            for (int i = 0; i < bone.children.size(); i++) {
                renderBonesInBoneSpace(bone.children.get(i), poseStack, consumer, light, overlay,
                        red, green, blue, alpha, false);
            }
        } finally {
            poseStack.popPose();
        }
    }

    /**
     * 计算指定骨骼子树网格在目标骨骼局部空间中的包围范围（像素单位）。
     * 不包含目标骨骼自身变换，跳过子树内嵌套的其他特殊组根；没有网格时返回 null。
     */
    @NeedHumanReview
    @PureAiGenerated
    public @Nullable float[] computeSubtreeBoundsInBoneSpace(String rootBoneName) {
        BedrockPart bone = findBone(rootBoneName);
        if (bone == null) return null;
        float[] bounds = {
                Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE,
                -Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE
        };
        collectBounds(bone, new PoseStack(), bounds, true);
        return bounds[0] > bounds[3] ? null : bounds;
    }

    @NeedHumanReview
    @PureAiGenerated
    private void collectBounds(BedrockPart bone, PoseStack poseStack, float[] bounds, boolean isTop) {
        if (bone == null) return;
        String name = bone.name;
        if (name == null || !meshAncestorBones.contains(name)) return;
        if (!isTop && specialRootBones.contains(name)) return;

        poseStack.pushPose();
        try {
            if (!isTop) bone.translate_rotate_scale(poseStack);
            List<PolyMesh> meshes = meshMap.get(name);
            if (meshes != null) {
                for (PolyMesh mesh : meshes) {
                    mesh.expandBounds(poseStack.last().pose(), bounds);
                }
            }
            for (int i = 0; i < bone.children.size(); i++) {
                collectBounds(bone.children.get(i), poseStack, bounds, false);
            }
        } finally {
            poseStack.popPose();
        }
    }

    @NeedHumanReview
    @PureAiGenerated
    public boolean hasMeshInSubtree(String boneName) {
        BedrockPart bone = findBone(boneName);
        return bone != null && hasMeshInSubtreeInternal(bone);
    }

    @NeedHumanReview
    @PureAiGenerated
    private boolean hasMeshInSubtreeInternal(BedrockPart bone) {
        if (bone == null) return false;
        if (bone.name != null && meshMap.containsKey(bone.name)) return true;
        for (int i = 0; i < bone.children.size(); i++) {
            if (hasMeshInSubtreeInternal(bone.children.get(i))) return true;
        }
        return false;
    }

    @NeedHumanReview
    @PureAiGenerated
    private @Nullable BedrockPart findBone(String name) {
        return name == null ? null : partByName.get(name);
    }

    @NeedHumanReview
    @PureAiGenerated
    private boolean isIlluminatedPart(BedrockPart part) {
        if (part == null) return false;
        return part.illuminated || (part.name != null && illuminatedBones.contains(part.name));
    }
}
