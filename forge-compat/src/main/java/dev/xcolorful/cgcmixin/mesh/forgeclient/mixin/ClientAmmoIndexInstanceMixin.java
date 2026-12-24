package dev.xcolorful.cgcmixin.mesh.forgeclient.mixin;

import dev.xcolorful.cgcmixin.mesh.client.model.mesh.MeshAttachmentSupport;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.NeedHumanReview;
import dev.xcolorful.cgcmixin.mesh.core.api.annotation.PureAiGenerated;
import dev.xcolorful.customgun.client.model.AmmoModelObject;
import dev.xcolorful.customgun.client.resource.assets.display.AmmoDisplay;
import dev.xcolorful.customgun.client.resource.assets.display.ammo._AmmoEntityDisplay;
import dev.xcolorful.customgun.client.resource.assets.display.ammo._ShellDisplay;
import dev.xcolorful.customgun.client.resource.instance.data.ClientAmmoIndexInstance;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 在 CGC 创建弹药展示模型、弹药实体模型与药壳模型之后，把模型 JSON 中的 {@code poly_mesh}
 * 挂到已有 {@link AmmoModelObject} 的骨骼上；不替换模型对象，保留 cube 几何与纹理渲染路径。
 */
@NeedHumanReview
@PureAiGenerated
@Mixin(value = ClientAmmoIndexInstance.class, remap = false)
public abstract class ClientAmmoIndexInstanceMixin {

    @Shadow
    private AmmoModelObject ammoModel;
    @Shadow
    private AmmoModelObject ammoEntityModel;
    @Shadow
    private AmmoModelObject ammoShellModel;

    @NeedHumanReview
    @PureAiGenerated
    @Inject(
            method = "resetCache",
            at = @At(
                    value = "FIELD",
                    target = "Ldev/xcolorful/customgun/client/resource/instance/data/ClientAmmoIndexInstance;ammoModel:Ldev/xcolorful/customgun/client/model/AmmoModelObject;",
                    opcode = Opcodes.PUTFIELD,
                    shift = At.Shift.AFTER
            )
    )
    private void cgcmmesh$attachAmmoPolyMesh(CallbackInfoReturnable<Boolean> cir) {
        if (this.ammoModel == null) return;
        ClientAmmoIndexInstance self = (ClientAmmoIndexInstance) (Object) this;
        AmmoDisplay display = self.getAmmoDisplay();
        if (display == null) return;
        MeshAttachmentSupport.attachPolyMesh(this.ammoModel, display.getModelLocation(), "ammo model");
    }

    @NeedHumanReview
    @PureAiGenerated
    @Inject(
            method = "resetCache",
            at = @At(
                    value = "FIELD",
                    target = "Ldev/xcolorful/customgun/client/resource/instance/data/ClientAmmoIndexInstance;ammoEntityModel:Ldev/xcolorful/customgun/client/model/AmmoModelObject;",
                    opcode = Opcodes.PUTFIELD,
                    shift = At.Shift.AFTER
            )
    )
    private void cgcmmesh$attachAmmoEntityPolyMesh(CallbackInfoReturnable<Boolean> cir) {
        if (this.ammoEntityModel == null) return;
        ClientAmmoIndexInstance self = (ClientAmmoIndexInstance) (Object) this;
        AmmoDisplay display = self.getAmmoDisplay();
        if (display == null) return;
        _AmmoEntityDisplay entityDisplay = display.getAmmoEntityDisplay();
        if (entityDisplay == null) return;
        MeshAttachmentSupport.attachPolyMesh(this.ammoEntityModel, entityDisplay.getModelLocation(), "ammo entity model");
    }

    @NeedHumanReview
    @PureAiGenerated
    @Inject(
            method = "resetCache",
            at = @At(
                    value = "FIELD",
                    target = "Ldev/xcolorful/customgun/client/resource/instance/data/ClientAmmoIndexInstance;ammoShellModel:Ldev/xcolorful/customgun/client/model/AmmoModelObject;",
                    opcode = Opcodes.PUTFIELD,
                    shift = At.Shift.AFTER
            )
    )
    private void cgcmmesh$attachAmmoShellPolyMesh(CallbackInfoReturnable<Boolean> cir) {
        if (this.ammoShellModel == null) return;
        ClientAmmoIndexInstance self = (ClientAmmoIndexInstance) (Object) this;
        AmmoDisplay display = self.getAmmoDisplay();
        if (display == null) return;
        _ShellDisplay shellDisplay = display.getShellDisplay();
        if (shellDisplay == null) return;
        MeshAttachmentSupport.attachPolyMesh(this.ammoShellModel, shellDisplay.getModelLocation(), "ammo shell model");
    }
}
