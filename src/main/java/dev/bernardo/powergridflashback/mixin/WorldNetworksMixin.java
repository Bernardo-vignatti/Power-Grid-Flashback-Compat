package dev.bernardo.powergridflashback.mixin;

import dev.bernardo.powergridflashback.replay.ReplayDetection;
import net.minecraft.world.level.Level;
import org.patryk3211.powergrid.electricity.WorldNetworks;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Turns off Power Grid's electrical simulation inside Flashback's ReplayServer.
 * <p>
 * Sources don't really run there, so the simulation produced bogus values: state sync (gauges
 * jumping up and down), {@code sendData()} from electric block entities, overheating, etc. In a replay,
 * everything the client sees must come from the recording. ClientWorldNetworks (client side) is untouched.
 */
@Mixin(WorldNetworks.class)
public abstract class WorldNetworksMixin {
    @Shadow
    @Final
    public Level world;

    @Inject(method = {"preTick", "postTick"}, at = @At("HEAD"), cancellable = true)
    private void powergridflashback$noSimulationInReplay(CallbackInfo ci) {
        if (ReplayDetection.isReplayLevel(world))
            ci.cancel();
    }
}
