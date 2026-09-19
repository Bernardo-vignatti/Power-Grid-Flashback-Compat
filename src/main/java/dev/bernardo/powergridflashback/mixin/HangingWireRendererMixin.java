package dev.bernardo.powergridflashback.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import org.patryk3211.powergrid.electricity.wire.HangingWireEntity;
import org.patryk3211.powergrid.electricity.wire.HangingWireRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// A wire that hasn't received its item data yet is not drawn (getTextureLocation would NPE).
@Mixin(HangingWireRenderer.class)
public abstract class HangingWireRendererMixin {
    @Inject(
            method = "render(Lorg/patryk3211/powergrid/electricity/wire/HangingWireEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD"), cancellable = true
    )
    private void powergridflashback$skipIncomplete(HangingWireEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (entity.getWireEntry() == null)
            ci.cancel();
    }
}
