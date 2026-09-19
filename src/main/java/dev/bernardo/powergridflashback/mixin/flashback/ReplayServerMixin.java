package dev.bernardo.powergridflashback.mixin.flashback;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.bernardo.powergridflashback.PowerGridFlashbackCompat;
import dev.bernardo.powergridflashback.replay.ReplayWireData;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Flashback playback: captures wire data passing through the replay stream. */
@Pseudo
@Mixin(targets = "com.moulberry.flashback.playback.ReplayServer", remap = false)
public abstract class ReplayServerMixin {
    @WrapOperation(
            method = "handleGamePacket",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/network/codec/StreamCodec;decode(Ljava/lang/Object;)Ljava/lang/Object;"),
            require = 0
    )
    private Object powergridflashback$capturePowerGridPayload(StreamCodec<Object, Object> codec, Object input, Operation<Object> original) {
        ByteBuf buf = (ByteBuf) input;
        int start = buf.readerIndex();
        Object packet = original.call(codec, input);
        if (PowerGridFlashbackCompat.isPowerGridLoaded()) {
            try {
                ByteBuf raw = buf.slice(start, buf.readerIndex() - start);
                ReplayWireData.captureFromReplay((MinecraftServer) (Object) this, packet, raw);
            } catch (RuntimeException e) {
                PowerGridFlashbackCompat.LOGGER.debug("Failed to capture a Power Grid payload from the replay", e);
            }
        }
        return packet;
    }
}
