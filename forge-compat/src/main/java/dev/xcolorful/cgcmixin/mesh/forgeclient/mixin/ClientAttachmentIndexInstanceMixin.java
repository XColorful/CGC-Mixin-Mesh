package dev.xcolorful.cgcmixin.mesh.forgeclient.mixin;

import dev.xcolorful.cgcmixin.mesh.client.model.mesh.MeshAttachmentSupport;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.NeedHumanReview;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.PureAiGenerated;
import dev.xcolorful.customgun.client.model.AttachmentModelObject;
import dev.xcolorful.customgun.client.resource.assets.display.AttachmentDisplay;
import dev.xcolorful.customgun.client.resource.assets.display._LodDisplay;
import dev.xcolorful.customgun.client.resource.instance.data.ClientAttachmentIndexInstance;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 在 CGC 创建配件模型（普通与 LOD）之后，把模型 JSON 中的 {@code poly_mesh} 挂到已有
 * {@link AttachmentModelObject} 的骨骼上。
 *
 * <p>{@link AttachmentModelObject} 是 final 类且没有模型类型工厂，因此不替换模型对象，
 * 只在字段赋值后追加网格几何，保留 cube 几何、瞄具路径与 enableScope / enableSight 元数据。</p>
 */
@NeedHumanReview
@PureAiGenerated
@Mixin(value = ClientAttachmentIndexInstance.class, remap = false)
public abstract class ClientAttachmentIndexInstanceMixin {

    @Shadow
    private AttachmentModelObject attachmentModel;
    @Shadow
    private AttachmentModelObject attachmentModelLod;

    @NeedHumanReview
    @PureAiGenerated
    @Inject(
            method = "resetCache",
            at = @At(
                    value = "FIELD",
                    target = "Ldev/xcolorful/customgun/client/resource/instance/data/ClientAttachmentIndexInstance;attachmentModel:Ldev/xcolorful/customgun/client/model/AttachmentModelObject;",
                    opcode = Opcodes.PUTFIELD,
                    shift = At.Shift.AFTER
            )
    )
    private void cgcmmesh$autoDetectPolyMesh(CallbackInfoReturnable<Boolean> cir) {
        if (this.attachmentModel == null) return;
        ClientAttachmentIndexInstance self = (ClientAttachmentIndexInstance) (Object) this;
        AttachmentDisplay display = self.getAttachmentDisplay();
        if (display == null) return;
        MeshAttachmentSupport.attachPolyMesh(this.attachmentModel, display.getModelLocation());
    }

    @NeedHumanReview
    @PureAiGenerated
    @Inject(
            method = "resetCache",
            at = @At(
                    value = "FIELD",
                    target = "Ldev/xcolorful/customgun/client/resource/instance/data/ClientAttachmentIndexInstance;attachmentModelLod:Ldev/xcolorful/customgun/client/model/AttachmentModelObject;",
                    opcode = Opcodes.PUTFIELD,
                    shift = At.Shift.AFTER
            )
    )
    private void cgcmmesh$autoDetectPolyMeshLod(CallbackInfoReturnable<Boolean> cir) {
        if (this.attachmentModelLod == null) return;
        ClientAttachmentIndexInstance self = (ClientAttachmentIndexInstance) (Object) this;
        AttachmentDisplay display = self.getAttachmentDisplay();
        if (display == null) return;
        _LodDisplay lodDisplay = display.getLodDisplay();
        if (lodDisplay == null) return;
        MeshAttachmentSupport.attachPolyMesh(this.attachmentModelLod, lodDisplay.getModelLocation());
    }
}
