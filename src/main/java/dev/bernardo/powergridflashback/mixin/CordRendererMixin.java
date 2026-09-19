package dev.bernardo.powergridflashback.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import org.patryk3211.powergrid.electricity.wire.powercord.CordEntity;
import org.patryk3211.powergrid.electricity.wire.powercord.CordRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Same guard as HangingWireRendererMixin, for power cords (CordEntity is also a BaseWireEntity).
@Mixin(CordRenderer.class)
public abstract class CordRendererMixin {
    @Inject(
            method = "render(Lorg/patryk3211/powergrid/electricity/wire/powercord/CordEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD"), cancellable = true
    )
    private void powergridflashback$skipIncomplete(CordEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (entity.getWireEntry() == null)
            ci.cancel();
    }
}
