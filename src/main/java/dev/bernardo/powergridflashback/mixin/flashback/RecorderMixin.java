package dev.bernardo.powergridflashback.mixin.flashback;

import com.llamalad7.mixinextras.sugar.Local;
import dev.bernardo.powergridflashback.PowerGridFlashbackCompat;
import dev.bernardo.powergridflashback.WireEntityExt;
import dev.bernardo.powergridflashback.replay.ReplayWireData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/** Flashback recording (runs through Sinytra Connector, Mojang names at runtime). */
@Pseudo
@Mixin(targets = "com.moulberry.flashback.record.Recorder", remap = false)
public abstract class RecorderMixin {
    @ModifyVariable(method = "writePacketAsync", at = @At("HEAD"), argsOnly = true, require = 0)
    private Packet<?> powergridflashback$copyPowerGridPayload(Packet<?> packet) {
        if (!PowerGridFlashbackCompat.isPowerGridLoaded())
            return packet;
        return ReplayWireData.copyForRecording(packet);
    }

    // Same spot create_flashback uses: right after the spawn packet of each entity in the snapshot.
    // Locals 12 = gamePackets, 26 = entity (Flashback 0.39.9).
    @Inject(
            method = "writeSnapshot",
            at = @At(value = "INVOKE",
                    target = "Lcom/moulberry/flashback/PacketHelper;createAddEntity(Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/network/protocol/Packet;",
                    shift = At.Shift.AFTER),
            require = 0
    )
    private void powergridflashback$addWireData(boolean asActualSnapshot, CallbackInfo ci,
                                                @Local(index = 12) List<Packet<? super ClientGamePacketListener>> gamePackets,
                                                @Local(index = 26) Entity entity) {
        if (!PowerGridFlashbackCompat.isPowerGridLoaded() || !(entity instanceof WireEntityExt wire))
            return;
        try {
            CompoundTag data = wire.powergridflashback$createExtraData();
            if (data != null)
                gamePackets.add((Packet<? super ClientGamePacketListener>) ReplayWireData.createSnapshotPacket(entity, data));
        } catch (RuntimeException e) {
            PowerGridFlashbackCompat.LOGGER.warn("Failed to write data for wire {} into the snapshot", entity.getId(), e);
        }
    }
}
