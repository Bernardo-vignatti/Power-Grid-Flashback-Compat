package dev.bernardo.powergridflashback.mixin;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import org.patryk3211.powergrid.network.PacketSet;
import org.patryk3211.powergrid.network.S2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(PacketSet.class)
public interface PacketSetAccessor {
    @Accessor("s2cTypes")
    Object2IntMap<Class<? extends S2CPacket>> powergridflashback$getS2cTypes();
}
