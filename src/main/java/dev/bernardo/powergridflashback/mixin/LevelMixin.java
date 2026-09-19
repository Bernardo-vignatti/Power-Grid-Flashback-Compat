package dev.bernardo.powergridflashback.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.bernardo.powergridflashback.replay.ReplayDetection;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.TickingBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Freezes Power Grid block entities on Flashback's ReplayServer. Otherwise they would run their
 * server logic (heating, bulbs burning out, ThermalBehaviour.explode, sendData...) on top of a
 * simulation that doesn't exist in a replay. Their state stays exactly as recorded (Flashback applies
 * recorded block entity data to them). Client-side block entities keep ticking (animations, particles).
 */
@Mixin(Level.class)
public abstract class LevelMixin {
    @Unique
    private Boolean powergridflashback$replayLevel;

    @WrapOperation(
            method = "tickBlockEntities",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/entity/TickingBlockEntity;tick()V")
    )
    private void powergridflashback$freezePowerGridInReplay(TickingBlockEntity ticker, Operation<Void> original) {
        if (powergridflashback$replayLevel == null)
            powergridflashback$replayLevel = ReplayDetection.isReplayLevel((Level) (Object) this);
        if (powergridflashback$replayLevel && ticker.getType().startsWith("powergrid:"))
            return;
        original.call(ticker);
    }
}
