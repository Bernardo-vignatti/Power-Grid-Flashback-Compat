package dev.bernardo.powergridflashback.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.bernardo.powergridflashback.PowerGridFlashbackCompat;
import dev.bernardo.powergridflashback.WireEntityExt;
import dev.bernardo.powergridflashback.replay.ReplayWireData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.patryk3211.powergrid.electricity.wire.BaseWireEntity;
import org.patryk3211.powergrid.electricity.wire.registry.WireItemEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Makes Power Grid's BaseWireEntity tolerate {@code wireEntry == null}.
 * <p>
 * This happens on Flashback's ReplayServer: it recreates wire entities from the recorded
 * ClientboundAddEntityPacket and never calls {@code setItem()}. When the camera gets close, the
 * server pairs the entity (getAddEntityPacket → createExtraDataPacket → addAdditionalSaveData) and
 * used to crash with an NPE in {@code wireEntry.colorable()}.
 */
@Mixin(BaseWireEntity.class)
public abstract class BaseWireEntityMixin extends Entity implements WireEntityExt {
    @Shadow
    private WireItemEntry wireEntry;

    @Shadow
    private int dataVersion;

    @Unique
    private boolean powergridflashback$warned;

    private BaseWireEntityMixin(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Unique
    private void powergridflashback$warnOnce(String context) {
        if (powergridflashback$warned)
            return;
        powergridflashback$warned = true;
        PowerGridFlashbackCompat.LOGGER.warn(
                "Wire without wireEntry: {} id={} uuid={} pos={} dim={} side={} ({})",
                EntityType.getKey(getType()), getId(), getUUID(), blockPosition(),
                level().dimension().location(), level().isClientSide ? "client" : "server", context);
    }

    @Override
    public CompoundTag powergridflashback$createExtraData() {
        if (wireEntry == null)
            return null;
        CompoundTag tag = new CompoundTag();
        addAdditionalSaveData(tag);
        // Last version the client received (dataVersion is already "received + 1").
        tag.putInt("Version", Math.max(0, dataVersion - 1));
        return tag;
    }

    // The exact crash site: skip writing the color instead of taking the server down.
    @WrapOperation(
            method = "addAdditionalSaveData",
            at = @At(value = "INVOKE", target = "Lorg/patryk3211/powergrid/electricity/wire/registry/WireItemEntry;colorable()Z")
    )
    private boolean powergridflashback$safeColorable(WireItemEntry entry, Operation<Boolean> original) {
        if (entry == null) {
            powergridflashback$warnOnce("addAdditionalSaveData: color not saved");
            return false;
        }
        return original.call(entry);
    }

    // Without wireEntry the extra-data packet would carry Item "minecraft:air" and the client would
    // throw IllegalStateException ("WireEntity item must be a WireItem"). Send only the vanilla spawn
    // packet instead; in a replay the real wire data comes from the recording.
    @Inject(method = "getAddEntityPacket", at = @At("HEAD"), cancellable = true)
    private void powergridflashback$skipExtraDataOnPairing(ServerEntity serverEntity, CallbackInfoReturnable<Packet<ClientGamePacketListener>> cir) {
        if (wireEntry == null) {
            if (!ReplayWireData.sendStored(this))
                powergridflashback$warnOnce("getAddEntityPacket: extra data not sent");
            cir.setReturnValue(super.getAddEntityPacket(serverEntity));
        }
    }

    @Inject(method = "sendExtraData", at = @At("HEAD"), cancellable = true)
    private void powergridflashback$skipExtraData(CallbackInfo ci) {
        if (wireEntry == null) {
            powergridflashback$warnOnce("sendExtraData: extra data not sent");
            ci.cancel();
        }
    }

    // Tick paths that also dereference wireEntry (getResistance / isInsulated).
    @Inject(method = "temperatureUpdate", at = @At("HEAD"), cancellable = true)
    private void powergridflashback$skipTemperatureUpdate(CallbackInfo ci) {
        if (wireEntry == null)
            ci.cancel();
    }

    @Inject(method = "isInsulated", at = @At("HEAD"), cancellable = true)
    private void powergridflashback$safeIsInsulated(CallbackInfoReturnable<Boolean> cir) {
        if (wireEntry == null)
            cir.setReturnValue(true);
    }

    @WrapOperation(
            method = "getColor",
            at = @At(value = "INVOKE", target = "Lorg/patryk3211/powergrid/electricity/wire/registry/WireItemEntry;colorable()Z")
    )
    private boolean powergridflashback$safeColorableGetColor(WireItemEntry entry, Operation<Boolean> original) {
        return entry != null && original.call(entry);
    }
}
